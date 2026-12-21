package net.sevenstars.middleearth.features.carving;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BrushItem;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.sound.SoundsME;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Cutting a carving from the screen's text, and brushing one away (about a second of brushing the face). */
public final class CarvingServer {
    private static final int BRUSH_TICKS = 20;

    private record Brushing(BlockPos pos, Direction face, int ticks) {
    }

    private static final Map<UUID, Brushing> BRUSHING = new HashMap<>();

    private CarvingServer() {
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(CarvingPayload.ID, CarvingPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CarvingPayload.ID, (payload, context) -> carve(context.player(), payload));
        UseBlockCallback.EVENT.register(CarvingServer::use);
        ServerTickEvents.END_WORLD_TICK.register(CarvingServer::tickBrushes);
    }

    // the client opens the screen; here only keep the hammer from doing anything else
    private static ActionResult use(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (world.isClient() || player.isSpectator() || !CarvingStore.holdsTools(player)) return ActionResult.PASS;
        return CarvingStore.carvable(world.getBlockState(hit.getBlockPos())) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    private static void carve(ServerPlayerEntity player, CarvingPayload payload) {
        ServerWorld world = player.getEntityWorld();
        BlockPos pos = payload.pos();
        Direction face = payload.face();
        if (!world.isChunkLoaded(pos) || !player.canInteractWithBlockAt(pos, 1.0)) return;
        if (!CarvingStore.holdsTools(player) || !player.canModifyBlocks() || !player.canModifyAt(world, pos)) return;
        BlockState state = world.getBlockState(pos);
        if (!CarvingStore.carvable(state) || CarvingStore.box(world, pos, state) == null) return;
        if (CarvingStore.get(world, pos, face) != null) return;

        CarvingScript script = CarvingScript.byName(payload.script());
        List<String> lines = StoneCarving.clean(payload.lines(), payload.large());
        if (lines.stream().allMatch(String::isEmpty)) return;
        ItemStack chisel = player.getOffHandStack();
        boolean ithildin = payload.ithildin() && script.allowsIthildin() && chisel.isOf(ToolItemsME.MITHRIL_CHISEL);
        if (ithildin && !player.isCreative() && !takeDust(player.getInventory())) return;

        Direction up = CarvingStore.up(face, player.getHorizontalFacing());
        CarvingStore.put(world, new StoneCarving(pos.toImmutable(), face, up, script, lines, ithildin, payload.large()));
        chisel.damage(1, player, EquipmentSlot.OFFHAND);
        Vec3d at = pos.toCenterPos().offset(face, 0.5);
        world.playSound(null, pos, SoundsME.CHISEL_HIT_FIRST, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.05);
    }

    private static boolean takeDust(PlayerInventory inventory) {
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isOf(ResourceItemsME.ITHILDIN_DUST)) {
                stack.decrement(1);
                return true;
            }
        }
        return false;
    }

    private static void tickBrushes(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            UUID id = player.getUuid();
            ItemStack brush = player.getActiveItem();
            if (!player.isUsingItem() || !(brush.getItem() instanceof BrushItem)
                    || !(player.raycast(player.getBlockInteractionRange(), 1.0F, false) instanceof BlockHitResult hit)
                    || hit.getType() != HitResult.Type.BLOCK || CarvingStore.get(world, hit.getBlockPos(), hit.getSide()) == null) {
                BRUSHING.remove(id);
                continue;
            }
            BlockPos pos = hit.getBlockPos();
            Brushing last = BRUSHING.get(id);
            int ticks = last != null && last.pos().equals(pos) && last.face() == hit.getSide() ? last.ticks() + 1 : 1;
            if (ticks < BRUSH_TICKS) {
                BRUSHING.put(id, new Brushing(pos.toImmutable(), hit.getSide(), ticks));
                continue;
            }
            BRUSHING.remove(id);
            if (!player.canModifyAt(world, pos) || !CarvingStore.remove(world, pos, hit.getSide())) continue;
            brush.damage(1, player, player.getActiveHand() == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            Vec3d at = pos.toCenterPos().offset(hit.getSide(), 0.5);
            world.playSound(null, pos, SoundEvents.ITEM_BRUSH_BRUSHING_GRAVEL_COMPLETE, SoundCategory.PLAYERS, 1.0F, 1.0F);
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, world.getBlockState(pos)), at.x, at.y, at.z,
                    18, 0.3, 0.3, 0.3, 0.05);
        }
    }
}
