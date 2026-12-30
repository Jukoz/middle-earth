package net.sevenstars.middleearth.resources.datas.factions.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.factions.Faction;

public record InitialDiplomacy(RegistryKey<Faction> faction, AffinityLevel affinity) {
    public static final Codec<InitialDiplomacy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.FACTION).fieldOf("faction").forGetter(InitialDiplomacy::faction),
            Codec.STRING.xmap(AffinityLevel::valueOf, AffinityLevel::name).fieldOf("affinity").forGetter(InitialDiplomacy::affinity)
    ).apply(instance, InitialDiplomacy::new));
}
