package net.sevenstars.middleearth.features.generation.gen.structure;

import net.minecraft.structure.pool.StructurePoolElement;

import java.util.ArrayList;
import java.util.List;

// Rule pieces are counted in the structure's placed pieces
public final class PoolRules {
    private PoolRules() {}

    // Drops rule pieces that are used up, and puts priority ones first
    public static List<StructurePoolElement> apply(List<StructurePoolElement> shuffled, List<?> placed) {
        if(shuffled.stream().noneMatch(element -> element instanceof RulePoolElement))
            return shuffled;
        List<StructurePoolElement> first = new ArrayList<>();
        List<StructurePoolElement> rest = new ArrayList<>();
        for(StructurePoolElement element : shuffled) {
            if(element instanceof RulePoolElement rule) {
                if(rule.isUsedUp(placed))
                    continue;
                // Weight copies of a priority piece would only be tried again
                if(rule.isPriority()) {
                    if(!first.contains(rule))
                        first.add(rule);
                    continue;
                }
            }
            rest.add(element);
        }
        first.addAll(rest);
        return first;
    }
}
