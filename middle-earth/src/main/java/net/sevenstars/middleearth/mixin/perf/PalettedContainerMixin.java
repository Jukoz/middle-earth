package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.util.thread.LockHelper;
import net.minecraft.world.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.collection.EmptyPaletteStorage;
import net.minecraft.util.collection.PaletteStorage;
import net.minecraft.world.chunk.Palette;
import net.minecraft.world.chunk.PaletteResizeListener;

import java.util.function.IntConsumer;

import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;

/**
 * Every block and biome container in a chunk section carried a LockHelper (a semaphore, a lock and their syncs, about
 * 130 bytes) only to catch two threads writing at once. One owner field does the same check: the first thread claims
 * it, a second thread gets the same crash report vanilla gives. One-value sections share their data (SharedSlices).
 */
@Mixin(PalettedContainer.class)
public abstract class PalettedContainerMixin {
    @Unique private volatile Thread middleearth$owner;
    @SuppressWarnings("rawtypes")
    @Unique private static final AtomicReferenceFieldUpdater<PalettedContainer, Thread> MIDDLEEARTH$OWNER =
            AtomicReferenceFieldUpdater.newUpdater(PalettedContainer.class, Thread.class, "middleearth$owner");

    // one placeholder for every container: lock()/unlock() below never touch it
    @Unique private static final LockHelper MIDDLEEARTH$SHARED_LOCK = new LockHelper("PalettedContainer");

    @org.spongepowered.asm.mixin.Shadow private volatile PalettedContainer.Data<Object> data;

    // one-value sections share their data (see SharedSlices)
    @org.spongepowered.asm.mixin.injection.Inject(method = "<init>*", at = @At("TAIL"))
    private void middleearth$shareOneValue(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        data = net.sevenstars.middleearth.perf.SharedSlices.share(data);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "readPacket", at = @At("HEAD"))
    private void middleearth$ownBeforeRead(net.minecraft.network.PacketByteBuf buf, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (net.sevenstars.middleearth.perf.SharedSlices.isShared(data)) data = net.sevenstars.middleearth.perf.SharedSlices.own(data);
    }

    // and shares it again once read: a client's air and stone sections would otherwise each keep their own copy. Still
    // under the container's lock, and only when the read completed
    @org.spongepowered.asm.mixin.injection.Inject(method = "readPacket", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/chunk/PalettedContainer;data:Lnet/minecraft/world/chunk/PalettedContainer$Data;", shift = At.Shift.AFTER))
    private void middleearth$shareAfterRead(net.minecraft.network.PacketByteBuf buf, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        data = net.sevenstars.middleearth.perf.SharedSlices.share(data);
    }

    @Redirect(method = "<init>*", at = @At(value = "NEW", target = "net/minecraft/util/thread/LockHelper"))
    private LockHelper middleearth$noLockHelper(String name) {
        return MIDDLEEARTH$SHARED_LOCK;
    }

    @Redirect(method = "lock", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/thread/LockHelper;lock()V"))
    private void middleearth$claim(LockHelper ignored) {
        Thread current = Thread.currentThread();
        if (!MIDDLEEARTH$OWNER.compareAndSet((PalettedContainer) (Object) this, null, current)) {
            throw LockHelper.crash("PalettedContainer", middleearth$owner);
        }
    }

    @Redirect(method = "unlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/thread/LockHelper;unlock()V"))
    private void middleearth$release(LockHelper ignored) {
        middleearth$owner = null;
    }

    // A one-value section (all air, all stone) saves as one palette entry and no data. Vanilla still writes and
    // remaps 4096 indices to get there; the taller world has many such sections. Returned indices are unused because
    // a one-entry palette stores 0 bits.
    @Unique private static final int[] MIDDLEEARTH$NO_INDICES = new int[0];

    @WrapOperation(method = "serialize", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/PalettedContainer;repack(Lnet/minecraft/util/collection/PaletteStorage;Lnet/minecraft/world/chunk/Palette;Lnet/minecraft/world/chunk/Palette;)[I"))
    private static <T> int[] middleearth$repackSingle(PaletteStorage storage, Palette<T> from, Palette<T> to, Operation<int[]> original) {
        if (storage instanceof EmptyPaletteStorage) {
            to.index(from.get(0), PaletteResizeListener.throwing());
            return MIDDLEEARTH$NO_INDICES;
        }
        // the indices are only packed into the saved longs and dropped, so each saver thread reuses one array (vanilla's
        // loop otherwise unchanged): 16 KB less garbage per saved section
        int size = storage.getSize();
        int[] indices = size == 4096 ? MIDDLEEARTH$INDICES.get() : size == 64 ? MIDDLEEARTH$BIOME_INDICES.get() : null;
        if (indices == null) return original.call(storage, from, to);
        storage.writePaletteIndices(indices);
        PaletteResizeListener<T> listener = PaletteResizeListener.throwing();
        int last = -1, mapped = -1;
        for (int i = 0; i < size; i++) {
            int id = indices[i];
            if (id != last) {
                last = id;
                mapped = to.index(from.get(id), listener);
            }
            indices[i] = mapped;
        }
        return indices;
    }

    @Unique private static final ThreadLocal<int[]> MIDDLEEARTH$INDICES = ThreadLocal.withInitial(() -> new int[4096]);
    @Unique private static final ThreadLocal<int[]> MIDDLEEARTH$BIOME_INDICES = ThreadLocal.withInitial(() -> new int[64]);

    // forEachValue gathers the distinct palette indices in an IntArraySet, a linear search per entry; worldgen runs it
    // over every biome section around each decorated chunk. Same indices, same first-seen order, via a bitmask.
    @WrapOperation(method = "forEachValue", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/collection/PaletteStorage;forEach(Ljava/util/function/IntConsumer;)V"))
    private void middleearth$distinctIndices(PaletteStorage storage, IntConsumer add, Operation<Void> original) {
        if (storage instanceof EmptyPaletteStorage) {
            add.accept(0);
            return;
        }
        long[] seen = new long[1];
        original.call(storage, (IntConsumer) index -> {
            if (index >= 64) {
                add.accept(index);
            } else if ((seen[0] & (1L << index)) == 0) {
                seen[0] |= 1L << index;
                add.accept(index);
            }
        });
    }
}
