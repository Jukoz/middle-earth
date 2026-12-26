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
        Codec.STRING.fieldOf("faction").forGetter(InitialDiplomacy::getFactionIdentifierForNbt),
        Codec.STRING.fieldOf("affinity").forGetter(InitialDiplomacy::getAffinityForNbt)
    ).apply(instance, InitialDiplomacy::new));

    Identifier factionId;
    AffinityLevel affinity;

    public InitialDiplomacy(String factionId, String affinity) {
        this.factionId = MiddleEarth.ofId(factionId);
        this.affinity = AffinityLevel.valueOf(affinity);
    }

    public InitialDiplomacy(RegistryKey<Faction> factionRegistryKey, AffinityLevel affinity) {
        this.factionId = factionRegistryKey.getValue();
        this.affinity = affinity;
    }

    public String getFactionIdentifierForNbt() {
        return factionId.toString();
    }

    private String getAffinityForNbt() {
        return this.affinity.toString();
    }

    public boolean isAbout(Identifier faction) {
        return faction.equals(factionId);
    }

    public AffinityLevel getAffinity() {
        return affinity;
    }
}
