package net.sevenstars.middleearth.mixin.coldsave;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.RegionBasedStorage;
import net.minecraft.world.storage.RegionFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.io.IOException;
import java.nio.file.Path;

// the open region files (to close one before its region is packed), the folder, and a direct save for unpacking
@Mixin(RegionBasedStorage.class)
public interface RegionBasedStorageAccessor {
    @Accessor("cachedRegionFiles")
    Long2ObjectLinkedOpenHashMap<RegionFile> middleearth$coldOpenFiles();

    @Accessor("directory")
    Path middleearth$coldDirectory();

    @Invoker("write")
    void middleearth$coldWrite(ChunkPos pos, NbtCompound nbt) throws IOException;

    @Invoker("getRegionFile")
    RegionFile middleearth$coldRegionFile(ChunkPos pos) throws IOException;
}
