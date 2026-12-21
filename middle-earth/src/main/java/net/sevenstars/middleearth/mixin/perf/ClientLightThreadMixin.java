package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.world.ClientChunkManager;
import net.minecraft.world.chunk.ChunkProvider;
import net.minecraft.world.chunk.light.LightingProvider;
import net.sevenstars.middleearth.client.light.AsyncClientLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The client world's light engine runs on its own thread (see AsyncClientLighting). */
@Mixin(ClientChunkManager.class)
public abstract class ClientLightThreadMixin {
    @Redirect(method = "<init>", at = @At(value = "NEW", target = "(Lnet/minecraft/world/chunk/ChunkProvider;ZZ)Lnet/minecraft/world/chunk/light/LightingProvider;"))
    private LightingProvider middleearth$asyncLighting(ChunkProvider chunks, boolean blockLight, boolean skyLight) {
        return new AsyncClientLighting(chunks, blockLight, skyLight);
    }
}
