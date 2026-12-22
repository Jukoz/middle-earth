package net.sevenstars.middleearth.features.npcs.classes.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.util.collection.WeightedPool;
import net.minecraft.util.dynamic.Codecs;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.item.utils.TwoHandedItems;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Each slot draws a row from its own weighted pool, in the order the slots were added, then one of the row's stacks.
// The stacks are shared, so copy one before handing it to an npc
// The sidearm is a blade for one that drew a bow or a crossbow, to swap to up close
public record Gear(Map<EquipmentSlot, WeightedPool<List<ItemStack>>> slots, Optional<WeightedPool<List<ItemStack>>> sidearm) {
    // Optional codec: an empty stack is a weighted "nothing"
    private static final Codec<WeightedPool<List<ItemStack>>> POOL_CODEC = WeightedPool.createNonEmptyCodec(Codecs.nonEmptyList(ItemStack.OPTIONAL_CODEC.listOf()));
    public static final Codec<Gear> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(EquipmentSlot.CODEC, POOL_CODEC).fieldOf("slots").forGetter(gear -> gear.slots()),
            POOL_CODEC.optionalFieldOf("sidearm").forGetter(gear -> gear.sidearm())
    ).apply(instance, (slots, sidearm) -> new Gear(slots, sidearm)));

    // No slots
    public static final Gear EMPTY = new Gear(Map.of(), Optional.empty());

    public Gear {
        slots = Collections.unmodifiableMap(new LinkedHashMap<>(slots));
    }

    // A slot the other gear lists replaces this one's, so each slot is equipped once. So does its sidearm
    public Gear replacedBy(Gear other) {
        Map<EquipmentSlot, WeightedPool<List<ItemStack>>> merged = new LinkedHashMap<>(slots);
        merged.putAll(other.slots);
        return new Gear(merged, other.sidearm.or(() -> sidearm));
    }

    // The off hand stays empty next to a two-handed weapon and any bow, and a spear takes a shield there but no second weapon
    public void equip(NpcEntity npc) {
        slots.forEach((slot, pool) -> {
            if(slot != EquipmentSlot.OFFHAND)
                npc.equipStack(slot, pick(pool, npc).copy());
        });
        WeightedPool<List<ItemStack>> offHand = slots.get(EquipmentSlot.OFFHAND);
        if(offHand != null && !npc.holdsRanged() && !TwoHandedItems.isTwoHanded(npc.getMainHandStack())) {
            ItemStack held = pick(offHand, npc);
            if(!npc.getMainHandStack().isIn(ItemTags.SPEARS) || !held.contains(DataComponentTypes.WEAPON))
                npc.equipStack(EquipmentSlot.OFFHAND, held.copy());
        }
        npc.setSidearm(sidearm.filter(pool -> npc.holdsRanged()).map(pool -> pick(pool, npc).copy()).orElse(ItemStack.EMPTY));
    }

    private static ItemStack pick(WeightedPool<List<ItemStack>> pool, NpcEntity npc) {
        return Util.getRandom(pool.get(npc.getRandom()), npc.getRandom());
    }

    public static Builder builder() {
        return new Builder();
    }

    public static GearPool pool() {
        return new GearPool();
    }

    public static class Builder {
        private final Map<EquipmentSlot, WeightedPool<List<ItemStack>>> slots = new LinkedHashMap<>();
        private Optional<WeightedPool<List<ItemStack>>> sidearm = Optional.empty();

        private Builder() {
        }

        public Builder add(EquipmentSlot slot, ItemConvertible item, GearLook... looks) {
            return add(slot, pool().add(item, looks));
        }

        public Builder none(EquipmentSlot slot) {
            return add(slot, pool().none());
        }

        public Builder add(EquipmentSlot slot, GearPool pool) {
            if(slots.put(slot, pool.build(slot)) != null)
                throw new IllegalStateException("Gear slot " + slot.asString() + " is set twice");
            return this;
        }

        public Builder sidearm(ItemConvertible item) {
            return sidearm(pool().add(item));
        }

        public Builder sidearm(GearPool pool) {
            sidearm = Optional.of(pool.build(EquipmentSlot.MAINHAND));
            return this;
        }

        public Gear build() {
            return new Gear(slots, sidearm);
        }
    }
}
