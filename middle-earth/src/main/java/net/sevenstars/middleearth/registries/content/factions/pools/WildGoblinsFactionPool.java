package net.sevenstars.middleearth.registries.content.factions.pools;

import net.minecraft.block.entity.BannerPatterns;
import net.minecraft.util.DyeColor;
import net.sevenstars.middleearth.entity.EntityTypeTagsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.FactionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.BannerData;

import java.util.List;
import java.util.Optional;

public class WildGoblinsFactionPool {
        public final static Faction WILD_GOBLIN;

        static {
            WILD_GOBLIN = new Faction(FactionRegistry.WILD_GOBLINS, false, DispositionType.NEUTRAL, FactionType.FACTION, null,null,
                new BannerData(DyeColor.BLACK, List.of(
                    new BannerData.BannerPatternWithColor(BannerPatterns.GRADIENT_UP, DyeColor.GRAY),
                    new BannerData.BannerPatternWithColor(BannerPatterns.CROSS, DyeColor.RED),
                    new BannerData.BannerPatternWithColor(BannerPatterns.SKULL, DyeColor.WHITE)
                )),
                    null , List.of(), List.of(),
                    Optional.of(EntityTypeTagsME.SHADOW_BEASTS)
            );
        }

}
