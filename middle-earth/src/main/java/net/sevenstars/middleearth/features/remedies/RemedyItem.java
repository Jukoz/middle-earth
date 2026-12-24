package net.sevenstars.middleearth.features.remedies;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A poultice or the salve, bound on by holding use for a moment (a sprint tears it loose). It heals at once, clears
 * each of its herbs' conditions and leaves Mending Wounds behind; poultices and the salve share one cooldown. A herb
 * counts once however much of it went in, so mixing herbs is what makes a strong remedy.
 */
public class RemedyItem extends Item {
    static final int COOLDOWN = 200;
    private static final int BIND_TICKS = 30;
    private static final int MENDING_TICKS = 1200;
    private final boolean salve;

    public RemedyItem(Settings settings, boolean salve) {
        super(settings);
        this.salve = salve;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user.getHealth() >= user.getMaxHealth() && !hasCondition(user, user.getStackInHand(hand))) return ActionResult.PASS;
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return BIND_TICKS;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BRUSH;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (user.isSprinting()) user.stopUsingItem();
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!(world instanceof ServerWorld)) return stack;
        float heal = salve ? 8 : 4;
        int mending = salve ? 1 : 0;
        for (RemedyHerbs.Role role : roles(stack)) {
            role.clears().forEach(user::removeStatusEffect);
            heal += role.heal();
            mending += role.mending();
        }
        user.heal(heal);
        user.addStatusEffect(new StatusEffectInstance(Remedies.MENDING_WOUNDS, MENDING_TICKS, Math.min(mending, 2)));
        world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), SoundCategory.PLAYERS, 0.8F, 1.2F);
        // the shared cooldown comes from the USE_COOLDOWN component once this returns
        if (!(user instanceof PlayerEntity player && player.isInCreativeMode())) stack.decrement(1);
        return stack;
    }

    private static boolean hasCondition(LivingEntity user, ItemStack stack) {
        for (RemedyHerbs.Role role : roles(stack)) {
            for (RegistryEntry<StatusEffect> effect : role.clears()) if (user.hasStatusEffect(effect)) return true;
        }
        return false;
    }

    // fresh and dried forms of one herb share a role, so a set keeps each herb to one count
    private static Set<RemedyHerbs.Role> roles(ItemStack stack) {
        Set<RemedyHerbs.Role> roles = new LinkedHashSet<>();
        for (Identifier id : herbs(stack)) {
            RemedyHerbs.Role role = RemedyHerbs.of(Registries.ITEM.get(id));
            if (role != null) roles.add(role);
        }
        return roles;
    }

    static List<Identifier> herbs(ItemStack stack) {
        return stack.getOrDefault(Remedies.HERBS, List.of());
    }

    /** One line per herb, then what the herbs together do. */
    static void describe(ItemStack stack, Consumer<Text> tooltip) {
        Set<Text> clears = new LinkedHashSet<>();
        boolean heals = false, mends = false;
        Set<Item> listed = new java.util.HashSet<>();
        for (Identifier id : herbs(stack)) {
            Item item = Registries.ITEM.get(id);
            if (item == Items.AIR || !listed.add(item)) continue;
            tooltip.accept(Text.literal(" ").append(item.getName()).formatted(Formatting.DARK_GREEN));
            RemedyHerbs.Role role = RemedyHerbs.of(item);
            if (role == null) continue;
            role.clears().forEach(e -> clears.add(e.value().getName()));
            heals |= role.heal() > 0;
            mends |= role.mending() > 0;
        }
        String key = "tooltip." + MiddleEarth.MOD_ID + ".remedy.";
        if (heals) tooltip.accept(Text.translatable(key + "heals").formatted(Formatting.GRAY));
        if (mends) tooltip.accept(Text.translatable(key + "mends").formatted(Formatting.GRAY));
        for (Text effect : clears) tooltip.accept(Text.translatable(key + "clears", effect).formatted(Formatting.GRAY));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent, Consumer<Text> tooltip, TooltipType type) {
        describe(stack, tooltip);
    }
}
