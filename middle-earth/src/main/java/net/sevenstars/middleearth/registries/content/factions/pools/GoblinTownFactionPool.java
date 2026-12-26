package net.sevenstars.middleearth.registries.content.factions.pools;

import net.minecraft.util.DyeColor;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntityTypeTagsME;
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

public class GoblinTownFactionPool {
    public final static Faction GOBLIN_TOWN;

    static {
        GOBLIN_TOWN = new Faction(FactionRegistry.GOBLIN_TOWN, true, DispositionType.EVIL, FactionType.FACTION, null,null,
                new BannerData(DyeColor.BLACK, List.of(
                        new BannerData.BannerPatternWithColor(BannerPatternsME.CLOTH, DyeColor.BROWN),
                        new BannerData.BannerPatternWithColor(BannerPatternsME.CLOTH_GRADIENT, DyeColor.GRAY),
                        new BannerData.BannerPatternWithColor(BannerPatternsME.GOBLIN_SKULL, DyeColor.WHITE)
                )),
                new SpawnDataHandler(List.of(
                        new SpawnData(MiddleEarth.idAggregate("goblin_town", "goblin_town"), new Vector2d(1583, 869))
                )), List.of(), List.of(),
                Optional.of(EntityTypeTagsME.SHADOW_BEASTS)
        );

    }
}
