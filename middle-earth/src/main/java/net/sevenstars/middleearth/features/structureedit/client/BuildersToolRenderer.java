package net.sevenstars.middleearth.features.structureedit.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync.ShownPiece;
import net.sevenstars.middleearth.features.structureedit.server.BuildSections;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BuildersToolRenderer {
    private static final int RANGE = 32;
    private static final int RANGE_HEIGHT = 16;
    // Wall-clock, since game time is frozen while editing
    private static final int RESCAN_MILLIS = 500;
    private static final int RESCAN_DISTANCE = 2;
    private static final float STATION_TEXT_SCALE = 0.012f;
    private static final float LABEL_HEIGHT = 1.3f;
    private static final double SELECTED_MARGIN = 0.08;
    private static final int PIECE = 0xFF40C4FF;
    private static final int BOUNDS = 0xFFFFEB3B;
    private static final int JOIN = 0xFF00E676;
    private static final Identifier EMPTY_PLUG = Identifier.ofVanilla("empty");
    private static final int[] SECTION_COLORS = {0xFF40C4FF, 0xFFFF8A65, 0xFFB388FF, 0xFFFFD740, 0xFF69F0AE, 0xFFFF80AB, 0xFF84FFFF, 0xFFEEFF41};
    // Keeps the box outside vanilla's white structure box
    private static final double SECTION_MARGIN = 0.03;
    private static final int PLUG = 0xFF00E676;
    private static final float PIECE_TEXT_SCALE = 0.04f;
    private static final double PIECE_LABEL_HEIGHT = 1.5;

    // Refreshed from the loaded chunks every so often, not every frame
    private static final Map<BlockPos, String> plugs = new HashMap<>();
    private static List<BuildSections.Section> sections = List.of();
    private static ClientWorld scannedWorld;
    private static long scannedAt;
    private static BlockPos scannedFrom = BlockPos.ORIGIN;

    public static void register() {
        WorldRenderEvents.END_EXTRACTION.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            PlayerEntity player = client.player;
            if(player == null || client.world == null || !BuildersToolItem.isHeldBy(player))
                return;
            refresh(client.world, player.getBlockPos());
            List<ShownPiece> pieces = piecesAround(player);
            drawBoxes();
            for(ShownPiece piece : pieces)
                DebugDraw.box(Box.from(piece.box()), PIECE);
            drawLabels();
            for(ShownPiece piece : pieces)
                DebugDraw.label(piece.template().getPath() + groundNote(piece.ground()), new Vec3d(piece.box().getCenter().getX() + 0.5,
                        piece.box().getMaxY() + PIECE_LABEL_HEIGHT, piece.box().getCenter().getZ() + 0.5), PIECE, PIECE_TEXT_SCALE);
        });
    }

    // The world left behind would stay in memory otherwise
    public static void forget() {
        scannedWorld = null;
        sections = List.of();
        plugs.clear();
    }

    // Skips the piece they stand in (its walls show) unless its bounds are being set
    private static List<ShownPiece> piecesAround(PlayerEntity player) {
        boolean settingBounds = BuildersToolSelection.boundsAnchor() != null;
        return player.getAttachedOrElse(BuilderSync.PIECES, List.of()).stream().filter(piece -> settingBounds || !piece.box().contains(player.getBlockPos())).toList();
    }

    private static String groundNote(BuilderSync.Ground ground) {
        return switch (ground) {
            case NONE -> "";
            case SOME_POOLS -> " (follows the ground in some pools)";
            case ALL_POOLS -> " (follows the ground)";
        };
    }

    private static void refresh(ClientWorld world, BlockPos from) {
        if(world == scannedWorld && Util.getMeasuringTimeMs() - scannedAt < RESCAN_MILLIS && scannedFrom.isWithinDistance(from, RESCAN_DISTANCE))
            return;
        scannedWorld = world;
        scannedAt = Util.getMeasuringTimeMs();
        scannedFrom = from;
        sections = BuildSections.near(world, from);
        plugs.clear();
        BlockBox range = new BlockBox(from.getX() - RANGE, from.getY() - RANGE_HEIGHT, from.getZ() - RANGE, from.getX() + RANGE, from.getY() + RANGE_HEIGHT, from.getZ() + RANGE);
        for(ChunkPos chunk : ChunkPos.stream(new ChunkPos(from), RANGE >> 4).toList()) {
            for(JigsawBlockEntity plug : BuildSections.blockEntities(world, chunk, JigsawBlockEntity.class)) {
                if(range.contains(plug.getPos()))
                    plugs.put(plug.getPos().toImmutable(), plugLabel(plug));
            }
        }
    }

    private static @Nullable BlockPos aimedBlock() {
        HitResult hit = MinecraftClient.getInstance().crosshairTarget;
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos() : null;
    }

    private static @Nullable Box boundsPreview() {
        BlockPos first = BuildersToolSelection.boundsFirst();
        PlayerEntity player = MinecraftClient.getInstance().player;
        if(BuildersToolSelection.boundsAnchor() == null || player == null)
            return null;
        BlockPos aimed = aimedBlock() == null ? BuildersToolSelection.cornerInAir(player) : aimedBlock();
        return first == null ? new Box(aimed) : Box.enclosing(first, aimed);
    }

    // Looks like: asks for rohan/village_house / answers as rohan/village_road
    private static String plugLabel(JigsawBlockEntity plug) {
        List<String> says = new ArrayList<>();
        if(!plug.getTarget().equals(EMPTY_PLUG))
            says.add("asks for " + shortened(plug.getTarget()) + (plug.getPool().getValue().equals(plug.getTarget()) ? "" : " of " + shortened(plug.getPool().getValue())));
        if(!plug.getName().equals(EMPTY_PLUG))
            says.add("answers as " + shortened(plug.getName()));
        return says.isEmpty() ? "plug, not joined" : String.join(" / ", says);
    }

    private static String shortened(Identifier id) {
        return BuildSections.shortName(id.toString());
    }

    private static int sectionColor(BuildSections.Section section) {
        return SECTION_COLORS[Math.floorMod(section.name().hashCode(), SECTION_COLORS.length)];
    }
    private static void drawBoxes() {
        for(BuildSections.Section section : sections)
            DebugDraw.box(Box.from(section.box()).expand(SECTION_MARGIN), sectionColor(section));
        BlockPos joinFrom = BuildersToolSelection.joinFrom();
        BlockPos joinTo = BuildersToolSelection.joinTo();
        if(joinFrom != null && joinTo != null) {
            DebugDraw.box(new Box(joinFrom).expand(SELECTED_MARGIN), JOIN);
            DebugDraw.box(new Box(joinTo).expand(SELECTED_MARGIN), JOIN);
            DebugDraw.line(Vec3d.ofCenter(joinFrom), Vec3d.ofCenter(joinTo), JOIN);
        }
        BlockPos plug = BuildersToolSelection.jigsaw();
        if(plug != null) {
            DebugDraw.box(new Box(plug).expand(SELECTED_MARGIN), PLUG);
            for(BlockPos fit : BuildersToolSelection.jigsawFits()) {
                DebugDraw.box(fit, PLUG);
                DebugDraw.line(Vec3d.ofCenter(plug), Vec3d.ofCenter(fit), PLUG);
            }
        }
        if(BuildersToolSelection.boundsAnchor() != null) {
            DebugDraw.box(new Box(BuildersToolSelection.boundsAnchor()).expand(SELECTED_MARGIN), BOUNDS);
            Box preview = boundsPreview();
            if(preview != null)
                DebugDraw.box(preview, BOUNDS);
        }
    }

    private static void drawLabels() {
        Box preview = BuildersToolSelection.boundsFirst() == null ? null : boundsPreview();
        if(preview != null)
            DebugDraw.label("%d x %d x %d".formatted(Math.round(preview.getLengthX()), Math.round(preview.getLengthY()), Math.round(preview.getLengthZ())),
                    new Vec3d(preview.getCenter().x, preview.maxY + PIECE_LABEL_HEIGHT, preview.getCenter().z), BOUNDS, PIECE_TEXT_SCALE);
        for(Map.Entry<BlockPos, String> plug : plugs.entrySet())
            label(plug.getValue(), plug.getKey(), PLUG, STATION_TEXT_SCALE);
        for(BuildSections.Section section : sections)
            DebugDraw.label(BuildSections.shortName(section.name()), new Vec3d(section.box().getCenter().getX() + 0.5, section.box().getMaxY() + PIECE_LABEL_HEIGHT,
                    section.box().getCenter().getZ() + 0.5), sectionColor(section), PIECE_TEXT_SCALE);
    }

    private static void label(String text, BlockPos pos, int color, float scale) {
        DebugDraw.label(text, new Vec3d(pos.getX() + 0.5, pos.getY() + LABEL_HEIGHT, pos.getZ() + 0.5), color, scale);
    }
}
