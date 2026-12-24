package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import com.google.gson.JsonObject;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.features.smithing.item.ShapingProgressComponent;
import net.sevenstars.middleearth.features.smithing.recipe.AnvilShapingRecipe;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelCall;
import net.sevenstars.middleearth.wheel.WheelNode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The anvil's action wheel and its look-at panel. The wheel lists every shape the pieces on it are the right material
 * for, in rings by kind (stock, tool heads, blades and hilts, armour, ingots and nuggets). Shapes the pieces can't take
 * now (wrong count, or a cold hard piece) are greyed out and say why; so is a ring with nothing in it to make. The
 * panel shows the piece, what it is becoming, and how far along it is.
 */
public final class AnvilWheels {
    private static final String LANG = "hud." + MiddleEarth.MOD_ID + ".anvil.";
    private static final String WHEEL = "wheel." + MiddleEarth.MOD_ID + ".anvil.";

    private AnvilWheels() {}

    public static void register() {
        ActionWheels.registerSource(MiddleEarth.id("anvil_shapes"), (context, args) -> {
            if (!(context.blockEntity() instanceof ShapingAnvilBlockEntity anvil)) return new ArrayList<>();
            ItemStack piece = anvil.getStack(0);
            boolean workable = ShapingAnvilBlockEntity.workable(context.world(), piece);
            Map<Category, List<Shape>> byCategory = new EnumMap<>(Category.class);
            List<RecipeEntry<AnvilShapingRecipe>> all = new ArrayList<>(anvil.allShapes(context.world()));
            all.sort(Comparator.comparing((RecipeEntry<AnvilShapingRecipe> entry) -> entry.value().getCount())
                .thenComparing(entry -> entry.id().getValue().toString()));
            for (RecipeEntry<AnvilShapingRecipe> entry : all) {
                AnvilShapingRecipe recipe = entry.value();
                ItemStack shape = anvil.preview(context.world(), recipe);
                if (shape.isEmpty()) continue;
                boolean counted = recipe.getCount() == piece.getCount();
                Text reason = !counted ? Text.translatable(WHEEL + "needs_count", recipe.getCount(), piece.getName())
                    : !workable ? Text.translatable(WHEEL + "needs_heat") : null;
                byCategory.computeIfAbsent(Category.of(shape), c -> new ArrayList<>()).add(new Shape(entry, shape, reason));
            }
            List<WheelNode> nodes = new ArrayList<>();
            for (Map.Entry<Category, List<Shape>> group : byCategory.entrySet()) {
                List<WheelNode> leaves = group.getValue().stream().map(AnvilWheels::leaf).toList();
                if (byCategory.size() == 1) return new ArrayList<>(cap(leaves)); // one kind of shape needs no ring of its own
                Category category = group.getKey();
                Text reason = categoryReason(group.getValue(), piece);
                Text title = Text.translatable(WHEEL + "category." + category.key);
                Text label = reason == null ? title : Text.translatable(WHEEL + "greyed", title, reason);
                nodes.add(WheelNode.branch(category.key, group.getValue().getFirst().shape(), label, title, reason == null,
                    cap(leaves)));
            }
            return nodes;
        });
        ActionWheels.registerAction(MiddleEarth.id("anvil_shape"), (context, args) -> {
            if (context.blockEntity() instanceof ShapingAnvilBlockEntity anvil && args.has("recipe")) {
                Identifier recipe = Identifier.tryParse(args.get("recipe").getAsString());
                if (recipe != null) anvil.choose(context.world(), recipe);
            }
        });

        CrosshairHuds.registerSource(MiddleEarth.id("shaping_anvil"), (context, args) -> {
            if (!(context.blockEntity() instanceof ShapingAnvilBlockEntity anvil)) return null;
            ItemStack piece = anvil.getStack(0);
            if (piece.isEmpty()) return null;
            boolean workable = ShapingAnvilBlockEntity.workable(context.world(), piece);
            ShapingProgressComponent progress = piece.get(DataComponentTypesME.SHAPING_PROGRESS);
            if (progress != null) {
                // shown as the part it is becoming (as the piece is drawn anyway), so its item bar doesn't repeat the panel's
                ItemStack shown = progress.target().copyWithCount(1);
                if (piece.contains(DataComponentTypesME.TEMPERATURE_DATA)) {
                    shown.set(DataComponentTypesME.TEMPERATURE_DATA, piece.get(DataComponentTypesME.TEMPERATURE_DATA));
                }
                Text note = progress.fraction() >= 1F
                    ? Text.translatable(LANG + (RefineryTongsItem.isHot(piece) ? "quench" : "quench_cold"))
                    : workable ? Text.empty() : Text.translatable(LANG + "needs_heat");
                return new HudView(List.of(shown), List.of(), null, progress.fraction(), note);
            }
            AnvilShapingRecipe chosen = anvil.chosenRecipe(context.world());
            if (chosen != null) {
                return new HudView(List.of(piece.copy()), List.of(anvil.preview(context.world(), chosen)), null,
                    Text.translatable(workable ? LANG + "strike" : LANG + "needs_heat"));
            }
            if (anvil.shapes(context.world()).isEmpty()) return new HudView(List.of(piece.copy()), List.of(), null, Text.empty());
            return new HudView(List.of(piece.copy()), List.of(), null,
                Text.translatable(LANG + "choose", Text.keybind("key." + MiddleEarth.MOD_ID + ".action_wheel")));
        });
    }

