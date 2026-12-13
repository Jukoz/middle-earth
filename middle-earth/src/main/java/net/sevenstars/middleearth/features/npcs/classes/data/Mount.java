package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Mount(EntityType<?> type, Optional<ItemStack> armor, List<Passenger> passengers) {
    public static final Codec<Mount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Registries.ENTITY_TYPE.getCodec().fieldOf("type").forGetter(mount -> mount.type()),
            ItemStack.CODEC.optionalFieldOf("armor").forGetter(mount -> mount.armor()),
            Passenger.CODEC.listOf().optionalFieldOf("passengers", List.of()).forGetter(mount -> mount.passengers())
    ).apply(instance, (type, armor, passengers) -> new Mount(type, armor, passengers)));

    public Mount {
        passengers = List.copyOf(passengers);
    }

    public static Mount of(EntityType<?> type) {
        return new Mount(type, Optional.empty(), List.of());
    }

    public Mount armor(Item armor) {
        return new Mount(type, Optional.of(new ItemStack(armor)), passengers);
    }

    public Mount passenger(RegistryKey<NpcClass> npcClass, float chance) {
        List<Passenger> all = new ArrayList<>(passengers);
        all.add(new Passenger(npcClass, chance));
        return new Mount(type, armor, all);
    }

    // Rides along with the chance, otherwise the seat stays empty
    public record Passenger(RegistryKey<NpcClass> npcClass, float chance) {
        public static final Codec<Passenger> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryKey.createCodec(DynamicRegistriesME.NPC_CLASS).fieldOf("npc_class").forGetter(passenger -> passenger.npcClass()),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(passenger -> passenger.chance())
        ).apply(instance, (npcClass, chance) -> new Passenger(npcClass, chance)));

        // A null key means the class is declared further down, or in a pool that has not loaded yet
        public Passenger {
            Objects.requireNonNull(npcClass, "mount passenger class is not defined yet");
        }
    }
}
