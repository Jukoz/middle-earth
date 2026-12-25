package net.sevenstars.middleearth.item.items.armor;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.BackAttachmentDataComponent;
import net.sevenstars.middleearth.item.utils.armor.ExtendedArmorMaterial;
import net.sevenstars.middleearth.world.biomes.BiomeFoliageME;
import org.jetbrains.annotations.Nullable;

public class MantleOfYavannaItem extends BackAttachmentItem {
    private static final float COLOR_LERP = 0.06f;

    public MantleOfYavannaItem(Settings settings, ExtendedArmorMaterial material) {
        super(settings.armor(material.material(), EquipmentType.CHESTPLATE).maxCount(1), material);
    }

    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, world, entity, slot);
        DyedColorComponent dyedColorComponent = stack.get(DataComponentTypes.DYED_COLOR);
        if(dyedColorComponent == null) return;

        int targetColor = 4624722;
        int currentColor = dyedColorComponent.rgb();
        RegistryEntry<Biome> biomeEntry = world.getBiome(entity.getBlockPos());

        if(biomeEntry.getKey().isPresent()) {
            targetColor = BiomeFoliageME.getColor(biomeEntry.value());
        }

        if(currentColor != targetColor) {
            currentColor = fadeColor(currentColor, targetColor);
            stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(currentColor));
        }
    }

    public static ItemStack applyBackAttachmentColor(ItemStack stack, ServerWorld world, Entity entity, BackAttachmentDataComponent backAttachmentDataComponent) {
        int currentColor = backAttachmentDataComponent.backAttachmentColor();
        RegistryEntry<Biome> biomeEntry = world.getBiome(entity.getBlockPos());

        if(biomeEntry.getKey().isPresent()) {
            int targetColor = BiomeFoliageME.getColor(biomeEntry.value());

            if(currentColor != targetColor) {
                currentColor = fadeColor(currentColor, targetColor);

                stack.set(DataComponentTypesME.BACK_ATTACHMENT_DATA, backAttachmentDataComponent.withColor(currentColor));
            }
        }
        return stack;
    }

    private static int fadeColor(int currentColor, int targetColor) {
        int from = ColorHelper.fullAlpha(currentColor);
        int to = ColorHelper.fullAlpha(targetColor);
        int faded = ColorHelper.lerp(COLOR_LERP, from, to);
        // The lerp rounds down, so a small rest would never be reached
        return faded == from ? to : faded;
    }
}
