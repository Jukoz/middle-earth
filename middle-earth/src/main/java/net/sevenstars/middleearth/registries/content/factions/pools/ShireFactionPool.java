package net.sevenstars.middleearth.registries.content.factions.pools;

import net.minecraft.block.entity.BannerPatterns;
import net.minecraft.util.DyeColor;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.utils.BannerPatternsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.common.FactionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.BannerData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;
import org.joml.Vector2d;

import java.util.List;
import java.util.Optional;

public class ShireFactionPool {
    public final static Faction SHIRE;

    static {
        SHIRE = new Faction(FactionRegistry.SHIRE, true, DispositionType.GOOD, FactionType.FACTION, null,null,
                new BannerData(DyeColor.WHITE, List.of(
                        new BannerData.BannerPatternWithColor(BannerPatternsME.CLOTH, DyeColor.LIME),
                        new BannerData.BannerPatternWithColor(BannerPatterns.GRADIENT, DyeColor.LIME),
                        new BannerData.BannerPatternWithColor(BannerPatterns.CIRCLE, DyeColor.YELLOW),
                        new BannerData.BannerPatternWithColor(BannerPatternsME.PIPE, DyeColor.BROWN)
                )),
                new SpawnDataHandler(List.of(
                        new SpawnData(MiddleEarth.idAggregate(FactionRegistry.SHIRE.getValue().getPath(), "hobbiton"), new Vector2d(933, 900)),
                        new SpawnData(MiddleEarth.idAggregate(FactionRegistry.SHIRE.getValue().getPath(), "willowbottom"), new Vector2d(981, 970))
                )), List.of(), List.of(),
                Optional.empty()
        );
    }

}
