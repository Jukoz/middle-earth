package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LazyEntityReference;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Uuids;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// The mount an NPC was thrown off, until it is back on or lets it go
public class LostMount {
    private static final String KEY = "LostMount";
    private static final String STEERED_KEY = "SteeredLostMount";
    // Ticks after which it lets the mount go
    private static final int PATIENCE = 600;
    // Those in an unloaded chunk when their rider let them go, set loose as they load
    private static final AttachmentType<Set<UUID>> LEFT_BEHIND = AttachmentRegistry.create(MiddleEarth.id("mounts_left_behind"), builder -> builder.persistent(Uuids.SET_CODEC).initializer(HashSet::new));

    private @Nullable LazyEntityReference<MobEntity> mount;
    private boolean steered;
    private int left;

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register(LostMount::load);
    }

    private static void load(Entity entity, ServerWorld world) {
        Set<UUID> leftBehind = world.getAttached(LEFT_BEHIND);
        if(leftBehind != null && leftBehind.remove(entity.getUuid()) && entity instanceof MobEntity found)
            setLoose(found, null);
    }

    void thrownOff(Entity vehicle, boolean steered) {
        if(vehicle instanceof MobEntity thrower && isUsable(thrower)) {
            mount = LazyEntityReference.of(thrower);
            this.steered = steered;
            left = PATIENCE;
        }
    }

    // Null also while it is in an unloaded chunk
    @Nullable MobEntity get(NpcEntity npc) {
        return LazyEntityReference.resolve(mount, npc.getEntityWorld(), MobEntity.class);
    }

    // Null while it may not get on, or the mount is in another dimension: a passenger leaves the first seat to the one who steers, and nobody joins an enemy
    public @Nullable MobEntity boardable(NpcEntity npc) {
        MobEntity found = get(npc);
        if(found == null || found.getEntityWorld() != npc.getEntityWorld() || !isUsable(found))
            return null;
        LivingEntity controller = found.getControllingPassenger();
        return (controller == null ? steered : npc.isTeammate(controller)) ? found : null;
    }

    private static boolean isUsable(MobEntity mount) {
        return mount.isAlive() && mount.hasSaddleEquipped();
    }

    void tick(ServerWorld world, NpcEntity npc) {
        if(mount == null)
            return;
        MobEntity found = get(npc);
        if(found != null && (!found.isAlive() || npc.getVehicle() == found))
            mount = null;
        else if(--left <= 0)
            letGo(world, npc);
    }

    // The one who steered it sets it loose, at once or as it loads
    void letGo(ServerWorld world, NpcEntity npc) {
        if(mount != null && steered) {
            MobEntity found = get(npc);
            if(found != null)
                setLoose(found, npc.enemy());
            else
                world.getAttachedOrCreate(LEFT_BEHIND).add(mount.getUuid());
        }
        mount = null;
    }

    // Unless someone else is on it by then, a player bareback too. One without its saddle was tame all the same
    private static void setLoose(MobEntity lost, @Nullable LivingEntity enemy) {
        if(lost.isAlive() && lost.getControllingPassenger() == null && !lost.hasPlayerRider())
            Mount.release(lost, enemy);
    }

    void write(WriteView view) {
        LazyEntityReference.writeData(mount, view, KEY);
        view.putBoolean(STEERED_KEY, steered);
    }

    void read(ReadView view) {
        mount = LazyEntityReference.fromData(view, KEY);
        steered = view.getBoolean(STEERED_KEY, false);
        // Starts over
        left = PATIENCE;
    }
}
