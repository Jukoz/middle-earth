package net.sevenstars.middleearth.block.special.refinery;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.google.gson.JsonObject;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.item.items.rings.RingKnowledge;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelCall;
import net.sevenstars.middleearth.wheel.WheelContext;
import net.sevenstars.middleearth.wheel.WheelNode;
import org.jetbrains.annotations.Nullable;

/**
 * The refinery's action wheel hooks (the wheel itself is data: action_wheel/refinery_crucible.json). Sources list the
 * loads the pot can take, each greyed unless the player carries it; picking one takes the pieces from the inventory and
 * drops them into the pot one after another, handing back whatever metal or catalysts were in it.
 */
public final class RefineryWheels {
    private static final Identifier SMELTING = MiddleEarth.id("wheel/smelting");
    private static final List<MetalTypes> RING_METALS = List.of(MetalTypes.COPPER, MetalTypes.IRON, MetalTypes.SILVER,
        MetalTypes.GOLD, MetalTypes.MITHRIL);

    private RefineryWheels() {
    }

    public static void register() {
        ActionWheels.registerCondition(MiddleEarth.id("refinery_idle"), (context, args) -> hearth(context) != null);
        ActionWheels.registerCondition(MiddleEarth.id("refinery_has_contents"), (context, args) -> {
            RefineryHearthBlockEntity hearth = potHearth(context);
            return hearth != null && (hearth.idle() && !hearth.contents().isEmpty() || hearth.nuggetsOnly());
        });
        ActionWheels.registerCondition(MiddleEarth.id("refinery_has_metal"), (context, args) -> {
            RefineryHearthBlockEntity hearth = hearth(context);
            return hearth != null && base(hearth) != null;
        });
        ActionWheels.registerCondition(MiddleEarth.id("knows_ring_lore"), (context, args) -> RingKnowledge.knows(context.player(),
            RegistryKey.of(DynamicRegistriesME.RING_LORE_PAGE, Identifier.of(args.get("page").getAsString()))));

        ActionWheels.registerSource(MiddleEarth.id("refinery_ring_metals"), (context, args) -> {
            List<WheelNode> nodes = new ArrayList<>();
            for (MetalTypes metal : RING_METALS) {
                Item ingot = metal.getIngot();
                nodes.add(WheelNode.leaf(metal.getName(), new ItemStack(ingot), ingot.getName(),
                    plan(context, copies(stack -> stack.isOf(ingot), RefineryCrucible.METALS)) != null,
                    call("refinery_load_ring", "metal", metal.getName())));
            }
            return nodes;
        });
        ActionWheels.registerSource(MiddleEarth.id("refinery_ores"), (context, args) -> {
            List<WheelNode> nodes = new ArrayList<>();
            for (MetalTypes metal : RefineryCrucible.oreMetals()) {
                Item raw = RefineryCrucible.raw(metal);
                nodes.add(WheelNode.leaf(metal.getName(), new ItemStack(raw), raw.getName(),
                    plan(context, oreOf(metal)) != null, call("refinery_load_ore", "metal", metal.getName())));
            }
            return nodes;
        });
        ActionWheels.registerSource(MiddleEarth.id("refinery_alloys"), (context, args) -> {
            RefineryHearthBlockEntity hearth = hearth(context);
            List<WheelNode> nodes = new ArrayList<>();
            if (hearth == null) {
                return nodes;
            }
            for (RecipeEntry<AlloyingRecipe> entry : hearth.alloyRecipes()) {
                MetalTypes metal = RefineryCrucible.metal(entry.value().getAlloyResult());
                if (metal == null || metal.getIcon() == null) {
                    continue;
                }
                ItemStack icon = new ItemStack(metal.getIcon());
                String id = entry.id().getValue().toString();
                nodes.add(WheelNode.leaf(id, icon, metal.getIcon().getName(), plan(context, ingredients(entry.value())) != null,
                    call("refinery_load_alloy", "recipe", id)));
            }
            return nodes;
        });
        ActionWheels.registerSource(MiddleEarth.id("refinery_catalysts"), (context, args) -> {
            RefineryHearthBlockEntity hearth = hearth(context);
            MetalTypes base = hearth == null ? null : base(hearth);
            List<WheelNode> nodes = new ArrayList<>();
            if (base == null) {
                return nodes;
            }
            List<Item[]> pairs = RefineryMelt.catalystPairs(base);
            for (int k = 0; k < pairs.size(); k++) {
                Item[] pair = pairs.get(k);
                nodes.add(WheelNode.leaf("pair_" + k, new ItemStack(pair[0]),
                    Text.translatable("wheel.middle-earth.refinery.pair", pair[0].getName(), pair[1].getName()),
                    plan(context, List.of(stack -> stack.isOf(pair[0]), stack -> stack.isOf(pair[1]))) != null,
                    call("refinery_load_catalysts", "pair", String.valueOf(k))).withIcons(List.of(new ItemStack(pair[0]), new ItemStack(pair[1]))));
            }
            return nodes;
        });

        ActionWheels.registerAction(MiddleEarth.id("refinery_load_ring"), (context, args) -> {
            MetalTypes metal = RefineryCrucible.metal(args.get("metal").getAsString());
            if (metal != null && RING_METALS.contains(metal)) {
                Item ingot = metal.getIngot();
                loadMetals(context, copies(stack -> stack.isOf(ingot), RefineryCrucible.METALS));
            }
        });
        ActionWheels.registerAction(MiddleEarth.id("refinery_load_ore"), (context, args) -> {
            MetalTypes metal = RefineryCrucible.metal(args.get("metal").getAsString());
            if (metal != null && RefineryCrucible.oreMetals().contains(metal)) {
                loadMetals(context, oreOf(metal));
            }
        });
        ActionWheels.registerAction(MiddleEarth.id("refinery_load_alloy"), (context, args) -> {
            RefineryHearthBlockEntity hearth = hearth(context);
            if (hearth == null) {
                return;
            }
            String id = args.get("recipe").getAsString();
            for (RecipeEntry<AlloyingRecipe> entry : hearth.alloyRecipes()) {
                if (entry.id().getValue().toString().equals(id)) {
                    loadMetals(context, ingredients(entry.value()));
                    return;
                }
            }
        });
        ActionWheels.registerAction(MiddleEarth.id("refinery_load_catalysts"), (context, args) -> {
            RefineryHearthBlockEntity hearth = hearth(context);
            MetalTypes base = hearth == null ? null : base(hearth);
            int k = args.get("pair").getAsInt();
            List<Item[]> pairs = base == null ? List.of() : RefineryMelt.catalystPairs(base);
            if (k < 0 || k >= pairs.size()) {
                return;
            }
            Item[] pair = pairs.get(k);
            List<ItemStack> taken = take(context, List.of(stack -> stack.isOf(pair[0]), stack -> stack.isOf(pair[1])));
            if (taken != null) {
                hearth.load(context.player(), new int[]{RefineryCrucible.METALS, RefineryCrucible.METALS + 1}, taken);
            }
        });
        ActionWheels.registerAction(MiddleEarth.id("refinery_empty"), (context, args) -> {
            RefineryHearthBlockEntity hearth = potHearth(context);
            if (hearth != null) {
                hearth.empty(context.player());
            }
        });

        CrosshairHuds.registerSource(MiddleEarth.id("refinery_pot"), (context, args) -> {
            RefineryHearthBlockEntity hearth = potHearth(context);
            RefineryCrucible crucible = hearth == null ? null : hearth.crucible();
            if (crucible == null) {
                return null;
            }
            if (!hearth.hasPot()) {
                return new HudView(List.of(), List.of(), null, Text.translatable("hud.middle-earth.crucible.no_pot"));
            }
            RefineryMelt melt = hearth.melt();
            if (melt != null) {
                return outcome(melt.mode, melt.metal, List.of(), Text.translatable("hud.middle-earth.refinery.melting"));
            }
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < RefineryCrucible.SIZE; i++) {
                ItemStack stack = crucible.getStack(i);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack same = items.stream().filter(seen -> ItemStack.areItemsAndComponentsEqual(seen, stack)).findFirst().orElse(null);
                if (same != null) {
                    same.increment(stack.getCount());
                } else {
                    items.add(stack.copy());
                }
            }
            if (items.isEmpty()) {
                return null;
            }
            RefineryCrucible.Melt load = crucible.melt();
            return load == null ? new HudView(items, List.of(), null, Text.empty())
                : outcome(load.mode(), load.metal(), items, Text.empty());
        });

