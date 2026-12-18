package net.sevenstars.middleearth.resources.persistent_datas;

import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.minecraft.util.Identifier;

public class AffiliationData {
    public DispositionType dispositionType;
    public Identifier faction;
    public Identifier spawnId;

    public AffiliationData(String disposition, Identifier factionId, Identifier spawnId) {
        this.dispositionType = DispositionType.valueOf(disposition);
        this.faction = factionId;
        this.spawnId = spawnId;
    }


    public DispositionType getDisposition(){
        return dispositionType;
    }

    @Override
    public String toString() {
        return "Disposition=" + getDisposition().toString() + ";\nPlayerFactionPayload=" + faction + ";\nSpawn=" + spawnId + ";";
    }
}
