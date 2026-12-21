package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.TreeConfiguredFeatureRegistryME;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.trunks.ProceduralTreePlacer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Bonemeal ageing for procedural trees grown from saplings. Such a tree is grown here from a stored seed (not by
 * TreeFeature), and its feature, seed and age are kept in the chunk under the trunk base; wild trees keep nothing.
 * Bonemeal on the bottom two trunk blocks may regrow the same seed one age step older. Both the old and the new
 * tree are planned in memory first: nothing changes unless all the old wood is still there (otherwise the record
 * is dropped for good) and every cell the bigger tree needs is free or the old tree's own.
 */
public final class TreeAgeing {
    public static final float STEP = 0.1f;
    public static final float CHANCE = 0.25f;

    public record TreeRecord(BlockPos pos, RegistryKey<ConfiguredFeature<?, ?>> feature, long seed, float age) {
        static final Codec<TreeRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(TreeRecord::pos),
                RegistryKey.createCodec(RegistryKeys.CONFIGURED_FEATURE).fieldOf("feature").forGetter(TreeRecord::feature),
                Codec.LONG.fieldOf("seed").forGetter(TreeRecord::seed),
                Codec.FLOAT.fieldOf("age").forGetter(TreeRecord::age)
        ).apply(instance, TreeRecord::new));
    }

    public static final AttachmentType<List<TreeRecord>> TREES = AttachmentRegistry.create(MiddleEarth.id("sapling_trees"),
            builder -> builder.persistent(TreeRecord.CODEC.listOf()));

    public enum Outcome { GROWN, NOT_YET, FULL_GROWN, BLOCKED, CHOPPED }

    public static void register() {
        UseBlockCallback.EVENT.register(TreeAgeing::useBonemeal);
    }

    public static boolean isProcedural(ConfiguredFeature<?, ?> feature) {
        return feature.config() instanceof TreeFeatureConfig config && config.trunkPlacer instanceof ProceduralTreePlacer && config.rootPlacer.isEmpty();
    }

    // In Middle-earth vanilla oak and cherry saplings grow ME's oak and cherry (with bees for vanilla's bee variants); elsewhere nothing changes
    public static ConfiguredFeature<?, ?> middleEarthStandIn(ServerWorld world, ConfiguredFeature<?, ?> feature) {
        return middleEarthStandIn(world.getRegistryKey(), world.getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE), feature);
    }

    public static ConfiguredFeature<?, ?> middleEarthStandIn(RegistryKey<World> dimension, Registry<ConfiguredFeature<?, ?>> registry, ConfiguredFeature<?, ?> feature) {
        if (dimension != DimensionRegistryME.ME_WORLD_KEY) return feature;
        Identifier id = registry.getId(feature);
        if (id == null || !id.getNamespace().equals("minecraft")) return feature;
        boolean bees = id.getPath().contains("bees");
        RegistryKey<ConfiguredFeature<?, ?>> standIn;
        if (id.getPath().startsWith("oak") || id.getPath().startsWith("fancy_oak")) {
            standIn = bees ? TreeConfiguredFeatureRegistryME.BEES_OAK_TREE_KEY : TreeConfiguredFeatureRegistryME.OAK_TREE_KEY;
        } else if (id.getPath().startsWith("cherry")) {
            standIn = bees ? TreeConfiguredFeatureRegistryME.BEES_CHERRY_TREE_KEY : TreeConfiguredFeatureRegistryME.CHERRY_TREE_KEY;
        } else {
            return feature;
        }
        return registry.getOptionalValue(standIn).orElse(feature);
    }

    // Grows a sapling's procedural tree and remembers it. Fails (the sapling stays) when the trunk has no room
    public static boolean growSapling(ServerWorld world, ConfiguredFeature<?, ?> feature, Random random, BlockPos pos) {
        TreeFeatureConfig config = (TreeFeatureConfig) feature.config();
        long seed = random.nextLong();
        TreePlan plan = TreePlan.of(config, pos, seed, null);
        if (plan.wood.isEmpty()) return false;
        for (BlockPos cell : plan.wood.keySet()) {
            // roots may push into the ground; only the trunk above it needs room
            boolean trunk = cell.getY() >= pos.getY() && Math.abs(cell.getX() - pos.getX()) <= 1 && Math.abs(cell.getZ() - pos.getZ()) <= 1;
            if (trunk && !TreePlan.isFree(world.getBlockState(cell))) return false;
        }
        plan.place(world, null);
        world.getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE).getKey(feature)
                .ifPresent(key -> save(world, new TreeRecord(pos.toImmutable(), key, seed, plan.age)));
        return true;
    }

    private static ActionResult useBonemeal(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        ItemStack stack = player.getStackInHand(hand);
        if (!stack.isOf(Items.BONE_MEAL) || player.isSpectator() || !(world instanceof ServerWorld server)) return ActionResult.PASS;
        BlockPos clicked = hit.getBlockPos();
        if (!TreeParts.isTreeWood(server.getBlockState(clicked))) return ActionResult.PASS;
        TreeRecord record = find(server, clicked);
        if (record == null) return ActionResult.PASS;

        Outcome outcome = age(server, record, () -> {
            stack.decrementUnlessCreative(1, player);
            return server.getRandom().nextFloat() < CHANCE;
        });
        player.swingHand(hand, true);
        if (outcome == Outcome.GROWN || outcome == Outcome.NOT_YET) {
            server.syncWorldEvent(WorldEvents.BONE_MEAL_USED, clicked, outcome == Outcome.GROWN ? 15 : 5);
        } else {
            server.spawnParticles(ParticleTypes.SMOKE, clicked.getX() + 0.5, clicked.getY() + 0.5, clicked.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.01);
        }
        return ActionResult.SUCCESS;
    }

    public interface Roll {
        boolean pay();
    }

    // Checks the stored tree, and only when it can age asks the roll (which spends the bonemeal) whether it does
    public static Outcome age(ServerWorld world, TreeRecord record, Roll roll) {
        Optional<ConfiguredFeature<?, ?>> feature = world.getRegistryManager().getOrThrow(RegistryKeys.CONFIGURED_FEATURE).getOptionalValue(record.feature());
        if (feature.isEmpty() || !isProcedural(feature.get())) {
            remove(world, record.pos());
            return Outcome.CHOPPED;
        }
        TreeFeatureConfig config = (TreeFeatureConfig) feature.get().config();
        float maxAge = ((ProceduralTreePlacer) config.trunkPlacer).growth().ageMax();
        if (record.age() >= maxAge - 1e-4f) return Outcome.FULL_GROWN;

        TreePlan old = TreePlan.of(config, record.pos(), record.seed(), record.age());
        if (old.isChopped(world)) {
            remove(world, record.pos());
            return Outcome.CHOPPED;
        }
        TreePlan grown = TreePlan.of(config, record.pos(), record.seed(), Math.min(maxAge, record.age() + STEP));
        if (!grown.fits(world, old)) return Outcome.BLOCKED;
        if (!roll.pay()) return Outcome.NOT_YET;
        grown.place(world, old);
        save(world, new TreeRecord(record.pos(), record.feature(), record.seed(), grown.age));
        return Outcome.GROWN;
    }

    // A record whose base is within 2 blocks sideways of the clicked block and at its height or one below
    @Nullable
    public static TreeRecord find(ServerWorld world, BlockPos clicked) {
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) chunks.add(new ChunkPos(clicked.add(dx, 0, dz)));
        }
        TreeRecord best = null;
        for (ChunkPos chunkPos : chunks) {
            if (!world.isChunkLoaded(chunkPos.x, chunkPos.z)) continue;
            for (TreeRecord record : world.getChunk(chunkPos.x, chunkPos.z).getAttachedOrElse(TREES, List.of())) {
                BlockPos pos = record.pos();
                int dy = clicked.getY() - pos.getY();
                if (dy < 0 || dy > 1 || Math.abs(clicked.getX() - pos.getX()) > 2 || Math.abs(clicked.getZ() - pos.getZ()) > 2) continue;
                if (best == null || pos.getSquaredDistance(clicked) < best.pos().getSquaredDistance(clicked)) best = record;
            }
        }
        return best;
    }

    private static void save(ServerWorld world, TreeRecord record) {
        WorldChunk chunk = world.getWorldChunk(record.pos());
        List<TreeRecord> records = new ArrayList<>(chunk.getAttachedOrElse(TREES, List.of()));
        records.removeIf(r -> r.pos().equals(record.pos()));
        records.add(record);
        chunk.setAttached(TREES, List.copyOf(records));
        chunk.markNeedsSaving();
    }

    private static void remove(ServerWorld world, BlockPos pos) {
        WorldChunk chunk = world.getWorldChunk(pos);
        List<TreeRecord> records = new ArrayList<>(chunk.getAttachedOrElse(TREES, List.of()));
        if (records.removeIf(r -> r.pos().equals(pos))) {
            chunk.setAttached(TREES, records.isEmpty() ? null : List.copyOf(records));
            chunk.markNeedsSaving();
        }
    }
}
