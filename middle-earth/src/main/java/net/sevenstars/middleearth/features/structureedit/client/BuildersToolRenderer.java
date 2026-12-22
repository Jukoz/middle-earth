package net.sevenstars.middleearth.features.structureedit.client;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.client.renderer.DebugDraw;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolSelection.Bounds;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolSelection.Nothing;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolSelection.Plug;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolSelection.Seam;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync.ShownPiece;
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
    private static final float PLUG_TEXT_SCALE = 0.012f;
    private static final double LABEL_HEIGHT = 1.3;
    private static final double SELECTED_MARGIN = 0.08;
    private static final double FIT_MARGIN = 0.02;
    private static final int PIECE = 0xFF40C4FF;
    private static final int BOUNDS = 0xFFFFEB3B;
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
            drawSections();
            drawSelection(player);
            for(ShownPiece piece : piecesAround(player)) {
                DebugDraw.box(Box.from(piece.box()), PIECE);
                labelAbove(pieceLabel(piece), Box.from(piece.box()), PIECE);
            }
            for(Map.Entry<BlockPos, String> plug : plugs.entrySet())
                DebugDraw.label(plug.getValue(), Vec3d.add(plug.getKey(), 0.5, LABEL_HEIGHT, 0.5), PLUG, PLUG_TEXT_SCALE);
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
        boolean settingBounds = BuildersToolSelection.selection() instanceof Bounds;
        return player.getAttachedOrElse(BuilderSync.PIECES, List.of()).stream().filter(piece -> settingBounds || !piece.box().contains(player.getBlockPos())).toList();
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

    private static Box boundsPreview(Bounds bounds, PlayerEntity player) {
        BlockPos aimed = aimedBlock() == null ? BuildersToolSelection.cornerInAir(player) : aimedBlock();
        return bounds.first() == null ? new Box(aimed) : Box.enclosing(bounds.first(), aimed);
    }

    // Looks like: asks for rohan/village_house / answers as rohan/village_road
    private static String plugLabel(JigsawBlockEntity plug) {
        List<String> says = new ArrayList<>();
        String target = BuildSections.shortName(plug.getTarget());
        if(!plug.getTarget().equals(JigsawBlockEntity.DEFAULT_NAME))
            says.add(plug.getPool().getValue().equals(plug.getTarget()) ? shown("plug_label.asks", target)
                    : shown("plug_label.asks_pool", target, BuildSections.shortName(plug.getPool().getValue())));
        if(!plug.getName().equals(JigsawBlockEntity.DEFAULT_NAME))
            says.add(shown("plug_label.answers", BuildSections.shortName(plug.getName())));
        return says.isEmpty() ? shown("plug_label.not_joined") : String.join(" / ", says);
    }

    private static String pieceLabel(ShownPiece piece) {
        String name = piece.template().getPath();
        return switch(piece.ground()) {
            case NONE -> name;
            case SOME_POOLS -> shown("piece_label.some_pools", name);
            case ALL_POOLS -> shown("piece_label.all_pools", name);
        };
    }

    private static String shown(String key, Object... args) {
        return StructureEditing.text(key, args).getString();
    }

    private static int sectionColor(BuildSections.Section section) {
        return SECTION_COLORS[Math.floorMod(section.template().hashCode(), SECTION_COLORS.length)];
    }

    private static void drawSections() {
        for(BuildSections.Section section : sections) {
            DebugDraw.box(Box.from(section.box()).expand(SECTION_MARGIN), sectionColor(section));
            labelAbove(BuildSections.shortName(section.template()), Box.from(section.box()), sectionColor(section));
        }
    }

    private static void drawSelection(PlayerEntity player) {
        switch(BuildersToolSelection.selection()) {
            case Nothing nothing -> {}
            case Plug plug -> {
                drawSelected(plug.pos(), PLUG);
                for(BlockPos fit : plug.fits()) {
                    DebugDraw.box(new Box(fit).expand(FIT_MARGIN), PLUG);
                    DebugDraw.line(Vec3d.ofCenter(plug.pos()), Vec3d.ofCenter(fit), PLUG);
                }
            }
            case Seam seam -> {
                drawSelected(seam.asker(), PLUG);
                drawSelected(seam.answerer(), PLUG);
                DebugDraw.line(Vec3d.ofCenter(seam.asker()), Vec3d.ofCenter(seam.answerer()), PLUG);
            }
            case Bounds bounds -> {
                drawSelected(bounds.anchor(), BOUNDS);
                Box preview = boundsPreview(bounds, player);
                DebugDraw.box(preview, BOUNDS);
                if(bounds.first() != null)
                    labelAbove("%d x %d x %d".formatted(Math.round(preview.getLengthX()), Math.round(preview.getLengthY()), Math.round(preview.getLengthZ())), preview, BOUNDS);
            }
        }
    }

    private static void drawSelected(BlockPos pos, int color) {
        DebugDraw.box(new Box(pos).expand(SELECTED_MARGIN), color);
    }

    private static void labelAbove(String text, Box box, int color) {
        DebugDraw.label(text, new Vec3d(box.getCenter().x, box.maxY + PIECE_LABEL_HEIGHT, box.getCenter().z), color, PIECE_TEXT_SCALE);
    }
}
