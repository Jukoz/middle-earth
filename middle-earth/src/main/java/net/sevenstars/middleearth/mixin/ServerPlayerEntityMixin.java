package net.sevenstars.middleearth.mixin;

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
import net.minecraft.world.WorldProperties;
import net.minecraft.world.World;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.IEntityDataSaver;
import net.sevenstars.middleearth.utils.PlayerMovementData;
import net.sevenstars.middleearth.world.StartInMiddleEarth;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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
        if((ServerConfigME.ENABLE_SPAWN_OVERRIDE && DimensionRegistryME.isInMiddleEarth(this.getEntityWorld())) || (alive && StartInMiddleEarth.isEnabled(this.server))){
            if (tryToOverrideSpawn(postDimensionTransition, cir)) return;
            resetSpawn(postDimensionTransition, cir);
        }
    }

    @Unique
    private void resetSpawn(TeleportTarget.PostDimensionTransition postDimensionTransition, CallbackInfoReturnable<TeleportTarget> cir){
        if(this.server == null) return;

        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        ServerWorld spawnWorld = this.server.getSpawnWorld();
        WorldProperties.SpawnPoint worldSpawn = spawnWorld.getSpawnPoint();
        player.setSpawnPoint(new ServerPlayerEntity.Respawn(worldSpawn, true), true);

        Vec3d spawnPos = this.getWorldSpawnPos(spawnWorld, worldSpawn.getPos()).toBottomCenterPos();
        cir.setReturnValue(new TeleportTarget(spawnWorld, spawnPos, Vec3d.ZERO, worldSpawn.yaw(), worldSpawn.pitch(), postDimensionTransition));
    }

    @Unique
    private boolean tryToOverrideSpawn(TeleportTarget.PostDimensionTransition postDimensionTransition, CallbackInfoReturnable<TeleportTarget> cir) {
        if(this.server == null) return false;

        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        if(PlayerDataService.getPlayerSpawnData(player, getEntityWorld()) instanceof SpawnData data && data.getIdentifier() != null) {
            ServerWorld MEWorld = this.server.getWorld(DimensionRegistryME.ME_WORLD_KEY);
            if(MEWorld != null){
                BlockPos pos = DimensionRegistryME.findFreeSpawnPos(MEWorld, data.getBlockPos());

                DimensionRegistryME.setRespawnPoint(player, pos, 0);

                cir.setReturnValue(new TeleportTarget(MEWorld, pos.toBottomCenterPos(), Vec3d.ZERO, 0, 0, postDimensionTransition));
                return true;
            }
        }
        return false;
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
