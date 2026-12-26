package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.resources.datas.races.Race;

import java.util.List;

// One type per race, under the race's id, and the bobber of those who fish
public class NpcEntityTypes {
    public static final EntityType<NpcEntity> HUMAN = register(RaceRegistry.HUMAN);
    public static final EntityType<NpcEntity> ELF = register(RaceRegistry.ELF);
    public static final EntityType<NpcEntity> DWARF = register(RaceRegistry.DWARF);
    public static final EntityType<NpcEntity> HOBBIT = register(RaceRegistry.HOBBIT);
    public static final EntityType<NpcEntity> ORC = register(RaceRegistry.ORC);
    public static final EntityType<NpcEntity> URUK = register(RaceRegistry.URUK);
    public static final EntityType<NpcEntity> GOBLIN = register(RaceRegistry.GOBLIN);
    public static final EntityType<NpcEntity> SNAGA = register(RaceRegistry.SNAGA);

    public static final List<EntityType<NpcEntity>> ALL = List.of(HUMAN, ELF, DWARF, HOBBIT, ORC, URUK, GOBLIN, SNAGA);

    public static final EntityType<NpcBobberEntity> BOBBER = EntitiesME.register("npc_bobber", EntityType.Builder.<NpcBobberEntity>create(NpcBobberEntity::new, SpawnGroup.MISC)
            .dropsNothing().disableSaving().disableSummon().dimensions(0.25f, 0.25f).maxTrackingRange(4).trackingTickInterval(5));

    public static EntityType<NpcEntity> of(RegistryKey<Race> race) {
        return ALL.stream().filter(type -> Registries.ENTITY_TYPE.getId(type).equals(race.getValue())).findFirst()
                .orElseThrow(() -> new IllegalStateException("No NPC entity type for race " + race.getValue()));
    }

    private static EntityType<NpcEntity> register(RegistryKey<Race> race) {
        return EntitiesME.register(race.getValue().getPath(), EntityType.Builder.create(NpcEntity::new, SpawnGroup.MISC).dimensions(0.6f, 1.8f)
                // Sits half a block lower on a mount
                .vehicleAttachment(-0.5f));
    }
}
