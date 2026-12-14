package net.sevenstars.middleearth.mixin;

import net.minecraft.network.packet.c2s.common.CustomClickActionC2SPacket;
import net.minecraft.server.network.ServerCommonNetworkHandler;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.sevenstars.middleearth.features.npcs.settlement.TagWandDialogs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonNetworkHandler.class)
public abstract class ServerCommonNetworkHandlerMixin {
    // Vanilla hands a dialog's custom action to the server without saying who clicked; the wand's dialogs need the player.
    // By here the packet is on the server thread
    @Inject(method = "onCustomClickAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;handleCustomClickAction(Lnet/minecraft/util/Identifier;Ljava/util/Optional;)V"), cancellable = true)
    private void middleEarth$wandAction(CustomClickActionC2SPacket packet, CallbackInfo ci) {
        if((Object) this instanceof ServerPlayNetworkHandler handler && TagWandDialogs.action(handler.player, packet.id(), packet.payload()))
            ci.cancel();
    }
}
