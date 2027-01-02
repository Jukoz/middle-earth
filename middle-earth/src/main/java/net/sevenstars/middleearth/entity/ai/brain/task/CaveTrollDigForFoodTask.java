package net.sevenstars.middleearth.entity.ai.brain.task;

import com.google.common.collect.ImmutableMap;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.brain.MemoryModuleState;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.MultiTickTask;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.api.registries.brain.MemoryModulesAPI;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.ai.brain.MemoryModulesME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntity;

import java.util.List;

public class CaveTrollDigForFoodTask extends MultiTickTask<CaveTrollEntity> {
    private static final RegistryKey<LootTable> SCAVENGING_LOOT_TABLE = RegistryKey.of(RegistryKeys.LOOT_TABLE, MiddleEarth.id("gameplay/cave_troll_scavenging"));

    public CaveTrollDigForFoodTask() {
        super(
                ImmutableMap.of(
                        MemoryModuleType.WALK_TARGET,
                        MemoryModuleState.VALUE_ABSENT,
                        MemoryModuleType.ATTACK_TARGET,
                        MemoryModuleState.VALUE_ABSENT,
                        MemoryModulesME.DIG_FOR_FOOD_COOLDOWN,
                        MemoryModuleState.VALUE_ABSENT
                ),
                100
        );
    }

    @Override
    protected void run(ServerWorld world, CaveTrollEntity entity, long time) {
        entity.setScavenging(true);
        entity.getBrain().forget(MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected void finishRunning(ServerWorld world, CaveTrollEntity entity, long time) {
        entity.setScavenging(false);
        // Interrupted
        if(!this.isTimeLimitExceeded(time)) {
            return;
        }
        entity.getBrain().remember(MemoryModulesME.DIG_FOR_FOOD_COOLDOWN, 2400 + entity.getRandom().nextInt(1200));
        entity.getBrain().remember(MemoryModulesAPI.ACTION_TIMEOUT, 200);

        LootTable lootTable = world.getServer().getReloadableRegistries().getLootTable(SCAVENGING_LOOT_TABLE);
        LootWorldContext lootContext = new LootWorldContext.Builder(world)
                .add(LootContextParameters.THIS_ENTITY, entity)
                .add(LootContextParameters.ORIGIN, entity.getEntityPos())
                .build(LootContextTypes.CHEST);
        List<ItemStack> items = lootTable.generateLoot(lootContext);

        if(!items.isEmpty()) {
            ItemStack itemStack = items.getFirst();
            entity.dropStack(world, entity.getMainHandStack().copyAndEmpty());
            entity.equipStack(EquipmentSlot.MAINHAND, itemStack);
        }

    }

    @Override
    protected boolean shouldKeepRunning(ServerWorld world, CaveTrollEntity entity, long time) {
        return hasRequiredMemoryState(entity);
    }
}
