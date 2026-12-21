package net.sevenstars.middleearth.client.render;

/** Outfit key and entity id on an NPC render state, for the baked sprites. */
public interface NpcOutfitHolder {
    long middleearth$outfit();

    int middleearth$entityId();

    void middleearth$setOutfit(long key, int entityId);
}
