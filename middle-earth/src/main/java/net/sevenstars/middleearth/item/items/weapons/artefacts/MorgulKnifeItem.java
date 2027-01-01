package net.sevenstars.middleearth.item.items.weapons.artefacts;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.sevenstars.middleearth.item.items.weapons.CustomDaggerWeaponItem;
import net.sevenstars.middleearth.item.utils.ArtefactDurability;

public class MorgulKnifeItem extends CustomDaggerWeaponItem {

    public MorgulKnifeItem(ToolMaterial toolMaterial, Item.Settings settings) {
        super(toolMaterial, settings);
    }

    @Override
    public void postDamageEntity(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!ArtefactDurability.isBroken(stack)) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 6000));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 6000));
        }
    }
}
