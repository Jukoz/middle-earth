package net.sevenstars.middleearth.features.npcs.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.renderer.DebugDraw;
import net.sevenstars.middleearth.features.npcs.NpcDebugSync;
import net.sevenstars.middleearth.features.npcs.settlement.TagWand;

import java.util.List;

// Draws npc paths, homes, stations, beds and markers while the tagging wand is held
// The data comes from NpcDebugSync and is not drawn once it is over a second old
@Environment(EnvType.CLIENT)
public class NpcDebugLines {
    private static final long STALE_MILLIS = 1000;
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
    private static final double SPOT_LABEL_HEIGHT = 1.0;
    private static final float LABEL_SCALE = 0.03f;
    // At this distance a label has its own scale. Nearer or further it keeps its size on screen, within these limits
    private static final double LABEL_DISTANCE = 8;
    private static final double SMALLEST = 0.5;
    private static final double LARGEST = 3;

    private static NpcDebugSync.Payload latest;
    private static long received;

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(NpcDebugSync.Payload.ID, (payload, context) -> {
            latest = payload;
            received = System.currentTimeMillis();
        });
        WorldRenderEvents.END_EXTRACTION.register(context -> render(context.camera().getCameraPos(), context.tickCounter().getTickProgress(false)));
    }

    private static void render(Vec3d camera, float tickProgress) {
        MinecraftClient client = MinecraftClient.getInstance();
        if(latest == null || client.world == null || client.player == null || !TagWand.holding(client.player) || System.currentTimeMillis() - received > STALE_MILLIS)
            return;
        for(NpcDebugSync.Npc npc : latest.npcs()) {
            Entity seen = client.world.getEntityById(npc.entity());
            if(seen == null)
                continue;
            Vec3d feet = seen.getLerpedPos(tickProgress).add(0, FEET, 0);
            Vec3d chest = feet.add(0, seen.getHeight() * CHEST, 0);
            path(npc, feet);
            npc.target().map(client.world::getEntityById)
                    .ifPresent(target -> DebugDraw.line(chest, target.getLerpedPos(tickProgress).add(0, target.getHeight() * CHEST, 0), TARGET));
            npc.home().ifPresent(home -> {
                DebugDraw.dashedLine(chest, Vec3d.ofCenter(home), HOME);
                DebugDraw.block(client.world, home, HOME);
            });
            npc.station().ifPresent(station -> {
                DebugDraw.line(chest, Vec3d.ofCenter(station), STATION);
                DebugDraw.block(client.world, station, STATION);
            });
            npc.bed().ifPresent(bed -> DebugDraw.block(client.world, bed, HOME));
            label(npc.label(), seen.getLerpedPos(tickProgress).add(0, seen.getHeight() + LABEL_HEIGHT, 0), LABEL, camera);
        }
        for(NpcDebugSync.Spot spot : latest.spots()) {
            label(spot.label(), Vec3d.ofBottomCenter(spot.pos()).add(0, SPOT_LABEL_HEIGHT, 0), spot.color(), camera);
            for(List<BlockPos> field : spot.links()) {
                DebugDraw.dashedLine(Vec3d.ofCenter(spot.pos()).add(0, 0.3, 0), Vec3d.ofCenter(field.getFirst()), LINK);
                field.forEach(link -> DebugDraw.block(client.world, link, LINK));
            }
        }
    }

    private static void label(String text, Vec3d at, int color, Vec3d camera) {
        DebugDraw.label(text, at, color, (float) (LABEL_SCALE * Math.clamp(at.distanceTo(camera) / LABEL_DISTANCE, SMALLEST, LARGEST)));
    }

    private static void path(NpcDebugSync.Npc npc, Vec3d feet) {
        Vec3d from = feet;
        for(BlockPos node : npc.path()) {
            Vec3d to = new Vec3d(node.getX() + 0.5, node.getY() + FEET, node.getZ() + 0.5);
            DebugDraw.line(from, to, PATH);
            from = to;
        }
        if(!npc.path().isEmpty())
            DebugDraw.box(Box.of(from, END_BOX, END_BOX, END_BOX), PATH);
    }
}
