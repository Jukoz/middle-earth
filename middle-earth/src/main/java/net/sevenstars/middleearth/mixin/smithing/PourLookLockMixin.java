package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.smithing.client.AnvilGripClient;
import net.sevenstars.middleearth.features.smithing.client.PourClient;
import net.sevenstars.middleearth.features.smithing.client.StepIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mouse and the smith's set moves: while a pour runs or a step-in walks them in, the mouse doesn't turn them (the
 * move holds the look, so the two don't fight and shake the view); while gripping on an anvil or holding in a forge,
 * the look is kept within REACH degrees of the work so the arm holding the tongs stays on the body.
 */
@Mixin(Entity.class)
public class PourLookLockMixin {
    private static final float REACH = 65;

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void middleearth$lockLookWhilePouring(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        if (PourClient.locked() || StepIn.walking()) ci.cancel();
    }

    @Inject(method = "changeLookDirection", at = @At("TAIL"))
    private void middleearth$keepLookOnWork(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        BlockPos work = AnvilGripClient.grippedAt();
        if (work == null || self != MinecraftClient.getInstance().player) return;
        Vec3d d = Vec3d.ofCenter(work).subtract(self.getEyePos());
        float toward = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float off = MathHelper.wrapDegrees(self.getYaw() - toward), kept = MathHelper.clamp(off, -REACH, REACH);
        if (off != kept) {
            float fix = kept - off;
            self.setYaw(self.getYaw() + fix);
            self.lastYaw += fix;
        }
    }
}
