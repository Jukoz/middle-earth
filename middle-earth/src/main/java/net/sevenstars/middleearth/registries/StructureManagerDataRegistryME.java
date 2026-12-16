package net.sevenstars.middleearth.registries;

import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.features.npcs.types.NpcRegistry;
import net.sevenstars.middleearth.resources.datas.structure_manager_datas.SpawnNestNodeData;
import net.sevenstars.middleearth.resources.datas.structure_manager_datas.StructureManagerData;
import net.sevenstars.middleearth.resources.datas.structure_manager_datas.StructureSpawnNestPool;

import java.util.List;
import java.util.Optional;

public class StructureManagerDataRegistryME {
    public final static StructureManagerData GONDOR_GENERIC_NESTS;
    public final static StructureManagerData EREBOR_GENERIC_NESTS;
    public final static StructureManagerData DALE_KEEP_NESTS;

    public static void bootstrap(Registerable<StructureManagerData> context) {
        RegistryEntryLookup<StructureManagerData> structureDataRegistryEntryLookup = context.getRegistryLookup(DynamicRegistriesME.STRUCTURE_MANAGER_DATA);
        // [TEMPLATE]
        register(context, structureDataRegistryEntryLookup, GONDOR_GENERIC_NESTS);
        register(context, structureDataRegistryEntryLookup, EREBOR_GENERIC_NESTS);
        register(context, structureDataRegistryEntryLookup, DALE_KEEP_NESTS);
    }

    private static StructureManagerData register(Registerable<StructureManagerData> context, RegistryEntryLookup<StructureManagerData> registryEntryLookup, StructureManagerData structureManagerData) {
        RegistryKey<StructureManagerData> registryKey = RegistryKey.of(DynamicRegistriesME.STRUCTURE_MANAGER_DATA, structureManagerData.getId());
        String name = registryKey.getValue().getPath();
        RegistryKey<StructureManagerData> structureDataKey = RegistryKey.of(DynamicRegistriesME.STRUCTURE_MANAGER_DATA, Identifier.of(MiddleEarth.MOD_ID,name));

        Optional<RegistryEntry.Reference<StructureManagerData>> optionalStructureDataReference = registryEntryLookup.getOptional(registryKey);
        optionalStructureDataReference.ifPresent(biomeReference -> context.register(structureDataKey, structureManagerData));
        
        return structureManagerData;
    }

    static {
        GONDOR_GENERIC_NESTS = new StructureManagerData(Identifier.of(MiddleEarth.MOD_ID, "gondor_generic_nests"), List.of(
            new SpawnNestNodeData(MiddleEarth.ofId("gondor_generic_nests.captain_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.GONDOR_LEADER, 1).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.GONDOR_KNIGHT, 2).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.GONDOR_VETERAN, 3).SetFixAmount(1)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("gondor_generic_nests.barrack_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.GONDOR_SOLDIER, 3).SetRangeAmount(2,3),
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.GONDOR_VETERAN, 2).SetRangeAmount(2,3),
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.GONDOR_MILITIA, 5).SetRangeAmount(2,4)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("gondor_generic_nests.worker_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.GONDOR, NpcRegistry.DALE_PEASANT, 2).SetRangeAmount(1,3)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("gondor_generic_nests.prisoner_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.MORDOR, NpcRegistry.MORDOR_SNAGA, 5).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.DALE_PEASANT, 3).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.LOTHLORIEN, NpcRegistry.DALE_PEASANT, 1).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.BRIGAND, NpcRegistry.DALE_PEASANT, 3).SetFixAmount(1)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("gondor_generic_nests.stable_nest"), 1500, List.of(
                    new StructureSpawnNestPool(EntityType.HORSE, 5).SetFixAmount(1),
                    new StructureSpawnNestPool(EntityType.DONKEY, 2).SetFixAmount(1),
                    new StructureSpawnNestPool(EntityType.PIG, 1).SetFixAmount(1)
            ))
        ));

        EREBOR_GENERIC_NESTS = new StructureManagerData(Identifier.of(MiddleEarth.MOD_ID, "erebor_generic_nests"), List.of(
            new SpawnNestNodeData(MiddleEarth.ofId("erebor_generic_nests.captain_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_LEADER, 1).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_GATEWARDEN, 2).SetFixAmount(1),
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_ELITE, 3).SetFixAmount(1)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("erebor_generic_nests.barrack_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_SOLDIER, 3).SetRangeAmount(2,3),
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_ARCHER, 2).SetRangeAmount(2,3),
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_MILITIA, 5).SetRangeAmount(2,4)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("erebor_generic_nests.worker_nest"), 1500, List.of(
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_MINER, 2).SetRangeAmount(1,3),
                    new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.EREBOR_PEASANT, 3).SetRangeAmount(1,3)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("erebor_generic_nests.prisoner_nest"), 1500, List.of(
                new StructureSpawnNestPool(FactionRegistry.MORDOR, NpcRegistry.MORDOR_SNAGA, 5).SetFixAmount(1),
                new StructureSpawnNestPool(FactionRegistry.LONGBEARDS_EREBOR, NpcRegistry.DALE_PEASANT, 3).SetFixAmount(1),
                new StructureSpawnNestPool(FactionRegistry.LOTHLORIEN, NpcRegistry.DALE_PEASANT, 1).SetFixAmount(1),
                new StructureSpawnNestPool(FactionRegistry.BRIGAND, NpcRegistry.DALE_PEASANT, 3).SetFixAmount(1)
            )),
            new SpawnNestNodeData(MiddleEarth.ofId("erebor_generic_nests.stable_nest"), 1500, List.of(
                    new StructureSpawnNestPool(EntitiesME.BROADHOOF_GOAT, 5).SetFixAmount(1),
                    new StructureSpawnNestPool(EntityType.PIG, 3).SetFixAmount(1),
                    new StructureSpawnNestPool(EntityType.DONKEY, 2).SetFixAmount(1)
            ))
        ));

        DALE_KEEP_NESTS = new StructureManagerData(Identifier.of(MiddleEarth.MOD_ID, "dale_keep_nests"), List.of(
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.captain"), 1500, List.of(
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_VETERAN, 1).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_SERGEANT, 2).SetFixAmount(1)
                )),
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.stable_carers"), 1500, List.of(
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_PEASANT, 2).SetFixAmount(2)
                )),
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.stable"), 1500, List.of(
                        new StructureSpawnNestPool(EntityType.DONKEY, 1).SetFixAmount(1)
                )),
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.small_prisoner_cell"), 1500, List.of(
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.BRIGAND_THIEF, 5).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.BRIGAND_THUG, 2).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.BRIGAND_CHIEFTAIN, 1).SetFixAmount(1)
                )),
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.large_prisoner_cell"), 1500, List.of(
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.BRIGAND_THIEF, 5).SetRangeAmount(1,3),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.BRIGAND_THUG, 2).SetRangeAmount(1,3),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.BRIGAND_CHIEFTAIN, 1).SetFixAmount(1)
                )),
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.soldier"), 1500, List.of(
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_SOLDIER, 4).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_ARCHER, 3).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_MILITIA, 2).SetFixAmount(1)
                )),
                new SpawnNestNodeData(MiddleEarth.ofId("dale_keep_nests.elite"), 1500, List.of(
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_KNIGHT, 4).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_VETERAN, 3).SetFixAmount(1),
                        new StructureSpawnNestPool(FactionRegistry.DALE, NpcRegistry.DALE_SOLDIER, 2).SetFixAmount(1)
                ))
        ));
    }
}
