package net.sevenstars.middleearth.item.items.weapons;

import net.minecraft.item.Item;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.WeaponTypeDataComponent;
import net.sevenstars.middleearth.item.utils.WeaponTypesME;
import net.minecraft.item.ToolMaterial;

public class CustomSpearWeaponItem extends Item {
    private static final float BASE_STRENGTH = 0.75f;
    private static final float CHARGE_STRENGTH = 1.75f;
    private static final int STRENGTH_CHARGE_TIME = 20;

    public float pullProgress = 0;
    public WeaponTypesME type;

    public CustomSpearWeaponItem(ToolMaterial toolMaterial, Item.Settings settings) {
        super(settings.component(DataComponentTypesME.WEAPON_TYPE_DATA, new WeaponTypeDataComponent(WeaponTypesME.SPEAR.name)));
        this.type = WeaponTypesME.SPEAR;
    }

    /*public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack itemStack = user.getStackInHand(hand);
        user.setCurrentHand(hand);
        return TypedActionResult.success(itemStack, world.isClient());
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.SPEAR;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 48000;
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof PlayerEntity)) {
            return;
        }
        PlayerEntity playerEntity = (PlayerEntity)user;
        int i = this.getMaxUseTime(stack, user) - remainingUseTicks;
        if (i < 7) {
            return;
        }
        if(i > STRENGTH_CHARGE_TIME) i = STRENGTH_CHARGE_TIME;
        pullProgress = (float) i / STRENGTH_CHARGE_TIME;

        if (!world.isClient()) {
            float damage = getAttackDamage() * pullProgress;
            if(getAttackDamage() >= 2.0) {
                damage += 10.0f;
            }
            SpearEntity spearEntity = new SpearEntity(world, stack, user, damage);
            spearEntity.setVelocity(playerEntity, playerEntity.getPitch(), playerEntity.getYaw(), 0.0f, BASE_STRENGTH + (CHARGE_STRENGTH * pullProgress), 1.0f);
            world.spawnEntity(spearEntity);
            world.playSoundFromEntity(null, spearEntity, SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 1.0f, 0.7f);

            if (!playerEntity.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }

        playerEntity.incrementStat(Stats.USED.getOrCreateStat(this));
    }*/
}
