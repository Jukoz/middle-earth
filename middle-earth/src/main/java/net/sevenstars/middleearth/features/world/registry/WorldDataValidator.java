package net.sevenstars.middleearth.features.world.registry;

import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.features.world.economy.FactionTrade;
import net.sevenstars.middleearth.features.world.economy.ItemValueList;
import net.sevenstars.middleearth.features.world.economy.ItemValues;
import net.sevenstars.middleearth.features.world.names.NameFilterList;
import net.sevenstars.middleearth.features.world.settlement.SettlementRules;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Checks the World Update data's cross-references at server start and logs every problem with its file. */
public final class WorldDataValidator {
    private static List<String> lastErrors = List.of();

    private WorldDataValidator() {}

    public static List<String> lastErrors() {
        return lastErrors;
    }

    public static List<String> validateAndLog(DynamicRegistryManager registries) {
        List<String> errors = validate(registries);
        lastErrors = errors;
        if (errors.isEmpty()) {
            MiddleEarth.LOGGER.logDebugMsg("World Update data checked: no problems");
        } else {
            MiddleEarth.LOGGER.logError("World Update data has " + errors.size() + " problem(s):");
            errors.forEach(e -> MiddleEarth.LOGGER.logError("  " + e));
        }
        return errors;
    }

    public static List<String> validate(DynamicRegistryManager registries) {
        List<String> errors = new ArrayList<>();
        Registry<?> factions = registries.getOrThrow(DynamicRegistriesME.FACTION);
        Registry<?> npcTypes = registries.getOrThrow(DynamicRegistriesME.NPC_CLASS);
        Registry<Region> regions = registries.getOrThrow(WorldRegistries.REGION);
        for (var entry : registries.getOrThrow(WorldRegistries.JOB_OUTPUT).getEntrySet()) {
            String file = file(WorldRegistries.JOB_OUTPUT, entry.getKey());
            entry.getValue().items().keySet().stream().filter(item -> !Registries.ITEM.containsId(item))
                    .forEach(item -> errors.add(file + ": unknown item " + item));
            if (entry.getValue().value() < 0)
                errors.add(file + ": value can't be negative");
        }
        for (var entry : registries.getOrThrow(WorldRegistries.SETTLEMENT_RULES).getEntrySet()) {
            String file = file(WorldRegistries.SETTLEMENT_RULES, entry.getKey());
            SettlementRules rules = entry.getValue();
            if (rules.strength().expected().size() != SettlementType.STAGES)
                errors.add(file + ": strength.expected needs " + SettlementType.STAGES + " numbers");
            if (rules.upkeep().overhead().size() != SettlementType.STAGES)
                errors.add(file + ": upkeep.overhead needs " + SettlementType.STAGES + " numbers");
            if (rules.prosperity().bands().size() != 4)
                errors.add(file + ": prosperity.bands needs 4 edges");
            if (rules.strength().titleShares().size() != 4)
                errors.add(file + ": strength.title_shares needs 4 shares");
            SettlementRules.Pricing p = rules.pricing();
            if (p.glut() > 1 || p.scarce() < 1 || p.cheap() <= 0 || p.dear() <= 0)
                errors.add(file + ": pricing needs glut at most 1, scarce at least 1 and positive cheap and dear");
            if (p.sellShare() <= 0 || p.sellShare() >= 1)
                errors.add(file + ": pricing.sell_share must be between 0 and 1, or buying and selling in one place could profit");
        }
        for (var entry : registries.getOrThrow(WorldRegistries.ITEM_VALUE).getEntrySet()) {
            String file = file(WorldRegistries.ITEM_VALUE, entry.getKey());
            ItemValueList list = entry.getValue();
            list.values().forEach((selector, value) -> {
                String problem = ItemValues.checkSelector(selector);
                if (problem != null)
                    errors.add(file + ": " + problem);
                if (value <= 0)
                    errors.add(file + ": " + selector + " needs a value above 0");
            });
            for (String selector : list.unsellable()) {
                String problem = ItemValues.checkSelector(selector);
                if (problem != null)
                    errors.add(file + ": unsellable " + problem);
            }
        }
        for (var entry : registries.getOrThrow(WorldRegistries.FACTION_TRADE).getEntrySet()) {
            String file = file(WorldRegistries.FACTION_TRADE, entry.getKey());
            FactionTrade trade = entry.getValue();
            checkRef(errors, file, "faction", trade.faction(), factions);
            for (String selector : trade.cheap()) {
                String problem = ItemValues.checkSelector(selector);
                if (problem != null)
                    errors.add(file + ": cheap " + problem);
            }
            for (String selector : trade.dear()) {
                String problem = ItemValues.checkSelector(selector);
                if (problem != null)
                    errors.add(file + ": dear " + problem);
            }
        }
        for (var entry : registries.getOrThrow(WorldRegistries.NAME_FILTER).getEntrySet())
            for (NameFilterList.Blocked blocked : entry.getValue().blocked())
                try {
                    Pattern.compile(blocked.pattern());
                } catch (PatternSyntaxException e) {
                    errors.add(file(WorldRegistries.NAME_FILTER, entry.getKey()) + ": pattern " + blocked.pattern() + " is not a valid regex");
                }

        List<Map.Entry<Identifier, Region.Area>> allAreas = new ArrayList<>();
        for (var entry : regions.getEntrySet()) {
            String file = file(WorldRegistries.REGION, entry.getKey());
            Region region = entry.getValue();
            if (region.kind() == Region.Kind.WILD && region.faction().isPresent())
                errors.add(file + ": a wild region can't have a faction");
            if (region.kind() != Region.Kind.WILD && region.faction().isEmpty())
                errors.add(file + ": a " + region.kind().asString() + " region needs a faction");
            region.faction().ifPresent(f -> checkRef(errors, file, "faction", f, factions));
            if (region.areas().isEmpty())
                errors.add(file + ": has no areas");
            for (Region.Area area : region.areas()) {
                if (area.minX() > area.maxX() || area.minZ() > area.maxZ())
                    errors.add(file + ": area " + area + " has a min above its max");
                for (var other : allAreas)
                    if (!other.getKey().equals(entry.getKey().getValue()) && other.getValue().overlaps(area))
                        errors.add(file + ": overlaps region " + other.getKey());
                allAreas.add(Map.entry(entry.getKey().getValue(), area));
            }
        }

        Registry<RegionNeighbours> neighbours = registries.getOrThrow(WorldRegistries.NEIGHBOURS);
        for (var entry : neighbours.getEntrySet()) {
            String file = file(WorldRegistries.NEIGHBOURS, entry.getKey());
            Identifier self = entry.getKey().getValue();
            checkRef(errors, file, "region", self, regions);
            for (Identifier border : entry.getValue().borders()) {
                if (border.equals(self)) {
                    errors.add(file + ": lists itself as a neighbour");
                    continue;
                }
                checkRef(errors, file, "region", border, regions);
                RegionNeighbours back = neighbours.get(border);
                if (back != null && !back.borders().contains(self))
                    errors.add(file + ": borders " + border + ", but " + border + " doesn't list it back");
                else if (back == null && regions.containsId(border))
                    errors.add(file + ": borders " + border + ", which has no neighbour entry to list it back");
            }
        }

        Registry<?> structures = registries.getOrThrow(RegistryKeys.STRUCTURE);
        Map<Identifier, Identifier> structureOwners = new HashMap<>();
        for (var entry : registries.getOrThrow(WorldRegistries.SETTLEMENT_TYPE).getEntrySet()) {
            String file = file(WorldRegistries.SETTLEMENT_TYPE, entry.getKey());
            SettlementType type = entry.getValue();
            checkRef(errors, file, "faction", type.faction(), factions);
            if (type.structures().isEmpty())
                errors.add(file + ": has no structures");
            for (Identifier structure : type.structures()) {
                checkRef(errors, file, "structure", structure, structures);
                Identifier other = structureOwners.put(structure, entry.getKey().getValue());
                if (other != null)
                    errors.add(file + ": structure " + structure + " is already used by settlement type " + other);
            }
            if (type.kind() == SettlementType.Kind.SETTLEMENT && type.stages().size() != SettlementType.STAGES)
                errors.add(file + ": a settlement type needs " + SettlementType.STAGES + " stage names, has " + type.stages().size());
            if (type.kind() == SettlementType.Kind.SETTLEMENT && type.names().isEmpty())
                errors.add(file + ": a settlement type needs names");
            if (type.nameParts().starts().isEmpty() != type.nameParts().ends().isEmpty())
                errors.add(file + ": name_parts needs both starts and ends");
        }

        for (var entry : registries.getOrThrow(WorldRegistries.QUEST).getEntrySet()) {
            String file = file(WorldRegistries.QUEST, entry.getKey());
            WorldData.Quest quest = entry.getValue();
            if (quest.steps().isEmpty())
                errors.add(file + ": has no steps");
            quest.giver().ifPresent(g -> checkRef(errors, file, "NPC type", g, npcTypes));
            for (int i = 0; i < quest.steps().size(); i++) {
                Optional<Identifier> npc = quest.steps().get(i).npcType();
                int step = i + 1;
                npc.ifPresent(n -> checkRef(errors, file + " step " + step, "NPC type", n, npcTypes));
            }
        }

        for (var entry : registries.getOrThrow(WorldRegistries.DIALOGUE).getEntrySet()) {
            String file = file(WorldRegistries.DIALOGUE, entry.getKey());
            for (Identifier npc : entry.getValue().npcTypes())
                checkRef(errors, file, "NPC type", npc, npcTypes);
        }

        for (var entry : registries.getOrThrow(WorldRegistries.ENCOUNTER).getEntrySet()) {
            String file = file(WorldRegistries.ENCOUNTER, entry.getKey());
            WorldData.Encounter encounter = entry.getValue();
            checkRef(errors, file, "faction", encounter.faction(), factions);
            if (encounter.waves().isEmpty())
                errors.add(file + ": has no waves");
            for (var wave : encounter.waves())
                for (var group : wave) {
                    checkRef(errors, file, "NPC type", group.npcType(), npcTypes);
                    if (group.count() < 1)
                        errors.add(file + ": " + group.npcType() + " has a count below 1");
                }
        }
        return errors;
    }

    private static void checkRef(List<String> errors, String file, String what, Identifier id, Registry<?> registry) {
        if (!registry.containsId(id))
            errors.add(file + ": unknown " + what + " " + id);
    }

    private static String file(RegistryKey<? extends Registry<?>> registry, RegistryKey<?> entry) {
        Identifier id = entry.getValue();
        return "data/" + id.getNamespace() + "/" + registry.getValue().getNamespace() + "/"
                + registry.getValue().getPath() + "/" + id.getPath() + ".json";
    }
}
