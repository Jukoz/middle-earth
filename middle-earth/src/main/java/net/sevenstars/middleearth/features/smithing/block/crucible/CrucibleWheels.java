package net.sevenstars.middleearth.features.smithing.block.crucible;

import com.google.gson.JsonObject;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelCall;
import net.sevenstars.middleearth.wheel.WheelContext;
import net.sevenstars.middleearth.wheel.WheelNode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The crucible's wheels and look-at panels. The hearth's wheel splits into Melt (the base metals, {@link #BASE} in
 * order, the most plentiful item for each going in) and Alloy (every alloy, made from its ingredients or, only when
 * those aren't to hand, by remelting its own ingots). Both list every entry, greyed with what goes in until the
 * inventory holds it; each shows the ingot it makes and loads 1, 5 or all the rounds it can with the wheel kept open. Once anything is in only more of the same is offered, and while metal is molten only what
 * makes that metal. The bench's wheel picks the mould. The panel shows whatever part of the Foundry is looked at.
 */
public final class CrucibleWheels {
    private static final String WHEEL = "wheel." + MiddleEarth.MOD_ID + ".crucible.", HUD = "hud." + MiddleEarth.MOD_ID + ".crucible.";

    /** The melt side's metals, in wheel order; any other metal with only a melt recipe follows when it can be done. */
    private static final List<MetalTypes> BASE = List.of(MetalTypes.COPPER, MetalTypes.TIN, MetalTypes.IRON, MetalTypes.LEAD,
        MetalTypes.SILVER, MetalTypes.GOLD, MetalTypes.MITHRIL);

    private CrucibleWheels() {}

    public static void register() {
        ActionWheels.registerSource(MiddleEarth.id("crucible_recipes"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            if (crucible == null || crucible.busy()) return List.of();
            PlayerEntity player = context.player();
            List<Offer> offers = offers(context.world(), player, crucible);
            List<WheelNode> melt = new ArrayList<>(), alloy = new ArrayList<>();
            for (MetalTypes metal : meltMetals(context.world(), crucible, offers)) {
                if (melt.size() == WheelNode.MAX_OPTIONS) break;
                Offer offer = offers.stream().filter(o -> o.melt && o.metal == metal).findFirst().orElse(null);
                if (offer != null) melt.add(entry(player, offer));
                else if (!crucible.hasInputs()) melt.add(missing(context.world(), metal, true));
            }
            for (MetalTypes metal : alloyMetals(context.world(), crucible)) {
                if (alloy.size() == WheelNode.MAX_OPTIONS) break;
                Offer offer = offers.stream().filter(o -> !o.melt && o.metal == metal).findFirst().orElse(null);
                if (offer != null) alloy.add(entry(player, offer));
                else if (metal != MetalTypes.CHICKEN_NUGGY && !crucible.hasInputs()) alloy.add(missing(context.world(), metal, false));
            }
            Text meltName = Text.translatable(WHEEL + "melt"), alloyName = Text.translatable(WHEEL + "alloy");
            return List.of(
                WheelNode.branch("melt", new ItemStack(Items.LAVA_BUCKET), meltName, Text.translatable(WHEEL + "melt_title"), !melt.isEmpty(), melt),
                WheelNode.branch("alloy", new ItemStack(MetalTypes.BRONZE.getIngot()), alloyName, Text.translatable(WHEEL + "alloy_title"),
                    !alloy.isEmpty(), alloy));
        });
        ActionWheels.registerAction(MiddleEarth.id("crucible_load"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            if (crucible == null) return;
            for (Offer offer : offers(context.world(), context.player(), crucible)) {
                if (offer.id.toString().equals(args.get("recipe").getAsString())) {
                    crucible.load(context.world(), context.player(), offer.items, args.get("rounds").getAsInt());
                    return;
                }
            }
        });
        ActionWheels.registerCondition(MiddleEarth.id("crucible_has_contents"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            return crucible != null && !crucible.busy() && (crucible.hasInputs() || crucible.storage() > 0);
        });
        ActionWheels.registerAction(MiddleEarth.id("crucible_empty"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            if (crucible != null) crucible.empty(context.world(), context.player());
        });
        ActionWheels.registerCondition(MiddleEarth.id("vessel_has_inputs"), (context, args) -> {
            if (context.target().isBlock()) return context.blockEntity() instanceof CrucibleVesselBlockEntity vessel && !vessel.load().inputs().isEmpty();
            net.sevenstars.middleearth.features.smithing.item.CrucibleLoad load = context.player().getMainHandStack().get(net.sevenstars.middleearth.item.DataComponentTypesME.CRUCIBLE_LOAD);
            return load != null && !load.inputs().isEmpty();
        });
        ActionWheels.registerAction(MiddleEarth.id("vessel_empty_inputs"), (context, args) -> {
            if (context.target().isBlock()) {
                if (context.blockEntity() instanceof CrucibleVesselBlockEntity vessel) vessel.emptyInputs(context.player());
                return;
            }
            ItemStack held = context.player().getMainHandStack();
            net.sevenstars.middleearth.features.smithing.item.CrucibleLoad load = held.get(net.sevenstars.middleearth.item.DataComponentTypesME.CRUCIBLE_LOAD);
            if (load == null || load.inputs().isEmpty()) return;
            net.sevenstars.middleearth.features.smithing.item.CrucibleLoad left = load.withoutInputs();
            if (left.isEmpty()) held.remove(net.sevenstars.middleearth.item.DataComponentTypesME.CRUCIBLE_LOAD);
            else held.set(net.sevenstars.middleearth.item.DataComponentTypesME.CRUCIBLE_LOAD, left);
            held.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem.carrySlow(left));
            for (ItemStack in : load.inputs()) context.player().getInventory().offerOrDrop(in.copy());
        });
        ActionWheels.registerCondition(MiddleEarth.id("foundry_section"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            return crucible != null && CrucibleSection.looked(context.player(), crucible) == CrucibleSection.valueOf(args.get("section").getAsString().toUpperCase(java.util.Locale.ROOT));
        });

        ActionWheels.registerSource(MiddleEarth.id("crucible_moulds"), (context, args) -> {
            List<WheelNode> nodes = new ArrayList<>();
            CrucibleBlockEntity crucible = crucible(context);
            if (crucible == null) return nodes;
            for (CrucibleMould mould : CrucibleMould.values()) {
                JsonObject call = new JsonObject();
                call.addProperty("mould", mould.asString());
                nodes.add(WheelNode.leaf(mould.asString(), icon(mould), Text.translatable(WHEEL + "mould." + mould.asString()),
                    crucible.cast().isEmpty() && mould != crucible.mould(), new WheelCall(MiddleEarth.id("crucible_mould"), call)));
            }
            return nodes;
        });
        ActionWheels.registerAction(MiddleEarth.id("crucible_mould"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            if (crucible != null) crucible.setMould(context.world(), CrucibleMould.byName(args.get("mould").getAsString()));
        });

        CrosshairHuds.registerSource(MiddleEarth.id("crucible_vessel"), (context, args) -> {
            if (!context.target().isBlock() || !(context.world().getBlockEntity(context.target().pos()) instanceof CrucibleVesselBlockEntity vessel)) return null;
            net.sevenstars.middleearth.features.smithing.item.CrucibleLoad load = vessel.load();
            List<ItemStack> items = load.inputs().stream().map(ItemStack::copy).toList();
            MetalTypes metal = load.storage() > 0 ? MetalTypes.fromValue(load.metal()) : null;
            List<ItemStack> out = metal == null || metal == MetalTypes.EMPTY ? List.of() : List.of(new ItemStack(metal.getIngot()));
            float heat = load.heatAt(context.world().getTime());
            String ingots = String.format("%.1f", load.storage() / 144F);
            Text text = load.storage() > 0 ? Text.translatable(HUD + (heat > 0 ? "molten" : "cooled"), ingots)
                : !items.isEmpty() ? Text.translatable(HUD + "unmelted") : Text.translatable(HUD + "vessel_empty");
            return new HudView(items, out, null, heat > 0 ? heat : -1F, text);
        });

        CrosshairHuds.registerSource(MiddleEarth.id("foundry"), (context, args) -> {
            CrucibleBlockEntity crucible = crucible(context);
            if (crucible == null) return null;
            CrucibleSection section = CrucibleSection.looked(context.player(), crucible);
            if (section == CrucibleSection.BENCH) {
                Text mould = Text.translatable(WHEEL + "mould." + crucible.mould().asString());
                if (crucible.cast().isEmpty()) return new HudView(List.of(icon(crucible.mould())), List.of(), null, mould);
                return new HudView(List.of(crucible.cast().copy()), List.of(), null, Text.translatable(HUD + "take", mould));
            }
            boolean needsFuel = !crucible.lit() && crucible.fuel().isEmpty() && (crucible.hasInputs() || crucible.storage() > 0);
            if (section == CrucibleSection.HEARTH) {
                List<ItemStack> fuel = crucible.fuel().stream().map(ItemStack::copy).toList();
                Text text = needsFuel ? Text.translatable(HUD + "no_fuel") : Text.translatable(HUD + (crucible.lit() ? "burning" : "unlit"));
                return new HudView(fuel, List.of(), null, crucible.heat(), text);
            }
            if (section == CrucibleSection.WINCH || section == CrucibleSection.FLUE) {
                ItemStack mould = icon(crucible.mould());
                if (crucible.storage() <= 0) return new HudView(List.of(), List.of(mould), null, Text.translatable(HUD + "nothing_to_pour"));
                return new HudView(List.of(new ItemStack(crucible.metal().getIngot())), List.of(mould), null, Text.translatable(HUD + "pour",
                    String.format("%.1f", crucible.storage() / 144F), Text.translatable(WHEEL + "mould." + crucible.mould().asString())));
            }
            if (!crucible.hasPot()) return new HudView(List.of(), List.of(), null, Text.translatable(HUD + "no_pot"));
            List<ItemStack> items = new ArrayList<>();
            for (ItemStack in : crucible.inputs()) items.add(in.copy());
            List<ItemStack> out = crucible.storage() > 0 ? List.of(new ItemStack(crucible.metal().getIngot())) : List.of();
            float progress = crucible.phase() == CrucibleBlockEntity.Phase.DOWN && crucible.hasInputs()
                ? (float) crucible.progress() / CrucibleBlockEntity.MAX_PROGRESS : -1F;
            if (out.isEmpty() && crucible.hasInputs()) {
                RecipeEntry<AlloyingRecipe> recipe = crucible.recipe(context.world());
                MetalTypes metal = recipe == null ? null : CrucibleRecipes.metal(recipe.value());
                if (metal != null) out = List.of(new ItemStack(metal.getIngot()));
            }
            Text text = crucible.storage() > 0
                ? Text.translatable(HUD + "molten", String.format("%.1f", crucible.storage() / 144F))
                : crucible.hasInputs() && crucible.recipe(context.world()) == null ? Text.translatable(HUD + "no_recipe")
                : crucible.hasInputs() ? Text.translatable(HUD + "melting")
                : Text.translatable(HUD + "empty");
            if (needsFuel) {
                text = Text.translatable(HUD + "no_fuel");
            }
            return new HudView(items, out, null, progress, text);
        });
    }

    private static @Nullable CrucibleBlockEntity crucible(WheelContext context) {
        return context.target().isBlock() ? CrucibleBlock.hearthOf(context.world(), context.target().pos(), context.state()) : null;
    }

    private static ItemStack icon(CrucibleMould mould) {
        return new ItemStack(switch (mould) {
            case NUGGET -> Items.IRON_NUGGET;
            case INGOT -> Items.IRON_INGOT;
            case ROD -> ResourceItemsME.ROD;
            case ARMOR_PLATE -> ResourceItemsME.ARMOR_PLATE;
            case LARGE_ROD -> ResourceItemsME.LARGE_ROD;
        });
    }

    // melt: on the melt side; remelt: an alloy made from its own ingots, offered only when its ingredients aren't to hand
    private record Offer(Identifier id, MetalTypes metal, List<ItemStack> items, int amount, boolean melt, boolean remelt) {}

    // an entry by the metal it makes, opening on how many rounds to load
    private static WheelNode entry(PlayerEntity player, Offer offer) {
        int have = rounds(player, offer.items);
        List<WheelNode> amounts = new ArrayList<>(3);
        for (String n : new String[]{"1", "5", "all"}) {
            JsonObject call = new JsonObject();
            call.addProperty("recipe", offer.id.toString());
            call.addProperty("rounds", n.equals("all") ? Integer.MAX_VALUE : Integer.parseInt(n));
            amounts.add(WheelNode.leaf(n, offer.items.getFirst(), Text.translatable(WHEEL + "load_" + n), have > 0,
                new WheelCall(MiddleEarth.id("crucible_load"), call)).withIcons(offer.items).withStay(true));
        }
        ItemStack ingot = new ItemStack(offer.metal.getIngot());
        // creative players have no end of anything
        Text name = Text.translatable(WHEEL + "recipe", ingot.getName(), have == Integer.MAX_VALUE ? "∞" : String.valueOf(have));
        return WheelNode.branch(offer.id.toString(), ingot, name, name, have > 0, amounts);
    }

    // a metal the inventory can't make yet: greyed, showing what goes into it
    private static WheelNode missing(ServerWorld world, MetalTypes metal, boolean melt) {
        ItemStack ingot = new ItemStack(metal.getIngot());
        List<ItemStack> icons = new ArrayList<>();
        for (RecipeEntry<AlloyingRecipe> entry : CrucibleRecipes.all(world)) {
            if (melt(entry.value()) == melt && CrucibleRecipes.metal(entry.value()) == metal && (!melt || entry.value().inputs.size() == 1)) {
                for (Ingredient input : entry.value().inputs) {
                    input.getMatchingItems().findFirst().ifPresent(item -> icons.add(new ItemStack(item)));
                }
                break;
            }
        }
        return WheelNode.branch(metal.getName(), ingot, ingot.getName(), ingot.getName(), false, List.of()).withIcons(icons);
    }

    // every metal an alloying recipe makes, the molten metal's only while some is left
    private static List<MetalTypes> alloyMetals(ServerWorld world, CrucibleBlockEntity crucible) {
        MetalTypes molten = crucible.storage() > 0 ? crucible.metal() : MetalTypes.EMPTY;
        // alloys this Foundry's people can't make are left off the wheel
        return CrucibleRecipes.all(world, crucible.style()).stream().map(RecipeEntry::value).filter(r -> !melt(r)).map(CrucibleRecipes::metal)
            .filter(m -> m != null && (molten == MetalTypes.EMPTY || m == molten)).distinct().sorted().toList();
    }

    // the melt side: the base metals, then any other melt-only metal the inventory can do now
    private static List<MetalTypes> meltMetals(ServerWorld world, CrucibleBlockEntity crucible, List<Offer> offers) {
        MetalTypes molten = crucible.storage() > 0 ? crucible.metal() : MetalTypes.EMPTY;
        List<MetalTypes> out = new ArrayList<>();
        for (MetalTypes metal : BASE) {
            if (molten == MetalTypes.EMPTY || metal == molten) out.add(metal);
        }
        offers.stream().filter(o -> o.melt && !out.contains(o.metal)).map(Offer::metal).distinct().sorted().forEach(out::add);
        return out;
    }

    /** Metals an alloying recipe (different ingredients) makes: their ingot remelts go on the alloy side. */
    private static java.util.Set<MetalTypes> alloyed(ServerWorld world) {
        java.util.Set<MetalTypes> out = java.util.EnumSet.noneOf(MetalTypes.class);
        for (RecipeEntry<AlloyingRecipe> entry : CrucibleRecipes.all(world)) {
            MetalTypes metal = CrucibleRecipes.metal(entry.value());
            if (metal != null && !melt(entry.value())) out.add(metal);
        }
        return out;
    }

    /** Melting: every ingredient the same, so it only remelts a metal. */
    private static boolean melt(AlloyingRecipe recipe) {
        return recipe.inputs.stream().allMatch(input -> input.equals(recipe.inputs.getFirst()));
    }

    // what can go in now: the loaded recipe's own items; else per metal, a melt of the most plentiful item for it and
    // every alloy the inventory has one item per ingredient for (the richest where the same items make two)
    private static List<Offer> offers(ServerWorld world, PlayerEntity player, CrucibleBlockEntity crucible) {
        List<Offer> out = new ArrayList<>();
        if (crucible.hasInputs()) {
            RecipeEntry<AlloyingRecipe> loaded = crucible.recipe(world);
            if (loaded != null && rounds(player, crucible.inputs()) > 0) {
                List<ItemStack> items = crucible.inputs().stream().map(stack -> stack.copyWithCount(1)).toList();
                MetalTypes metal = CrucibleRecipes.metal(loaded.value());
                boolean melt = melt(loaded.value()) && !alloyed(world).contains(metal);
                out.add(new Offer(loaded.id().getValue(), metal, items, loaded.value().amount, melt, !melt && melt(loaded.value())));
            }
            return out;
        }
        MetalTypes molten = crucible.storage() > 0 ? crucible.metal() : MetalTypes.EMPTY;
        java.util.Set<MetalTypes> alloyed = alloyed(world);
        for (RecipeEntry<AlloyingRecipe> entry : CrucibleRecipes.all(world, crucible.style())) {
            AlloyingRecipe recipe = entry.value();
            MetalTypes metal = CrucibleRecipes.metal(recipe);
            if (metal == null || molten != MetalTypes.EMPTY && metal != molten) continue;
            if (melt(recipe)) {
                boolean remelt = alloyed.contains(metal);
                if (recipe.inputs.size() != 1 || out.stream().anyMatch(o -> (o.melt || o.remelt) && o.metal == metal)) continue;
                ItemStack item = plentiful(player, recipe.inputs.getFirst());
                if (item != null) out.add(new Offer(entry.id().getValue(), metal, List.of(item), recipe.amount, !remelt, remelt));
                continue;
            }
            List<ItemStack> items = pick(player.getInventory(), recipe.inputs);
            if (items == null) continue;
            int same = -1;
            for (int i = 0; i < out.size(); i++) {
                if (sameItems(out.get(i).items, items)) same = i;
            }
            Offer offer = new Offer(entry.id().getValue(), metal, items, recipe.amount, false, false);
            if (same < 0) out.add(offer);
            else if (recipe.amount > out.get(same).amount) out.set(same, offer);
        }
        // an alloy's own ingots only stand in when its ingredients aren't to hand
        out.removeIf(o -> o.remelt && out.stream().anyMatch(x -> !x.melt && !x.remelt && x.metal == o.metal));
        out.sort(Comparator.comparing(Offer::metal));
        return out;
    }

    // the inventory item matching the ingredient that the player has most of
    private static @Nullable ItemStack plentiful(PlayerEntity player, Ingredient input) {
        ItemStack best = null;
        int most = 0;
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty() || !input.test(stack)) continue;
            ItemStack one = stack.copyWithCount(1);
            int have = rounds(player, List.of(one));
            if (have > most) {
                best = one;
                most = have;
            }
        }
        return best;
    }

    // one different inventory item for each ingredient, or null
    private static @Nullable List<ItemStack> pick(PlayerInventory inventory, List<Ingredient> inputs) {
        List<ItemStack> picked = new ArrayList<>(inputs.size());
        for (Ingredient input : inputs) {
            ItemStack found = null;
            for (int i = 0; i < inventory.size() && found == null; i++) {
                ItemStack stack = inventory.getStack(i);
                if (!stack.isEmpty() && input.test(stack) && picked.stream().noneMatch(p -> ItemStack.areItemsAndComponentsEqual(p, stack))) {
                    found = stack.copyWithCount(1);
                }
            }
            if (found == null) return null;
            picked.add(found);
        }
        return picked;
    }

    private static boolean sameItems(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) return false;
        for (ItemStack x : a) {
            if (b.stream().noneMatch(y -> ItemStack.areItemsAndComponentsEqual(x, y))) return false;
        }
        return true;
    }

    static int rounds(PlayerEntity player, List<ItemStack> items) {
        int least = Integer.MAX_VALUE;
        for (ItemStack item : items) {
            int count = 0;
            PlayerInventory inventory = player.getInventory();
            for (int i = 0; i < inventory.size(); i++) {
                ItemStack stack = inventory.getStack(i);
                if (ItemStack.areItemsAndComponentsEqual(stack, item)) count += stack.getCount();
            }
            least = Math.min(least, count);
        }
        return player.isCreative() && least > 0 ? Integer.MAX_VALUE : least;
    }

    static void take(PlayerEntity player, ItemStack item, int n) {
        if (player.isCreative()) return;
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.size() && n > 0; i++) {
            ItemStack stack = inventory.getStack(i);
            if (ItemStack.areItemsAndComponentsEqual(stack, item)) {
                int k = Math.min(n, stack.getCount());
                stack.decrement(k);
                n -= k;
            }
        }
    }
}
