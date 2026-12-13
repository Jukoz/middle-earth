package net.sevenstars.middleearth.features.npcs;

import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryFixedCodec;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

public class NpcComponents {
    public static final ComponentType<RegistryEntry<NpcClass>> NPC_CLASS = DataComponentTypesME.register("npc_class", builder -> {
        return builder.codec(RegistryFixedCodec.of(DynamicRegistriesME.NPC_CLASS)).packetCodec(PacketCodecs.registryEntry(DynamicRegistriesME.NPC_CLASS));
    });
}
