package net.sevenstars.middleearth.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.enchantments.EnchantmentsME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;
import net.sevenstars.middleearth.entity.beasts.cave_troll.RiderSwing;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.utils.TwoHandedItems;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.statusEffects.StatusEffectRegistryME;
import net.sevenstars.middleearth.world.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.world.StartInMiddleEarth;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class EventRegistryME {
    private static final String GOT_STARTER_ITEM = MiddleEarth.MOD_ID + ".received_starter_item";

    public static void register(){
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

        UseItemCallback.EVENT.register((player, world, hand) -> refuseBlockedOffHand(player, hand));
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> refuseBlockedOffHand(player, hand));
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> refuseBlockedOffHand(player, hand));

        // Before any world exists, so the first chunks already use the right seed
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                MiddleEarthHeightMap.setSeed(server.getSaveProperties().getGeneratorOptions().getSeed()));

        ServerPlayConnectionEvents.JOIN.register((serverPlayNetworkHandler, packetSender, minecraftServer) -> {
            ServerPlayerEntity player = serverPlayNetworkHandler.getPlayer();
            StartInMiddleEarth.startOnboarding(player);

            RaceUtil.applyRace(player);

            if(!player.getCommandTags().contains(GOT_STARTER_ITEM)) {
                ItemStack starterItem = new ItemStack(ResourceItemsME.PLAYER_BOOK);
                player.getInventory().offerOrDrop(starterItem);
                player.addCommandTag(GOT_STARTER_ITEM);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> FactionUtil.revokeReset(handler.getPlayer()));

        // Vanilla keeps attribute bases through death but drops the race's modifiers
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            // Leaving the End copies everything
            if(alive)
                return;
            RaceUtil.applyRace(newPlayer);
        });

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if(!ServerConfigME.ENABLE_KEEP_RACE_ON_DIMENSION_SWAP
                    && DimensionRegistryME.isInMiddleEarth(origin) != DimensionRegistryME.isInMiddleEarth(destination))
                RaceUtil.applyRace(player);
        });

        // LivingEntityMixin only tells the players who are near when the effect starts
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            if(entity instanceof LivingEntity livingEntity) {
                StatusEffectInstance restrained = livingEntity.getStatusEffect(StatusEffectRegistryME.RESTRAINED);
                if(restrained != null) {
                    player.networkHandler.sendPacket(new EntityStatusEffectS2CPacket(entity.getId(), restrained, false));
                }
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

            if (hasEnchant && blockState.isIn(BlockTags.LOGS)) {
                if (!playerEntity.isCreative() && !playerEntity.isSneaking()) {
                    if (toolComponent != null && toolComponent.isCorrectForDrops(blockState)){
                        int limit = 16;
                        if(level == 2) limit = 64;
                        else if(level == 3) limit = 256;
                        breakTopLogs(world, playerEntity, blockPos, stack, hardness, limit);
                    }
                }
            }
        });
    }

    private static ActionResult refuseBlockedOffHand(PlayerEntity player, Hand hand) {
        return hand == Hand.OFF_HAND && TwoHandedItems.isOffHandBlocked(player) ? ActionResult.FAIL : ActionResult.PASS;
    }

    private static void breakTopLogs(World world, PlayerEntity player, BlockPos blockPos, ItemStack stack, float hardness, int limit) {
        // The mined log counts towards the limit
        int maxLogs = limit - 1;
        Set<BlockPos> logs = new LinkedHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>(List.of(blockPos));
        while(!queue.isEmpty() && logs.size() < maxLogs) {
            BlockPos above = queue.poll().up();
            for(BlockPos pos : BlockPos.iterate(above.add(-2, 0, -2), above.add(2, 0, 2))) {
                if(logs.size() < maxLogs && world.getBlockState(pos).isIn(BlockTags.LOGS)) {
                    BlockPos log = pos.toImmutable();
                    if(logs.add(log)) queue.add(log);
                }
            }
        }
        for(BlockPos log : logs) {
            breakAndDamage(world, player, log, stack, hardness);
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

                    // Spawn protection, world border, adventure mode and claim mods only checked the block the player mined
                    if(!world.canEntityModifyAt(player, blockpos)
                            || player.isBlockBreakingRestricted(world, blockpos, player.getGameMode())
                            || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, blockpos, blockState, blockEntity)) return;

                    player.incrementStat(Stats.MINED.getOrCreateStat(blockState.getBlock()));
                    Block.dropStacks(blockState, world, blockpos, blockEntity, player, stack);
                    world.breakBlock(blockpos, false, player);
                    stack.postMine(world, blockState, blockpos, player);
                }
            }
        }
    }
}
