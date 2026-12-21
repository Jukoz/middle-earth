package net.sevenstars.middleearth.event;

import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeAgeing;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerData;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts;
import java.util.ArrayList;
import java.util.List;
import net.sevenstars.middleearth.features.generation.StartInMiddleEarth;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

import java.util.Objects;

public class EventRegistryME {
    private static final String GOT_STARTER_ITEM = MiddleEarth.MOD_ID + ".received_starter_item";

    public static void register(){
        TreeAgeing.register();
        // before the spawn chunks generate; set on join, they got seed 0
        ServerWorldEvents.LOAD.register((server, world) -> MiddleEarthHeightMap.setSeed(world.getSeed()));

        // The client passes so the attack packet still reaches the server, which swaps the rider's hit for the troll's
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            CaveTrollEntity troll = RiderSwing.steeredTroll(player);
            if(troll != null && troll != entity) {
                if(world instanceof ServerWorld serverWorld) {
                    RiderSwing.swing(serverWorld, troll, player, entity);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((serverPlayNetworkHandler, packetSender, minecraftServer) -> {
            ServerPlayerEntity player = serverPlayNetworkHandler.getPlayer();

            StartInMiddleEarth.onJoin(player);

            PlayerData data = StateSaverAndLoader.getPlayerState(player);
            if(data == null)
                return;
            if(data != null && data.getRace() != null){
                RaceUtil.reset(player);
                boolean isInMiddleEarth = DimensionRegistryME.isInMiddleEarth(player.getEntityWorld());
                if(isInMiddleEarth){
                    RaceUtil.initializeRace(player);
                } else if(ServerConfigME.ENABLE_KEEP_RACE_ON_DIMENSION_SWAP){
                    RaceUtil.initializeRace(player);
                }
            }

            if(!player.getCommandTags().contains(GOT_STARTER_ITEM)) {
                ItemStack starterItem = new ItemStack(ResourceItemsME.PLAYER_BOOK);
                player.getInventory().offerOrDrop(starterItem);
                player.addCommandTag(GOT_STARTER_ITEM);
            }
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity, damageSource) -> {
            if(entity instanceof PlayerEntity playerEntity) {
                ItemStack stack = Objects.requireNonNull(playerEntity.getMainHandStack());
                RegistryEntry<Enchantment> enchantmentRegistryEntry = world.getRegistryManager()
                        .getOrThrow(RegistryKeys.ENCHANTMENT).getOptional(EnchantmentsME.BEHEADING).orElseThrow();
                boolean hasEnchant = stack.getEnchantments().getEnchantments().contains(enchantmentRegistryEntry);

                if (hasEnchant) {
                    ItemStack drop = ItemStack.EMPTY;
                    if(killedEntity instanceof PlayerEntity killedPlayer) {
                        drop = new ItemStack(Items.PLAYER_HEAD);
                        drop.set(DataComponentTypes.PROFILE, ProfileComponent.ofStatic(killedPlayer.getGameProfile()));
                    }
                    if(!drop.isEmpty()) {
                        killedEntity.dropStack(world, drop);
                    }
                }
            }
        });

        PlayerBlockBreakEvents.AFTER.register((world, playerEntity, blockPos, blockState, blockEntity) -> {
            ItemStack stack = Objects.requireNonNull(playerEntity.getMainHandStack());
            ToolComponent toolComponent = stack.get(DataComponentTypes.TOOL);
            RegistryEntry<Enchantment> enchantmentRegistryEntry = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOptional(EnchantmentsME.HEWING).orElseThrow();
            boolean hasEnchant = stack.getEnchantments().getEnchantments().contains(enchantmentRegistryEntry);
            int level = EnchantmentHelper.getLevel(enchantmentRegistryEntry, stack);
            float hardness = blockState.getBlock().getHardness();

            if (hasEnchant) {
                if (!playerEntity.isCreative() && !playerEntity.isSneaking()) {
                    if (toolComponent != null && toolComponent.isCorrectForDrops(blockState)){
                        if (playerEntity.getFacing() == Direction.DOWN || playerEntity.getFacing() == Direction.UP){
                            if (level == 1){
                                level1BreakVertical(world, playerEntity, blockPos, stack, hardness);
                            } else if (level == 2){
                                level2BreakVertical(world, playerEntity, blockPos, stack, hardness);
                            } else {
                                level3BreakVertical(world, playerEntity, blockPos, stack, hardness);
                            }
                        } else {
                            if (level == 1){
                                level1Break(world, playerEntity, blockPos, stack, hardness);
                            } else if (level == 2){
                                level2Break(world, playerEntity, blockPos, stack, hardness);
                            } else {
                                level3Break(world, playerEntity, blockPos, stack, hardness);
                            }
                        }
                    }
                }
            }
        });

        PlayerBlockBreakEvents.AFTER.register((world, playerEntity, blockPos, blockState, blockEntity) -> {
            ItemStack stack = Objects.requireNonNull(playerEntity.getMainHandStack());
            ToolComponent toolComponent = stack.get(DataComponentTypes.TOOL);
            RegistryEntry<Enchantment> enchantmentRegistryEntry = world.getRegistryManager()
                    .getOrThrow(RegistryKeys.ENCHANTMENT).getOptional(EnchantmentsME.TREE_FELLER).orElseThrow();
            boolean hasEnchant = stack.getEnchantments().getEnchantments().contains(enchantmentRegistryEntry);
            int level = EnchantmentHelper.getLevel(enchantmentRegistryEntry, stack);
            float hardness = blockState.getBlock().getHardness();

            if (hasEnchant && TreeParts.isTreeWood(blockState)) {
                if (!playerEntity.isCreative() && !playerEntity.isSneaking()) {
                    if (toolComponent != null && toolComponent.isCorrectForDrops(blockState)){
                        int blockCount = 16;
                        if(level == 2) blockCount = 64;
                        else if(level == 3) blockCount = 256;
                        fellTree(world, playerEntity, blockPos, stack, hardness, blockCount);
                    }
                }
            }
        });
    }

    // Spreads from the cut through every touching log or generated tree piece (corners included, plus the
    // old 2-block reach upward for sparse trunks), so sideways and drooping branches fall too.
    // The stump stays: nothing below the cut within 2 blocks of it is taken. Highest blocks break first.
    private static void fellTree(World world, PlayerEntity player, BlockPos cut, ItemStack stack, float hardness, int limit) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        List<BlockPos> found = new ArrayList<>();
        seen.add(cut);
        queue.add(cut);
        BlockPos.Mutable next = new BlockPos.Mutable();
        while (!queue.isEmpty() && found.size() < limit) {
            BlockPos pos = queue.poll();
            for (int y = -1; y <= 1; y++) {
                int reach = y == 1 ? 2 : 1;
                for (int x = -reach; x <= reach && found.size() < limit; x++) {
                    for (int z = -reach; z <= reach && found.size() < limit; z++) {
                        if (x == 0 && y == 0 && z == 0) continue;
                        next.set(pos, x, y, z);
                        if (next.getY() < cut.getY() && Math.abs(next.getX() - cut.getX()) <= 2 && Math.abs(next.getZ() - cut.getZ()) <= 2) continue;
                        if (seen.contains(next) || !TreeParts.isTreeWood(world.getBlockState(next))) continue;
                        BlockPos immutable = next.toImmutable();
                        seen.add(immutable);
                        queue.add(immutable);
                        found.add(immutable);
                    }
                }
            }
        }
        found.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
        for (BlockPos pos : found) {
            breakAndDamage(world, player, pos, stack, hardness);
        }
    }

    private static void level1BreakVertical(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness){
        float yaw = player.getYaw();
        if((yaw >= -45 && yaw <= 45) || yaw <= -135 || yaw >= 135){
            breakAndDamage(world, player, blockPos.offset(Direction.NORTH), stack, hardness);
            breakAndDamage(world, player, blockPos.offset(Direction.SOUTH), stack, hardness);
        } else {
            breakAndDamage(world, player, blockPos.offset(Direction.WEST), stack, hardness);
            breakAndDamage(world, player, blockPos.offset(Direction.EAST), stack, hardness);
        }
    }

    private static void level2BreakVertical(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness){
        breakAndDamage(world, player, blockPos.offset(Direction.NORTH), stack, hardness);
        breakAndDamage(world, player, blockPos.offset(Direction.EAST), stack, hardness);
        breakAndDamage(world, player, blockPos.offset(Direction.SOUTH), stack, hardness);
        breakAndDamage(world, player, blockPos.offset(Direction.WEST), stack, hardness);
    }

    private static void level3BreakVertical(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness){
        BlockPos blockPosNorth = blockPos.offset(Direction.NORTH);
        BlockPos blockPosSouth = blockPos.offset(Direction.SOUTH);

        breakAndDamage(world, player, blockPosNorth, stack, hardness);
        breakAndDamage(world, player, blockPosNorth.offset(Direction.EAST), stack, hardness);
        breakAndDamage(world, player, blockPosNorth.offset(Direction.WEST), stack, hardness);

        breakAndDamage(world, player, blockPos.offset(Direction.EAST), stack, hardness);

        breakAndDamage(world, player, blockPosSouth, stack, hardness);
        breakAndDamage(world, player, blockPosSouth.offset(Direction.EAST), stack, hardness);
        breakAndDamage(world, player, blockPosSouth.offset(Direction.WEST), stack, hardness);

        breakAndDamage(world, player, blockPos.offset(Direction.WEST), stack, hardness);
    }

    private static void level1Break(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness){
        BlockPos blockPosUp = blockPos.up();
        BlockPos blockPosDown = blockPos.down();

        breakAndDamage(world, player, blockPosUp, stack, hardness);
        breakAndDamage(world, player, blockPosDown, stack, hardness);
    }

    private static void level2Break(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness){
        BlockPos blockPosUp = blockPos.up();
        BlockPos blockPosDown = blockPos.down();

        breakAndDamage(world, player, blockPosUp, stack, hardness);

        breakAndDamage(world, player, blockPos.offset(player.getFacing().rotateYClockwise()), stack, hardness);
        breakAndDamage(world, player, blockPos.offset(player.getFacing().rotateYCounterclockwise()), stack, hardness);

        breakAndDamage(world, player, blockPosDown, stack, hardness);
    }

    private static void level3Break(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness){
        BlockPos blockPosUp = blockPos.up();
        BlockPos blockPosDown = blockPos.down();

        breakAndDamage(world, player, blockPosUp, stack, hardness);
        breakAndDamage(world, player, blockPosUp.offset(player.getFacing().rotateYClockwise()), stack, hardness);
        breakAndDamage(world, player, blockPosUp.offset(player.getFacing().rotateYCounterclockwise()), stack, hardness);

        breakAndDamage(world, player, blockPos.offset(player.getFacing().rotateYClockwise()), stack, hardness);
        breakAndDamage(world, player, blockPos.offset(player.getFacing().rotateYCounterclockwise()), stack, hardness);

        breakAndDamage(world, player, blockPosDown, stack, hardness);
        breakAndDamage(world, player, blockPosDown.offset(player.getFacing().rotateYClockwise()), stack, hardness);
        breakAndDamage(world, player, blockPosDown.offset(player.getFacing().rotateYCounterclockwise()), stack, hardness);
    }

    private static void breakAndDamage(World world, PlayerEntity player, BlockPos blockpos, ItemStack stack, float hardness){
        ToolComponent toolComponent = stack.get(DataComponentTypes.TOOL);
        BlockState blockState = world.getBlockState(blockpos);

        if (!blockState.isAir() && toolComponent != null) {
            if (toolComponent.isCorrectForDrops(blockState)) {
                if (blockState.getBlock().getHardness() <= hardness) {
                    BlockEntity blockEntity = blockState.hasBlockEntity()
                            ? world.getBlockEntity(blockpos)
                            : null;

                    player.incrementStat(Stats.MINED.getOrCreateStat(blockState.getBlock()));
                    Block.dropStacks(blockState, world, blockpos, blockEntity, player, stack);
                    world.breakBlock(blockpos, false, player);
                    stack.postMine(world, blockState, blockpos, player);
                }
            }
        }
    }
}
