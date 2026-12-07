package net.sevenstars.middleearth.features.smithing.block.castingbench;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleRecipes;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * Right-clicks on a Casting Bench, and the pour into it. Locking Crucible Tongs holding molten metal are left to the
 * tongs, which pour on a click (CruciblePour). Otherwise: on a cast, tongs take one piece (a bare hand burns
 * on a hot one and picks up a whole cold one); on empty moulds a click turns the group to the next mould and a held click
 * opens the mould wheel, as the wheel key does. Server side.
 */
public final class CastingBenchClicks {
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".casting_bench.";
    private static final int NUGGET_MB = 16;
    // a held use repeats every 4 ticks; a use within REPEAT ticks of the last on the same bench is the same hold
    private static final int REPEAT = 6, HOLD_TICKS = 10;
    private static final Map<PlayerEntity, Hold> HOLDS = new WeakHashMap<>();

    private record Hold(BlockPos pos, long start, long last, boolean opened) {}

    private CastingBenchClicks() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockState state = world.getBlockState(hit.getBlockPos());
            if (player.isSpectator() || !(state.getBlock() instanceof CastingBenchBlock)) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND) return ActionResult.FAIL;
            if (CrucibleTongsItem.load(player.getMainHandStack()) != null) return ActionResult.PASS;
            if (world instanceof ServerWorld server && player instanceof ServerPlayerEntity serverPlayer) click(server, serverPlayer, hit);
            // off-hand tongs taking the cast swing the off hand
            else if (world.getBlockEntity(hit.getBlockPos()) instanceof CastingBenchBlockEntity bench && bench.hasCast()
                && RefineryTongsItem.emptyTongs(player) == player.getOffHandStack()) {
                return RefineryTongsItem.swingOffHand(world, player);
            }
            return ActionResult.SUCCESS;
        });
    }

    private static void click(ServerWorld world, ServerPlayerEntity player, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        if (!(world.getBlockEntity(pos) instanceof CastingBenchBlockEntity bench)) return;
        if (!bench.hasCast()) {
            emptyClick(world, player, hit);
            return;
        }
        if (bench.liquid(world.getTime())) {
            player.sendMessage(Text.translatable(LANG + "liquid"), true);
            return;
        }
        ItemStack grip = RefineryTongsItem.emptyTongs(player);
        if (grip != null) {
            RefineryTongsItem.hold(grip, bench.take());
            RefineryTongsItem.wear(player, grip);
        } else if (RefineryTongsItem.isTongs(player.getMainHandStack()) || RefineryTongsItem.isTongs(player.getOffHandStack())) {
            player.sendMessage(Text.translatable("message." + MiddleEarth.MOD_ID + ".anvil.grip_one"), true);
            return;
        } else if (bench.heat() > 0) {
            RefineryTongsItem.burn(world, player);
            return;
        } else {
            player.getInventory().offerOrDrop(bench.take(bench.cast().getCount()));
        }
        world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_PLACE, SoundCategory.BLOCKS, 0.6F, 1.3F);
    }

    private static void emptyClick(ServerWorld world, ServerPlayerEntity player, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        long now = world.getTime();
        Hold hold = HOLDS.get(player);
        if (hold != null && hold.pos.equals(pos) && now - hold.last <= REPEAT) {
            boolean open = !hold.opened && now - hold.start >= HOLD_TICKS;
            HOLDS.put(player, new Hold(pos, hold.start, now, hold.opened || open));
            if (open) ActionWheels.open(player, WheelTarget.block(pos, hit.getSide()));
            return;
        }
        HOLDS.put(player, new Hold(pos, now, now, false));
        CrucibleMould[] moulds = CrucibleMould.values();
        CrucibleMould next = moulds[(world.getBlockState(pos).get(CastingBenchBlock.MOULD).ordinal() + 1) % moulds.length];
        if (!CastingBenchBlock.setMould(world, pos, next)) return;
        player.sendMessage(Text.translatable("wheel." + MiddleEarth.MOD_ID + ".crucible.mould." + next.asString()), true);
        world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT, SoundCategory.BLOCKS, 0.6F, 1.2F);
    }

    /** The bench the player is looking at, or null. */
    public static @Nullable BlockPos aimed(PlayerEntity player) {
        if (!(player.raycast(player.getBlockInteractionRange(), 0, false) instanceof BlockHitResult hit)) return null;
        return CastingBenchBlock.isBench(player.getEntityWorld(), hit.getBlockPos()) ? hit.getBlockPos() : null;
    }

    /** Why the held crucible can't pour into the group at {@code pos} now, or null if it can. */
    public static @Nullable Text refusal(World world, BlockPos pos, CrucibleLoad load) {
        List<BlockPos> members = CastingBenchBlock.group(world, pos);
        if (members.isEmpty()) return null;
        if (members.stream().anyMatch(m -> world.getBlockEntity(m) instanceof CastingBenchBlockEntity b && b.hasCast())) {
            return Text.translatable(LANG + "full");
        }
        if (load.storage() <= 0) return Text.translatable(LANG + "no_metal");
        if (!load.molten(world.getTime())) return Text.translatable(LANG + "cold");
        CrucibleMould mould = world.getBlockState(pos).get(CastingBenchBlock.MOULD);
        if (load.storage() < per(mould)) return Text.translatable(LANG + "short", String.format("%.1f", per(mould) / 144F));
        return null;
    }

    /**
     * Pours one group's worth from the tongs onto the bench at {@code pos}, from where it spreads to the rest of the
     * group (BenchFlow): as many whole pieces as the crucible holds, each bench's mould filled in turn, the benches the
     * metal reaches first filled first. Returns the tongs' load after.
     */
    public static CrucibleLoad pour(ServerWorld world, PlayerEntity player, BlockPos pos, CrucibleLoad load) {
        Text refused = refusal(world, pos, load);
        if (refused != null) {
            player.sendMessage(refused, true);
            return load;
        }
        List<BlockPos> members = new java.util.ArrayList<>(CastingBenchBlock.group(world, pos));
        CrucibleMould mould = world.getBlockState(pos).get(CastingBenchBlock.MOULD);
        BenchShape source = world.getBlockState(pos).get(CastingBenchBlock.SHAPE);
        members.sort(java.util.Comparator.comparingInt(m -> BenchFlow.fillTicks(mould, source, m.subtract(pos))));
        MetalTypes metal = Objects.requireNonNullElse(MetalTypes.fromValue(load.metal()), MetalTypes.EMPTY);
        int left = load.storage(), used = 0, per = per(mould);
        for (BlockPos m : members) {
            if (!(world.getBlockEntity(m) instanceof CastingBenchBlockEntity bench)) continue;
            int count = Math.min(BenchCells.capacity(mould), left / per), amount = count * per;
            if (count <= 0) break;
            ItemStack piece = CrucibleRecipes.cast(world, metal, mould);
            if (piece.isEmpty()) {
                player.sendMessage(Text.translatable(LANG + "no_mould"), true);
                break;
            }
            piece.setCount(count);
            bench.land(piece, mould, metal, world.getTime(), m.subtract(pos));
            left -= amount;
            used += amount;
        }
        if (used == 0) return load;
        Vec3d at = top(world, pos);
        world.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.6F, 1.2F);
        world.spawnParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 6 * members.size(), 0.3, 0.05, 0.3, 0.01);
        return left <= 0 ? new CrucibleLoad(load.inputs(), 0, "empty", 0, load.since())
            : new CrucibleLoad(load.inputs(), left, load.metal(), load.heat(), load.since());
    }

    /** The metal one piece of this mould takes. */
    public static int per(CrucibleMould mould) {
        return mould == CrucibleMould.NUGGET ? NUGGET_MB : mould.amount;
    }

    /** Where the stream lands on the bench at {@code pos}: the mould cell nearest its middle. */
    public static Vec3d top(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CastingBenchBlock)) return Vec3d.ofCenter(pos);
        float[] at = BenchFlow.landing(state.get(CastingBenchBlock.MOULD), state.get(CastingBenchBlock.SHAPE));
        return new Vec3d(pos.getX() + at[0] / 16, pos.getY() + CastingBenchBlock.TOP / 16.0, pos.getZ() + at[1] / 16);
    }
}
