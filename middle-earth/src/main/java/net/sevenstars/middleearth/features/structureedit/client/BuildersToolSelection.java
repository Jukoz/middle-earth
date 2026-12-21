package net.sevenstars.middleearth.features.structureedit.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import net.sevenstars.middleearth.features.structureedit.net.PacketJigsawFitsRequest;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.features.structureedit.net.PacketStructureBoundsRequest;
import net.sevenstars.middleearth.features.structureedit.net.PacketSectionJoinRequest;
import net.sevenstars.middleearth.features.structureedit.server.BuildSections;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.client.gui.BuildSectionScreen;
import net.minecraft.util.math.Direction;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.StructureEditClient;
import org.jetbrains.annotations.Nullable;

// What the left-click picked: a plug, a seam block, or section corners
public class BuildersToolSelection {
    private static final double AIR_CORNER_DISTANCE = 3;
    private static final Direction[] SEAM_SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP};

    private static @Nullable BlockPos boundsAnchor = null;
    private static @Nullable BlockPos boundsFirst = null;
    private static @Nullable BlockPos jigsaw = null;
    private static List<BlockPos> jigsawFits = List.of();
    private static @Nullable BlockPos joinFrom = null;
    private static @Nullable BlockPos joinTo = null;

    public static @Nullable BlockPos boundsAnchor() {
        return boundsAnchor;
    }

    public static @Nullable BlockPos boundsFirst() {
        return boundsFirst;
    }

    // Sneak-click starts bounds, the next two clicks are corners; sneak again to cancel
    private static void clickBounds(PlayerEntity player, BlockPos pos, boolean starting) {
        if(boundsAnchor == null) {
            boundsAnchor = pos;
            boundsFirst = null;
            // In chat so the cancel key stays in view
            player.sendMessage(Text.translatable("ui.%s.structure_bounds.first".formatted(MiddleEarth.MOD_ID), StructureEditClient.cancelBoundsKey.getBoundKeyLocalizedText()), false);
        } else if(starting && boundsFirst == null) {
            cancelBounds(player);
        } else if(boundsFirst == null) {
            boundsFirst = pos;
            player.sendMessage(Text.translatable("ui.%s.structure_bounds.second".formatted(MiddleEarth.MOD_ID)), true);
        } else {
            finishBounds(player, boundsAnchor, boundsFirst, pos);
            boundsAnchor = null;
            boundsFirst = null;
        }
    }

    private static void cancelBounds(PlayerEntity player) {
        boundsAnchor = null;
        boundsFirst = null;
        player.sendMessage(Text.translatable("ui.%s.structure_bounds.stopped".formatted(MiddleEarth.MOD_ID)), true);
    }

    // Loaded structure pieces just get their bounds; elsewhere the builder names the section
    private static void finishBounds(PlayerEntity player, BlockPos anchor, BlockPos first, BlockPos second) {
        MinecraftClient client = MinecraftClient.getInstance();
        if(player.getAttachedOrElse(BuilderSync.PIECES, List.of()).stream().anyMatch(piece -> piece.box().contains(anchor))) {
            ClientPlayNetworking.send(new PacketStructureBoundsRequest(anchor, first, second, ""));
            return;
        }
        BuildSections.Section section = BuildSections.at(player.getEntityWorld(), anchor);
        client.setScreen(new BuildSectionScreen(anchor, first, second, section == null ? "" : section.name()));
    }

    public static @Nullable BlockPos joinFrom() {
        return joinFrom;
    }

    public static @Nullable BlockPos joinTo() {
        return joinTo;
    }

    // Needs two blocks of the build: first click shows what it'd join, second makes plugs
    private static void clickSeam(PlayerEntity player, BlockPos pos) {
        if(pos.equals(joinFrom) && joinTo != null) {
            ClientPlayNetworking.send(new PacketSectionJoinRequest(joinFrom, joinTo));
            joinFrom = null;
            joinTo = null;
            return;
        }
        joinFrom = null;
        joinTo = null;
        List<BuildSections.Section> sections = BuildSections.near(player.getEntityWorld(), pos);
        BuildSections.Section own = BuildSections.at(sections, pos);
        if(own == null)
            return;
        for(Direction side : SEAM_SIDES) {
            BlockPos beside = pos.offset(side);
            BuildSections.Section other = BuildSections.at(sections, beside);
            if(other == null || other.equals(own) || own.box().contains(beside))
                continue;
            joinFrom = pos;
            joinTo = beside;
            player.sendMessage(Text.translatable("ui.%s.section_join.again".formatted(MiddleEarth.MOD_ID), BuildSections.pathOf(own.name()), BuildSections.pathOf(other.name())), true);
            return;
        }
        player.sendMessage(Text.translatable("ui.%s.section_join.no_seam".formatted(MiddleEarth.MOD_ID), BuildSections.pathOf(own.name())), true);
    }

    static BlockPos cornerInAir(PlayerEntity player) {
        return BlockPos.ofFloored(player.getEyePos().add(player.getRotationVec(1f).multiply(AIR_CORNER_DISTANCE)));
    }

    public static @Nullable BlockPos jigsaw() {
        return jigsaw;
    }

    public static List<BlockPos> jigsawFits() {
        return jigsawFits;
    }

    public static void showJigsawFits(BlockPos pos, List<BlockPos> fits) {
        if(!pos.equals(jigsaw))
            return;
        jigsawFits = List.copyOf(fits);
        PlayerEntity player = MinecraftClient.getInstance().player;
        if(player != null)
            player.sendMessage(Text.translatable("ui.%s.jigsaw_fits.%s".formatted(MiddleEarth.MOD_ID, fits.isEmpty() ? "none" : "some"), fits.size()), true);
    }

    public static void openSectionScreen(BlockPos pos) {
        MinecraftClient client = MinecraftClient.getInstance();
        if(client.world == null)
            return;
        BuildSections.near(client.world, pos).stream().filter(section -> section.block().equals(pos)).findFirst()
                .ifPresent(section -> client.setScreen(new BuildSectionScreen(section)));
    }

    private static void unselect() {
        boundsAnchor = null;
        boundsFirst = null;
        jigsaw = null;
        jigsawFits = List.of();
        joinFrom = null;
        joinTo = null;
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while(StructureEditClient.cancelBoundsKey.wasPressed()) {
                if(boundsAnchor != null && client.player != null)
                    cancelBounds(client.player);
            }
        });
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
            HitResult hit = client.crosshairTarget;
            HitResult.Type target = hit == null ? HitResult.Type.MISS : hit.getType();
            if(!BuildersToolItem.isInHand(player, Hand.MAIN_HAND) || target == HitResult.Type.ENTITY)
                return false;
            // Fires every tick the button is down. Only a fresh press picks, and the one that closes a screen doesn't
            boolean pressed = clickCount != 0 && client.attackCooldown <= 0;
            if(target == HitResult.Type.BLOCK) {
                if(pressed)
                    clickBlock(player, ((BlockHitResult) hit).getBlockPos());
                // Left-clicks never break blocks
                return true;
            }
            // Clicking nothing deselects, or sets an air corner while setting bounds
            if(!pressed)
                return false;
            if(boundsAnchor == null) {
                unselect();
                return false;
            }
            clickBounds(player, cornerInAir(player), false);
            return true;
        });
    }

    private static void clickBlock(PlayerEntity player, BlockPos pos) {
        if(!player.isCreativeLevelTwoOp())
            return;
        BlockState state = player.getEntityWorld().getBlockState(pos);
        // Plug picked: sneak-clicking another plug ties them instead of starting bounds
        boolean tying = player.isSneaking() && boundsAnchor == null && jigsaw != null && state.isOf(Blocks.JIGSAW) && !pos.equals(jigsaw);
        boolean starting = player.isSneaking() && !tying;
        boolean bounds = boundsAnchor != null || starting;
        boolean plug = state.isOf(Blocks.JIGSAW) && !bounds;
        if(tying) {
            ClientPlayNetworking.send(new PacketSectionJoinRequest(jigsaw, pos.toImmutable()));
            return;
        }
        if(!bounds && !plug) {
            jigsaw = null;
            jigsawFits = List.of();
            clickSeam(player, pos.toImmutable());
            return;
        }
        joinFrom = null;
        joinTo = null;
        if(bounds) {
            clickBounds(player, pos.toImmutable(), starting);
            return;
        }
        // Compatible plugs come from the server, which knows the pools
        boolean again = pos.equals(jigsaw);
        jigsaw = again ? null : pos.toImmutable();
        jigsawFits = List.of();
        if(!again)
            ClientPlayNetworking.send(new PacketJigsawFitsRequest(jigsaw));
    }
}
