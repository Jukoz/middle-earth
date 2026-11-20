package net.sevenstars.middleearth.item.items.rings;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.function.ConditionalLootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.List;

/**
 * Loot function {@code middle-earth:inscription_word}: writes one word on a scroll, picked by
 * {@link RingLore#pickWord} from where the loot is generated (the chest's biome and structure).
 */
public class InscriptionWordLootFunction extends ConditionalLootFunction {
    public static final MapCodec<InscriptionWordLootFunction> CODEC = RecordCodecBuilder.mapCodec(
            instance -> addConditionsField(instance).apply(instance, InscriptionWordLootFunction::new));
    public static final LootFunctionType<InscriptionWordLootFunction> TYPE = Registry.register(Registries.LOOT_FUNCTION_TYPE,
            MiddleEarth.id("inscription_word"), new LootFunctionType<>(CODEC));

    private InscriptionWordLootFunction(List<LootCondition> conditions) {
        super(conditions);
    }

    /** Loads the class so the type is registered before loot tables are read. */
    public static void register() {
    }

    @Override
    public LootFunctionType<InscriptionWordLootFunction> getType() {
        return TYPE;
    }

    @Override
    protected ItemStack process(ItemStack stack, LootContext context) {
        Vec3d origin = context.get(LootContextParameters.ORIGIN);
        BlockPos pos = origin == null ? null : BlockPos.ofFloored(origin);
        RingLore.pickWord(context.getRandom(), context.getWorld().getRegistryManager(), context.getWorld(), pos, null)
                .ifPresentOrElse(scroll -> stack.set(DataComponentTypesME.INSCRIPTION_SCROLL, scroll), () -> stack.setCount(0));
        return stack;
    }
}
