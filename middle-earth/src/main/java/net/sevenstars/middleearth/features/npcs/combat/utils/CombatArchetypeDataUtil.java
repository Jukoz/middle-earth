package net.sevenstars.middleearth.features.npcs.combat.utils;

import net.minecraft.nbt.NbtCompound;
import net.sevenstars.middleearth.features.npcs.combat.CombatArchetypeData;
import net.sevenstars.middleearth.features.npcs.combat.MeleeCombatArchetypeData;
import net.sevenstars.middleearth.features.npcs.combat.RangedCombatArchetypeData;
import net.sevenstars.middleearth.features.npcs.combat.data.CombatArchetype;

import java.util.Optional;

public class CombatArchetypeDataUtil {
    public static CombatArchetypeData create(NbtCompound combatArchetypeData) {
        Optional<String> type = combatArchetypeData.getString("type");
        if(type.isEmpty())
            return null;
        CombatArchetype combatArchetype = CombatArchetype.valueOf(type.get());

        NbtCompound data = combatArchetypeData.getCompoundOrEmpty("data");
        return switch (combatArchetype) {
            case MELEE -> new MeleeCombatArchetypeData(data);
            case RANGED -> new RangedCombatArchetypeData(data);
            default -> null;
        };
    }
}
