package net.sevenstars.middleearth.features.npcs.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.renderer.DebugDraw;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcIdentity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.BedTags;
import net.sevenstars.middleearth.features.npcs.settlement.TagWand;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Lines drawn while the tagging wand is held: each npc's path, target, home point, station and bed, with a label of what it is doing,
// and each bed's links. Singleplayer only: it reads the integrated server's world from the render thread, so a torn read only glitches a frame
@Environment(EnvType.CLIENT)
public class NpcDebugLines {
    private static final double RANGE = 48;
    private static final int LINK_RADIUS = 48;
    private static final int PATH = 0xFFFFFFFF;
    private static final int TARGET = 0xFFE53935;
    private static final int HOME = 0xFF7E57C2;
    private static final int STATION = 0xFF66BB6A;
    private static final int LINK = 0xFFFFC107;
    private static final int LABEL = 0xFFFFFFFF;
    private static final double FEET = 0.15;
    private static final double CHEST = 0.6;
    private static final double END_BOX = 0.4;
    private static final double LABEL_HEIGHT = 0.5;
    private static final float LABEL_SCALE = 0.03f;

    private static final Set<String> LOGGED = new HashSet<>();

    public static void register() {
        WorldRenderEvents.END_EXTRACTION.register(context -> {
            try {
                render(context.tickCounter().getTickProgress(false));
            } catch(RuntimeException e) {
                StackTraceElement[] trace = e.getStackTrace();
                if(LOGGED.add(e.getClass().getName() + (trace.length > 0 ? " at " + trace[0] : "")))
                    MiddleEarth.LOGGER.logError("Npc debug lines failed, later repeats of this are not logged", e);
            }
        });
    }

    private static void render(float tickProgress) {
        MinecraftClient client = MinecraftClient.getInstance();
        IntegratedServer server = client.getServer();
        if(server == null || client.world == null || client.player == null || !TagWand.holding(client.player))
            return;
        ServerWorld world = server.getWorld(client.world.getRegistryKey());
        if(world == null)
            return;
        for(Entity seen : client.world.getEntities()) {
            if(!(seen instanceof NpcEntity) || seen.squaredDistanceTo(client.player) > RANGE * RANGE || !(world.getEntity(seen.getUuid()) instanceof NpcEntity npc))
                continue;
            Vec3d feet = seen.getLerpedPos(tickProgress).add(0, FEET, 0);
            Vec3d chest = feet.add(0, seen.getHeight() * CHEST, 0);
            path(npc, feet);
            LivingEntity target = npc.getTarget();
            if(target != null)
                DebugDraw.line(chest, target.getEntityPos().add(0, target.getHeight() * CHEST, 0), TARGET);
            if(npc.hasPositionTarget()) {
                DebugDraw.dashedLine(chest, Vec3d.ofCenter(npc.getPositionTarget()), HOME);
                DebugDraw.box(npc.getPositionTarget(), HOME);
            }
            NpcSchedule.link(npc).ifPresent(link -> {
                DebugDraw.line(chest, Vec3d.ofCenter(link), STATION);
                DebugDraw.box(link, STATION);
            });
            npc.household().bed().ifPresent(bed -> DebugDraw.box(bed, HOME));
            DebugDraw.label(label(npc), seen.getLerpedPos(tickProgress).add(0, seen.getHeight() + LABEL_HEIGHT, 0), LABEL, LABEL_SCALE);
        }
        links(world, client.player.getBlockPos());
    }

    private static String label(NpcEntity npc) {
        String who = npc.getIdentity().map(NpcIdentity::npcClass).flatMap(entry -> entry.getKey()).map(key -> key.getValue().getPath()).orElse("npc");
        String job = npc.getIdentity().flatMap(NpcIdentity::job).flatMap(entry -> entry.getKey()).map(key -> " [" + key.getValue().getPath() + "]").orElse("");
        String activity = NpcSchedule.activity(npc).map(Object::toString).orElse("no schedule");
        List<String> goals = npc.runningGoals();
        return who + job + ": " + (npc.isSleeping() ? "sleeping" : activity) + (goals.isEmpty() ? "" : " " + goals);
    }

    private static void path(NpcEntity npc, Vec3d feet) {
        Path path = npc.getNavigation().getCurrentPath();
        if(path == null || path.isFinished())
            return;
        Vec3d from = feet;
        for(int i = path.getCurrentNodeIndex(); i < path.getLength(); i++) {
            PathNode node = path.getNode(i);
            Vec3d to = new Vec3d(node.x + 0.5, node.y + FEET, node.z + 0.5);
            DebugDraw.line(from, to, PATH);
            from = to;
        }
        DebugDraw.box(Box.of(from, END_BOX, END_BOX, END_BOX), PATH);
    }

    // From each tagged bed to each of its links
    private static void links(ServerWorld world, BlockPos center) {
        for(BlockEntity bed : BedTags.bedHeads(world, center, LINK_RADIUS))
            BedTags.tag(bed).ifPresent(tag -> BedTags.links(bed, tag).forEach(link -> {
                DebugDraw.dashedLine(Vec3d.ofCenter(bed.getPos()).add(0, 0.3, 0), Vec3d.ofCenter(link), LINK);
                DebugDraw.box(link, LINK);
            }));
    }
}