        CrosshairHuds.registerSource(MiddleEarth.id("refinery_kiln"), (context, args) -> {
            RefineryHearthBlockEntity hearth = partHearth(context, RefineryLayout.Kind.BARS);
            RefineryFuelbox kiln = hearth == null ? null : hearth.fuelbox();
            if (kiln == null) {
                return null;
            }
            List<ItemStack> items = new ArrayList<>();
            for (ItemStack stack : kiln.stacks()) {
                if (!stack.isEmpty()) {
                    items.add(stack.copy());
                }
            }
            double fuel = kiln.total() + (hearth.melt() == null ? 0 : hearth.melt().fuel());
            if (fuel <= 0) {
                return new HudView(items, List.of(), null, Text.translatableWithFallback("hud.middle-earth.refinery.kiln_empty", "Empty: Add fuel"));
            }
            return new HudView(items, List.of(), null, (float) MathHelper.clamp(fuel / KILN_FULL, 0, 1), Text.empty());
        });

        CrosshairHuds.registerSource(MiddleEarth.id("refinery_bellows"), (context, args) -> {
            RefineryHearthBlockEntity hearth = partHearth(context, RefineryLayout.Kind.BELLOWS);
            RefineryCrucible crucible = hearth == null ? null : hearth.crucible();
            if (crucible == null) {
                return null;
            }
            if (hearth.melt() != null) {
                return note("stoke");
            }
            if (crucible.isEmpty()) {
                return note("empty");
            }
            RefineryCrucible.Melt load = crucible.melt();
            if (load == null) {
                return note("check");
            }
            int cost = RefineryMelt.fea(load);
            Text text = Text.translatable("hud.middle-earth.refinery.start");
            if (cost > 0) {
                boolean short_ = !context.player().isCreative() && context.player().experienceLevel < cost;
                text = Text.translatable("hud.middle-earth.refinery.start_cost", text,
                    Text.translatable("hud.middle-earth.refinery.levels", cost).formatted(short_ ? Formatting.RED : Formatting.GREEN));
            }
            return outcome(load.mode(), load.metal(), List.of(), text);
        });
    }

    private static final double KILN_FULL = RefineryFuelbox.SIZE * 64;

    private static HudView note(String key) {
        return new HudView(List.of(), List.of(), null, Text.translatable("hud.middle-earth.refinery." + key));
    }

    private static HudView outcome(RefineryCrucible.Mode mode, MetalTypes metal, List<ItemStack> items, Text text) {
        return switch (mode) {
            case ORE -> new HudView(items, List.of(), SMELTING, text);
            case RING -> {
                var ringMetal = RefineryMelt.ringMetal(metal);
                yield new HudView(items, ringMetal == null ? List.of() : List.of(hot(ToolItemsME.ring(ringMetal, 0, 0))), null, text);
            }
            case ALLOY -> new HudView(items, metal.isPowder() ? List.of(new ItemStack(metal.getIcon()))
                : metal.getIngot() == null ? List.of() : List.of(hot(new ItemStack(metal.getIngot()))), null, text);
        };
    }

    private static ItemStack hot(ItemStack stack) {
        stack.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        return stack;
    }

    private static @Nullable RefineryHearthBlockEntity potHearth(WheelContext context) {
        return partHearth(context, RefineryLayout.Kind.CRUCIBLE);
    }

    private static @Nullable RefineryHearthBlockEntity partHearth(WheelContext context, RefineryLayout.Kind kind) {
        if (!context.target().isBlock() || !(context.state().getBlock() instanceof RefineryPartBlock)
            || RefineryLayout.PARTS.get(RefineryPartBlock.cell(context.state())).kind() != kind) {
            return null;
        }
        return context.world().getBlockEntity(RefineryPartBlock.hearth(context.state(), context.target().pos()))
            instanceof RefineryHearthBlockEntity hearth && hearth.formed() ? hearth : null;
    }

    private static @Nullable RefineryHearthBlockEntity hearth(WheelContext context) {
        RefineryHearthBlockEntity hearth = potHearth(context);
        return hearth != null && hearth.idle() ? hearth : null;
    }

    // the ring metal catalysts are matched to; only ring-metal ingots count, raw pieces and ore never do
    static @Nullable MetalTypes base(RefineryHearthBlockEntity hearth) {
        List<MetalTypes> metals = new ArrayList<>();
        for (int i = 0; i < RefineryCrucible.METALS; i++) {
            ItemStack stack = hearth.contents().getStack(i);
            MetalTypes metal = RefineryCrucible.metalOf(stack);
            if (metal != null && RING_METALS.contains(metal) && stack.isOf(metal.getIngot())) {
                metals.add(metal);
            }
        }
        return metals.isEmpty() ? null : RefineryMelt.mostCommon(metals);
    }

    private static void loadMetals(WheelContext context, List<Predicate<ItemStack>> wants) {
        RefineryHearthBlockEntity hearth = hearth(context);
        List<ItemStack> taken = hearth == null ? null : take(context, wants);
        if (taken != null) {
            int[] slots = new int[taken.size()];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = i;
            }
            hearth.load(context.player(), slots, taken);
        }
    }

    private static WheelCall call(String action, String key, String value) {
        JsonObject args = new JsonObject();
        args.addProperty(key, value);
        return new WheelCall(MiddleEarth.id(action), args);
    }

    private static List<Predicate<ItemStack>> copies(Predicate<ItemStack> want, int count) {
        List<Predicate<ItemStack>> wants = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            wants.add(want);
        }
        return wants;
    }

    private static List<Predicate<ItemStack>> oreOf(MetalTypes metal) {
        Item raw = RefineryCrucible.raw(metal);
        return copies(stack -> stack.isOf(raw) || RefineryCrucible.ore(stack) == metal, RefineryCrucible.METALS);
    }

    private static List<Predicate<ItemStack>> ingredients(AlloyingRecipe recipe) {
        List<Predicate<ItemStack>> wants = new ArrayList<>();
        for (Ingredient input : recipe.inputs) {
            wants.add(stack -> RefineryCrucible.matches(input, stack));
        }
        return wants;
    }

    private static boolean takeable(int slot) {
        return slot < PlayerInventory.MAIN_SIZE || slot == PlayerInventory.OFF_HAND_SLOT;
    }

    /** For each want, an inventory slot holding a piece for it (each piece used once), or null if any is missing. */
    private static int @Nullable [] plan(WheelContext context, List<Predicate<ItemStack>> wants) {
        PlayerInventory inventory = context.player().getInventory();
        int[] used = new int[inventory.size()];
        int[] picks = new int[wants.size()];
        for (int w = 0; w < wants.size(); w++) {
            picks[w] = -1;
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (takeable(slot) && used[slot] < stack.getCount() && wants.get(w).test(stack)) {
                    used[slot]++;
                    picks[w] = slot;
                    break;
                }
            }
            if (picks[w] < 0) {
                return null;
            }
        }
        return picks;
    }

    /** Takes one piece per want from the inventory (creative players keep theirs). */
    private static @Nullable List<ItemStack> take(WheelContext context, List<Predicate<ItemStack>> wants) {
        int[] picks = plan(context, wants);
        if (picks == null) {
            return null;
        }
        ServerPlayerEntity player = context.player();
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : picks) {
            ItemStack stack = player.getInventory().getStack(slot);
            taken.add(player.isCreative() ? stack.copyWithCount(1) : stack.split(1));
        }
        player.getInventory().markDirty();
        return taken;
    }
}
