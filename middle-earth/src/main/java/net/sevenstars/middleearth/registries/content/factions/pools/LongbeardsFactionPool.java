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

public class LongbeardsFactionPool {
    public final static Faction LONGBEARDS;
    public final static Faction EREBOR;

    static {
        LONGBEARDS = new Faction(FactionRegistry.LONGBEARDS, true, DispositionType.GOOD, FactionType.FACTION, null,
                List.of(FactionRegistry.LONGBEARDS_EREBOR.getValue()),
                null, null, List.of(), List.of(),
                Optional.empty()
        );

        EREBOR = new Faction(FactionRegistry.LONGBEARDS_EREBOR, true, DispositionType.GOOD, FactionType.SUBFACTION, LONGBEARDS.getId(),null,
                new BannerData(DyeColor.WHITE, List.of(
                        new BannerData.BannerPatternWithColor(BannerPatternsME.CLOTH, DyeColor.BLUE),
                        new BannerData.BannerPatternWithColor(BannerPatterns.GRADIENT_UP, DyeColor.GRAY),
                        new BannerData.BannerPatternWithColor(BannerPatternsME.DWARF_CROWN, DyeColor.WHITE)
                )),
                new SpawnDataHandler(List.of(
                        new SpawnData(MiddleEarth.idAggregate(LONGBEARDS.getName(), "erebor", "ravenhill"), new Vector2d(2017, 722)),
                        new SpawnData(MiddleEarth.idAggregate(LONGBEARDS.getName(), "erebor", "iron_hills"), new Vector2d(2355, 725)),
                        new SpawnData(MiddleEarth.idAggregate(LONGBEARDS.getName(), "erebor", "iron_hills_spring"), new Vector2d(2262, 782))
                )), List.of(), List.of(),
                Optional.empty()
        );

    }
}
