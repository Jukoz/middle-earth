package net.sevenstars.middleearth.resources.datas.attributes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.floatprovider.ConstantFloatProvider;
import net.minecraft.util.math.floatprovider.FloatProvider;
import net.minecraft.util.math.floatprovider.UniformFloatProvider;

import java.util.ArrayList;
import java.util.List;

public record AttributeRoll(RegistryEntry<EntityAttribute> attribute, FloatProvider base, List<EntityAttributeModifier> modifiers) {
    public static final Codec<AttributeRoll> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EntityAttribute.CODEC.fieldOf("attribute").forGetter(roll -> roll.attribute()),
            FloatProvider.VALUE_CODEC.fieldOf("base").forGetter(roll -> roll.base()),
            EntityAttributeModifier.CODEC.listOf().optionalFieldOf("modifiers", List.of()).forGetter(roll -> roll.modifiers())
    ).apply(instance, (attribute, base, modifiers) -> new AttributeRoll(attribute, base, modifiers)));

    public static final PacketCodec<RegistryByteBuf, List<AttributeRoll>> LIST_PACKET_CODEC = PacketCodecs.registryCodec(CODEC.listOf());

    public AttributeRoll {
        modifiers = List.copyOf(modifiers);
    }

    public static AttributeRoll of(RegistryEntry<EntityAttribute> attribute, double value) {
        return new AttributeRoll(attribute, ConstantFloatProvider.create((float) value), List.of());
    }

    public static AttributeRoll between(RegistryEntry<EntityAttribute> attribute, double min, double max) {
        return new AttributeRoll(attribute, UniformFloatProvider.create((float) min, (float) max), List.of());
    }

    public AttributeRoll modifier(Identifier id, double value, EntityAttributeModifier.Operation operation) {
        List<EntityAttributeModifier> all = new ArrayList<>(modifiers);
        all.add(new EntityAttributeModifier(id, value, operation));
        return new AttributeRoll(attribute, base, all);
    }

    public Identifier id() {
        return attribute.getKey().orElseThrow().getValue();
    }

    // The rolls apply in order: a later base wins and a modifier replaces one with the same id.
    // Other modifiers stay, players have those of their gear and effects
    public static void apply(List<AttributeRoll> rolls, LivingEntity entity) {
        for(AttributeRoll roll : rolls) {
            EntityAttributeInstance instance = entity.getAttributeInstance(roll.attribute());
            if(instance == null)
                continue;
            instance.setBaseValue(roll.base().get(entity.getRandom()));
            for(EntityAttributeModifier modifier : roll.modifiers()) {
                instance.overwritePersistentModifier(modifier);
            }
        }
    }

    // Every modifier on the rolled attributes, whoever put it there
    public static void clearModifiers(List<AttributeRoll> rolls, LivingEntity entity) {
        for(AttributeRoll roll : rolls) {
            EntityAttributeInstance instance = entity.getAttributeInstance(roll.attribute());
            if(instance != null)
                instance.clearModifiers();
        }
    }

    public static void removeModifiers(List<AttributeRoll> rolls, LivingEntity entity) {
        for(AttributeRoll roll : rolls) {
            EntityAttributeInstance instance = entity.getAttributeInstance(roll.attribute());
            if(instance == null)
                continue;
            for(EntityAttributeModifier modifier : roll.modifiers()) {
                instance.removeModifier(modifier.id());
            }
        }
    }

    public static void resetBaseValues(LivingEntity entity) {
        for(RegistryEntry<EntityAttribute> attribute : Registries.ATTRIBUTE.getIndexedEntries()) {
            entity.getAttributes().resetToBaseValue(attribute);
        }
    }

    // A living entity's type is always a living type
    @SuppressWarnings("unchecked")
    public static double defaultBase(RegistryEntry<EntityAttribute> attribute, LivingEntity entity) {
        return DefaultAttributeRegistry.get((EntityType<? extends LivingEntity>) entity.getType()).getBaseValue(attribute);
    }

    // Fixed values, nothing left to roll
    public static List<AttributeRoll> snapshot(LivingEntity entity) {
        List<AttributeRoll> rolls = new ArrayList<>();
        for(RegistryEntry<EntityAttribute> attribute : Registries.ATTRIBUTE.getIndexedEntries()) {
            EntityAttributeInstance instance = entity.getAttributeInstance(attribute);
            if(instance != null)
                rolls.add(new AttributeRoll(attribute, ConstantFloatProvider.create((float) instance.getBaseValue()), new ArrayList<>(instance.getModifiers())));
        }
        return rolls;
    }
}
