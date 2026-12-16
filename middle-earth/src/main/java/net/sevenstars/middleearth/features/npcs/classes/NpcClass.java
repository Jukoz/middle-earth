package net.sevenstars.middleearth.features.npcs.classes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryFixedCodec;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.math.intprovider.IntProvider;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcEntityTypes;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;
import net.sevenstars.middleearth.features.npcs.classes.data.RoutineData;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetDataPool;

import java.util.List;
import java.util.Optional;

public record NpcClass(
        RegistryKey<Race> race,
        RegistryKey<Faction> faction,
        RegistryKey<TexturePresetDataPool> texture,
        WeightedPool<Gear> gear,
        List<AttributeRoll> attributes,
        Optional<Mount> mount,
        // Dropped on death
        IntProvider experience,
        RoutineData routine,
        // Keeps night hours: its day is the day track half a day late
        boolean shunsSun
) {
    // Every class but a few walks at a random speed in this range
    public static final List<AttributeRoll> COMMON_ATTRIBUTES = List.of(AttributeRoll.between(EntityAttributes.MOVEMENT_SPEED, 0.25, 0.35));

    // Dropped on death, both ends included
    public static final IntProvider CIVILIAN_XP = UniformIntProvider.create(1, 4);
    public static final IntProvider MILITIA_XP = UniformIntProvider.create(3, 7);
    public static final IntProvider SOLDIER_XP = UniformIntProvider.create(6, 10);
    public static final IntProvider KNIGHT_XP = UniformIntProvider.create(10, 16);
    public static final IntProvider VETERAN_XP = UniformIntProvider.create(13, 20);
    public static final IntProvider LEADER_XP = UniformIntProvider.create(15, 25);

    // Written as a key, read through the registry so an unknown class fails the load
    public static final Codec<RegistryKey<NpcClass>> KEY_CODEC = Codec.of(RegistryKey.createCodec(DynamicRegistriesME.NPC_CLASS),
            RegistryFixedCodec.of(DynamicRegistriesME.NPC_CLASS).map(npcClass -> npcClass.getKey().orElseThrow()));

    public static String nameKey(RegistryKey<NpcClass> key) {
        return key.getValue().toTranslationKey(DynamicRegistriesME.NPC_CLASS.getValue().getPath());
    }

    public static final Codec<NpcClass> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(DynamicRegistriesME.RACE).fieldOf("race").forGetter(npcClass -> npcClass.race()),
            RegistryKey.createCodec(DynamicRegistriesME.FACTION).fieldOf("faction").forGetter(npcClass -> npcClass.faction()),
            RegistryKey.createCodec(DynamicRegistriesME.TEXTURE_PRESETS).fieldOf("texture").forGetter(npcClass -> npcClass.texture()),
            WeightedPool.createNonEmptyCodec(Gear.CODEC).fieldOf("gear").forGetter(npcClass -> npcClass.gear()),
            AttributeRoll.CODEC.listOf().optionalFieldOf("attributes", COMMON_ATTRIBUTES).forGetter(npcClass -> npcClass.attributes()),
            Mount.CODEC.optionalFieldOf("mount").forGetter(npcClass -> npcClass.mount()),
            IntProvider.NON_NEGATIVE_CODEC.fieldOf("experience").forGetter(npcClass -> npcClass.experience()),
            RoutineData.CODEC.fieldOf("routine").forGetter(npcClass -> npcClass.routine()),
            Codec.BOOL.optionalFieldOf("shuns_sun", false).forGetter(npcClass -> npcClass.shunsSun())
    ).apply(instance, (race, faction, texture, gear, attributes, mount, experience, routine, shunsSun) ->
            new NpcClass(race, faction, texture, gear, attributes, mount, experience, routine, shunsSun)));

    public NpcClass {
        attributes = List.copyOf(attributes);
    }

    public EntityType<NpcEntity> entityType() {
        return NpcEntityTypes.of(race);
    }

    public static Builder builder(RegistryKey<Race> race, RegistryKey<TexturePresetDataPool> texture) {
        return new Builder(race, texture);
    }

    // The faction comes from the pool that defines the class
    public static class Builder {
        private final RegistryKey<Race> race;
        private final RegistryKey<TexturePresetDataPool> texture;
        private final WeightedPool.Builder<Gear> gear = WeightedPool.builder();
        private List<AttributeRoll> attributes = COMMON_ATTRIBUTES;
        private Optional<Mount> mount = Optional.empty();
        private IntProvider experience;
        private RoutineData routine;
        private boolean shunsSun;

        private Builder(RegistryKey<Race> race, RegistryKey<TexturePresetDataPool> texture) {
            this.race = race;
            this.texture = texture;
        }

        public Builder gear(Gear.Builder outfit) {
            return gear(outfit, 1);
        }

        public Builder gear(Gear.Builder outfit, int weight) {
            gear.add(outfit.build(), weight);
            return this;
        }

        public Builder attributes(AttributeRoll... attributes) {
            this.attributes = List.of(attributes);
            return this;
        }

        public Builder mount(Mount mount) {
            this.mount = Optional.of(mount);
            return this;
        }

        public Builder experience(IntProvider experience) {
            this.experience = experience;
            return this;
        }

        public Builder routine(RoutineData routine) {
            this.routine = routine;
            return this;
        }

        public Builder shunningSun() {
            this.shunsSun = true;
            return this;
        }

        NpcClass build(RegistryKey<NpcClass> key, RegistryKey<Faction> faction) {
            WeightedPool<Gear> outfits = gear.build();
            if(outfits.isEmpty())
                throw new IllegalStateException("NPC class " + key.getValue() + " has no gear");
            if(experience == null)
                throw new IllegalStateException("NPC class " + key.getValue() + " has no experience");
            if(routine == null)
                throw new IllegalStateException("NPC class " + key.getValue() + " has no routine");
            return new NpcClass(race, faction, texture, outfits, attributes, mount, experience, routine, shunsSun);
        }
    }
}
