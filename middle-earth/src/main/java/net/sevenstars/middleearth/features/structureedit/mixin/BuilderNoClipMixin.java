package net.sevenstars.middleearth.features.structureedit.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class BuilderNoClipMixin {
    // The game resets this every tick to whether the player is a spectator
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerEntity;noClip:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void middleEarth$keepNoClip(CallbackInfo ci) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if(!StructureEditing.isNoClip(player))
            return;
        player.noClip = true;
        player.setOnGround(false);
        // With no ground to stand on, a builder who stopped flying would fall out of the world
        player.getAbilities().flying = true;
    }

    // Else the game makes the builder crouch or crawl where the blocks leave no room to stand
    @ModifyReturnValue(method = "canChangeIntoPose", at = @At("RETURN"))
    private boolean middleEarth$anyPoseFits(boolean fits) {
        return fits || StructureEditing.isNoClip((PlayerEntity) (Object) this);
    }
}
