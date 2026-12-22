package net.sevenstars.middleearth.features.structureedit.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.event.KeyInputHandler;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.client.gui.BuildSectionScreen;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import net.sevenstars.middleearth.features.structureedit.net.PacketBuilderEdit;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;

// What the left-click picked
public class BuildersToolSelection {
    private static final double AIR_CORNER_DISTANCE = 3;
    private static final Direction[] SEAM_SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP};

    sealed interface Selection {}

    record Nothing() implements Selection {}

    // The fits come from the server, which knows the pools
    record Plug(BlockPos pos, List<BlockPos> fits) implements Selection {}

    // Two blocks side by side in two sections, made plugs by another click
    record Seam(BlockPos asker, BlockPos answerer) implements Selection {}

    // The anchor tells whose bounds they are
    record Bounds(BlockPos anchor, @Nullable BlockPos first) implements Selection {}

    private static final Selection NOTHING = new Nothing();

    private static Selection selection = NOTHING;
    private static KeyBinding cancelBoundsKey;

    static Selection selection() {
        return selection;
    }

    public static void unselect() {
        selection = NOTHING;
    }

    public static void register() {
        cancelBoundsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.%s.cancel_bounds".formatted(MiddleEarth.MOD_ID),
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, KeyInputHandler.ME_KEY_CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while(cancelBoundsKey.wasPressed()) {
                if(selection instanceof Bounds && client.player != null)
                    cancelBounds(client.player);
            }
            // The plug may have been turned back into its block
            if(selection instanceof Plug plug && client.world != null && !client.world.getBlockState(plug.pos()).isOf(Blocks.JIGSAW))
                unselect();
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
                    clickBlock(player, ((BlockHitResult) hit).getBlockPos().toImmutable());
                // Left-clicks never break blocks
                return true;
            }
            // Clicking nothing deselects, or sets an air corner while setting bounds
            if(!pressed)
                return false;
            if(!(selection instanceof Bounds bounds)) {
                unselect();
                return false;
            }
            setCorner(player, bounds, cornerInAir(player));
            return true;
        });
    }

    private static void clickBlock(PlayerEntity player, BlockPos pos) {
        if(!player.isCreativeLevelTwoOp())
            return;
        if(selection instanceof Bounds bounds) {
            if(player.isSneaking() && bounds.first() == null)
                cancelBounds(player);
            else
                setCorner(player, bounds, pos);
            return;
        }
        boolean jigsaw = player.getEntityWorld().getBlockState(pos).isOf(Blocks.JIGSAW);
        boolean again = selection instanceof Plug plug && plug.pos().equals(pos);
        if(player.isSneaking()) {
            // With a plug picked, another plug is tied to it
            if(selection instanceof Plug plug && jigsaw && !again)
                send(new PacketBuilderEdit.Join(plug.pos(), pos));
            else
                startBounds(player, pos);
        } else if(!jigsaw) {
            selection = clickSeam(player, pos);
        } else if(again) {
            unselect();
        } else {
            selection = new Plug(pos, List.of());
            send(new PacketBuilderEdit.Fits(pos));
        }
    }

    private static void send(PacketBuilderEdit.Edit edit) {
        ClientPlayNetworking.send(new PacketBuilderEdit(edit));
    }

    private static void startBounds(PlayerEntity player, BlockPos anchor) {
        selection = new Bounds(anchor, null);
        // In chat so the cancel key stays in view
        player.sendMessage(StructureEditing.text("structure_bounds.first", cancelBoundsKey.getBoundKeyLocalizedText()), false);
    }

    private static void cancelBounds(PlayerEntity player) {
        unselect();
        StructureEditing.tell(player, StructureEditing.text("structure_bounds.stopped"));
    }

    private static void setCorner(PlayerEntity player, Bounds bounds, BlockPos corner) {
        if(bounds.first() == null) {
            selection = new Bounds(bounds.anchor(), corner);
            StructureEditing.tell(player, StructureEditing.text("structure_bounds.second"));
            return;
        }
        unselect();
        MinecraftClient.getInstance().setScreen(new BuildSectionScreen(bounds.anchor(), bounds.first(), corner, templateAt(player, bounds.anchor())));
    }

    // Like EditTargets on the server, from what the client was sent
    private static @Nullable Identifier templateAt(PlayerEntity player, BlockPos pos) {
        BuildSections.Section section = BuildSections.at(player.getEntityWorld(), pos);
        for(BuilderSync.ShownPiece piece : player.getAttachedOrElse(BuilderSync.PIECES, List.of())) {
            if(piece.box().contains(pos) && (section == null || EditTarget.volume(piece.box()) < section.volume()))
                return piece.template();
        }
        return section == null ? null : section.template();
    }

    // The first click shows what the block would join, the second makes the plugs
    private static Selection clickSeam(PlayerEntity player, BlockPos pos) {
        if(selection instanceof Seam seam && seam.asker().equals(pos)) {
            send(new PacketBuilderEdit.Join(seam.asker(), seam.answerer()));
            return NOTHING;
        }
        List<BuildSections.Section> sections = BuildSections.near(player.getEntityWorld(), pos);
        BuildSections.Section own = BuildSections.at(sections, pos);
        if(own == null)
            return NOTHING;
        for(Direction side : SEAM_SIDES) {
            BlockPos beside = pos.offset(side);
            BuildSections.Section other = BuildSections.at(sections, beside);
            if(other == null || other.equals(own) || own.box().contains(beside))
                continue;
            StructureEditing.tell(player, StructureEditing.text("section_join.again", own.template().getPath(), other.template().getPath()));
            return new Seam(pos, beside);
        }
        StructureEditing.tell(player, StructureEditing.text("section_join.no_seam", own.template().getPath()));
        return NOTHING;
    }

    static BlockPos cornerInAir(PlayerEntity player) {
        return BlockPos.ofFloored(player.getEyePos().add(player.getRotationVec(1f).multiply(AIR_CORNER_DISTANCE)));
    }

    public static void showJigsawFits(PlayerEntity player, BlockPos pos, List<BlockPos> fits) {
        if(!(selection instanceof Plug plug) || !plug.pos().equals(pos))
            return;
        selection = new Plug(pos, List.copyOf(fits));
        StructureEditing.tell(player, StructureEditing.text(fits.isEmpty() ? "jigsaw_fits.none" : "jigsaw_fits.some", fits.size()));
    }
}