    /** The kinds of shape, each its own ring on the wheel, in the order they sit around it. */
    private enum Category {
        STOCK("stock"), TOOL_HEADS("tool_heads"), BLADES("blades"), ARMOUR("armour"), METAL("metal");

        final String key;

        Category(String key) {
            this.key = key;
        }

        static Category of(ItemStack shape) {
            if (shape.isOf(ResourceItemsME.ROD) || shape.isOf(ResourceItemsME.LARGE_ROD) || shape.isOf(ResourceItemsME.ARMOR_PLATE)) {
                return STOCK;
            }
            if (metal(MetalTypes.getMetalByIngot(shape.getItem())) || metal(MetalTypes.getMetalByNugget(shape.getItem()))) {
                return METAL;
            }
            String path = Registries.ITEM.getId(shape.getItem()).getPath();
            if (path.endsWith("_head")) return TOOL_HEADS;
            if (path.contains("blade") || path.contains("hilt")) return BLADES;
            return ARMOUR;
        }

        private static boolean metal(@Nullable MetalTypes type) {
            return type != null && type != MetalTypes.EMPTY;
        }
    }

    /** One shape on the wheel; {@code reason} says why it can't be picked, null when it can. */
    private record Shape(RecipeEntry<AnvilShapingRecipe> entry, ItemStack shape, @Nullable Text reason) {}

    private static WheelNode leaf(Shape shape) {
        JsonObject call = new JsonObject();
        call.addProperty("recipe", shape.entry().id().getValue().toString());
        Text label = shape.reason() == null ? name(shape.shape()) : Text.translatable(WHEEL + "greyed", name(shape.shape()), shape.reason());
        return WheelNode.leaf(shape.entry().id().getValue().toString(), shape.shape(), label, shape.reason() == null,
            new WheelCall(MiddleEarth.id("anvil_shape"), call));
    }

    /** Null when something in the ring can be made; else why not: heat, or the counts its shapes need. */
    private static @Nullable Text categoryReason(List<Shape> shapes, ItemStack piece) {
        if (shapes.stream().anyMatch(shape -> shape.reason() == null)) return null;
        List<Integer> counts = shapes.stream().map(shape -> shape.entry().value().getCount())
            .filter(count -> count != piece.getCount()).distinct().sorted().toList();
        if (counts.isEmpty()) return Text.translatable(WHEEL + "needs_heat");
        String joined = String.join("/", counts.stream().map(String::valueOf).toList());
        return Text.translatable(WHEEL + "needs_count", joined, piece.getName());
    }

    private static List<WheelNode> cap(List<WheelNode> nodes) {
        return nodes.size() > WheelNode.MAX_OPTIONS ? nodes.subList(0, WheelNode.MAX_OPTIONS) : nodes;
    }

    private static Text name(ItemStack shape) {
        return shape.getCount() > 1 ? Text.translatable("wheel." + MiddleEarth.MOD_ID + ".anvil.count", shape.getCount(), shape.getName())
            : shape.getName();
    }
}
