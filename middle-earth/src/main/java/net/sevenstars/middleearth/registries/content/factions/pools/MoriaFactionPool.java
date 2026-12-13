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

public class MoriaFactionPool {
    public final static Faction MORIA;

    static {
        MORIA = new Faction(FactionRegistry.MORIA, true, DispositionType.EVIL, FactionType.FACTION, null,null,
                new BannerData(DyeColor.BLACK, List.of(
                        new BannerData.BannerPatternWithColor(BannerPatternsME.CLOTH, DyeColor.BLACK),
                        new BannerData.BannerPatternWithColor(BannerPatternsME.SCREECHING_SKULL, DyeColor.RED)
                )),
                new SpawnDataHandler(List.of(
                        new SpawnData(MiddleEarth.idAggregate("moria",  "east_gate"), new Vector2d(1522, 1143)),
                        new SpawnData(MiddleEarth.idAggregate("moria",  "west_gate"), new Vector2d(1465, 1143)),
                        new SpawnData(MiddleEarth.idAggregate("moria",  "goblin_camp"), new Vector2d(1546, 1115))
                )), List.of(), List.of(),
                Optional.of(EntityTypeTagsME.SHADOW_BEASTS)
        );

    }
}
