package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.entity.beasts.AbstractBeastEntity;
import net.sevenstars.middleearth.entity.beasts.warg.WargEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import org.jetbrains.annotations.Nullable;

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

    public void spawn(ServerWorld world, NpcEntity rider) {
        if(!(type.create(world, null, rider.getBlockPos(), SpawnReason.JOCKEY, true, false) instanceof MobEntity mount))
            return;
        mount.equipStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        mount.setEquipmentDropChance(EquipmentSlot.SADDLE, 0f);
        armor.ifPresent(stack -> {
            mount.equipStack(EquipmentSlot.BODY, stack.copy());
            mount.setEquipmentDropChance(EquipmentSlot.BODY, 0f);
        });
        if(mount instanceof AbstractBeastEntity beast)
            beast.tameBeast(rider);
        else if(mount instanceof AbstractHorseEntity horse) {
            horse.setTame(true);
            horse.setOwner(rider);
        }
        rider.startRiding(mount, true, true);
        world.spawnEntity(mount);

        Registry<NpcClass> classes = world.getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_CLASS);
        for(Passenger passenger : passengers) {
            if(world.random.nextFloat() >= passenger.chance())
                continue;
            RegistryEntry<NpcClass> npcClass = classes.getOrThrow(passenger.npcClass());
            // A passenger is as wild as its rider and of its party
            NpcEntity.spawnWild(world, npcClass, mount.getBlockPos(), rider).startRiding(mount, true, true);
        }
    }

    // Undoes what spawn gave the mount, once its rider is dead or lets it go. The enemy is the rider's
    public static void release(MobEntity mount, @Nullable LivingEntity enemy) {
        for(EquipmentSlot slot : List.of(EquipmentSlot.SADDLE, EquipmentSlot.BODY)) {
            // What a player put on it is a sure drop
            if(mount.getEquipmentDropChances().dropsExactly(slot) && mount.getEntityWorld() instanceof ServerWorld world)
                mount.dropStack(world, mount.getEquippedStack(slot));
            mount.equipStack(slot, ItemStack.EMPTY);
        }
        if(mount instanceof AbstractHorseEntity horse) {
            horse.setTame(false);
            horse.setOwner(null);
        }
        // A warg goes on at its rider's enemy
        if(mount instanceof WargEntity warg)
            warg.setTarget(enemy);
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
