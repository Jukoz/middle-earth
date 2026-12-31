package net.sevenstars.middleearth.resources.datas.factions.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;
import net.sevenstars.middleearth.resources.datas.factions.Faction;

public class InitialDiplomacy {

    public static final Codec<InitialDiplomacy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.xmap(MiddleEarth::ofId, Identifier::toString).fieldOf("faction").forGetter(diplomacy -> diplomacy.factionId),
        AffinityLevel.CODEC.fieldOf("affinity").forGetter(diplomacy -> diplomacy.affinity)
    ).apply(instance, InitialDiplomacy::new));

    Identifier factionId;
    AffinityLevel affinity;

    public InitialDiplomacy(Identifier factionId, AffinityLevel affinity) {
        this.factionId = factionId;
        this.affinity = affinity;
    }

    public InitialDiplomacy(RegistryKey<Faction> factionRegistryKey, AffinityLevel affinity) {
        this(factionRegistryKey.getValue(), affinity);
    }

    public boolean isHostileToward(Identifier faction) {
        if(faction.equals(factionId)){
            return affinity == AffinityLevel.HOSTILE;
        }
        return false;
    }
}
