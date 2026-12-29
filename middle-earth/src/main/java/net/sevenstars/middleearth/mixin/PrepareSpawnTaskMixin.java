package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.PrepareSpawnTask;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.world.StartInMiddleEarth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Picks the joining player's world, before any chunks load for them
@Mixin(PrepareSpawnTask.class)
public class PrepareSpawnTaskMixin {
    @Shadow @Final MinecraftServer server;

    @ModifyExpressionValue(method = "sendPacket", at = @At(value = "INVOKE", target = "Ljava/util/Optional;orElse(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0))
    private Object middleEarth$startInLimbo(Object saved) {
        return StartInMiddleEarth.startInLimbo(server, (ServerPlayerEntity.SavePos) saved);
    }
}
