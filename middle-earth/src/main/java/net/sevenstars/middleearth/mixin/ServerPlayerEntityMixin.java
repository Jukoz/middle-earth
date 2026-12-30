package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.IEntityDataSaver;
import net.sevenstars.middleearth.utils.PlayerMovementData;
import net.sevenstars.middleearth.world.StartInMiddleEarth;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin extends PlayerEntity {
    @Shadow public MinecraftServer server;
    @Shadow public ServerPlayerInteractionManager interactionManager;

    public ServerPlayerEntityMixin(World world, GameProfile profile) {
        super(world, profile);
    }


    @Nullable
    @Override
    public GameMode getGameMode() {
        return this.interactionManager.getGameMode();
    }

    // Bed missing or blocked, and no respawn point set
    // alive is only true after a death, not when leaving the End
    @Inject(method = "getRespawnTarget", at = {@At(value = "RETURN", ordinal = 1), @At(value = "RETURN", ordinal = 2)}, cancellable = true)
    public void getRespawnTargetWithoutBed(boolean alive, TeleportTarget.PostDimensionTransition postDimensionTransition, CallbackInfoReturnable<TeleportTarget> cir) {
        boolean diedInMiddleEarth = ServerConfigME.ENABLE_SPAWN_OVERRIDE && DimensionRegistryME.isInMiddleEarth(this.getEntityWorld());
        if(!diedInMiddleEarth && !(alive && StartInMiddleEarth.isEnabled(this.server))) return;

        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(player, this.getEntityWorld());
        if(spawn == null) return;

        ServerWorld middleEarth = this.server.getWorld(DimensionRegistryME.ME_WORLD_KEY);
        BlockPos landing = DimensionRegistryME.findFreeSpawnPos(middleEarth, spawn.getBlockPos());
        FactionUtil.setFactionRespawnPoint(player, landing);
        cir.setReturnValue(new TeleportTarget(middleEarth, landing.toBottomCenterPos(), Vec3d.ZERO, 0, 0, postDimensionTransition));
    }

    // Vanilla checks a forced point for room, not for ground
    @ModifyReturnValue(method = "getRespawnTarget", at = @At(value = "RETURN", ordinal = 0))
    private TeleportTarget keepRespawnOnGround(TeleportTarget target) {
        if(!DimensionRegistryME.hasForcedRespawnIn((ServerPlayerEntity)(Object)this, DimensionRegistryME.ME_WORLD_KEY))
            return target;
        BlockPos pos = BlockPos.ofFloored(target.position());
        BlockPos landing = DimensionRegistryME.findReturnPos(target.world(), pos);
        return landing.equals(pos) ? target : target.withPosition(landing.toBottomCenterPos());
    }

    @Override
    public boolean isSpectator() {
        return this.interactionManager.getGameMode() == GameMode.SPECTATOR;
    }

    @Override
    public boolean isCreative() {
        return this.interactionManager.getGameMode() == GameMode.CREATIVE;
    }

    @Inject(method = "playerTick", at = @At("HEAD"), cancellable = true)
    private void freezeInLimbo(CallbackInfo ci) {
        if(DimensionRegistryME.isInLimbo(this.getEntityWorld()))
            ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    public void tick(CallbackInfo ci) {
        PlayerMovementData.addAFKTime((IEntityDataSaver) this,1);
    }

    // While steering a cave troll the troll does the hitting
    @Inject(method = "swingHand", at = @At("TAIL"))
    private void swingRiddenTroll(Hand hand, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        CaveTrollEntity troll = RiderSwing.steeredTroll(player);
        if(hand == Hand.MAIN_HAND && troll != null) {
            troll.swingHand(Hand.MAIN_HAND);
        }
    }
}
