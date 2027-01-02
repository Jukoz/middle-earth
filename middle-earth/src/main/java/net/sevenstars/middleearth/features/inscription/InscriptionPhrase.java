package net.sevenstars.middleearth.features.inscription;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryCodecs;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.util.dynamic.Codecs;

import java.util.List;

// One step per enchantment level, starting at 1
// A key, so a data pack can remove the enchantment without breaking the world
public record InscriptionPhrase(RegistryKey<Enchantment> enchantment, List<InscriptionWord> words, List<Step> steps) {
    public static final int MAX_WORDS = 3;

    public static final Codec<InscriptionPhrase> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(RegistryKeys.ENCHANTMENT).fieldOf("enchantment").forGetter(InscriptionPhrase::enchantment),
            InscriptionWord.CODEC.listOf(1, MAX_WORDS).fieldOf("words").forGetter(InscriptionPhrase::words),
            Codecs.nonEmptyList(Step.CODEC.listOf()).fieldOf("steps").forGetter(InscriptionPhrase::steps)
    ).apply(instance, InscriptionPhrase::new));

    public record Step(RegistryEntryList<Item> chisel, int levelCost) {
        public static final Codec<Step> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryCodecs.entryList(RegistryKeys.ITEM).fieldOf("chisel").forGetter(Step::chisel),
                Codecs.NON_NEGATIVE_INT.fieldOf("level_cost").forGetter(Step::levelCost)
        ).apply(instance, Step::new));
    }
}
