package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import com.google.gson.JsonObject;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.features.smithing.item.ShapingProgressComponent;
import net.sevenstars.middleearth.features.smithing.recipe.AnvilShapingRecipe;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelCall;
import net.sevenstars.middleearth.wheel.WheelNode;

import java.util.ArrayList;
import java.util.List;

/**
 * The anvil's action wheel (the shapes the pieces on it can take, by their exact count) and its look-at panel
 * (the piece, what it is becoming, and how far along it is). Shapes a cold hard piece can't take are greyed out.
 */
public final class AnvilWheels {
    private static final String LANG = "hud." + MiddleEarth.MOD_ID + ".anvil.";

    private AnvilWheels() {}

    public static void register() {
        ActionWheels.registerSource(MiddleEarth.id("anvil_shapes"), (context, args) -> {
            List<WheelNode> nodes = new ArrayList<>();
            if (!(context.blockEntity() instanceof ShapingAnvilBlockEntity anvil)) return nodes;
            boolean workable = ShapingAnvilBlockEntity.workable(context.world(), anvil.getStack(0));
            for (RecipeEntry<AnvilShapingRecipe> entry : anvil.shapes(context.world())) {
                ItemStack shape = anvil.preview(context.world(), entry.value());
                if (shape.isEmpty()) continue;
                JsonObject call = new JsonObject();
                call.addProperty("recipe", entry.id().getValue().toString());
                nodes.add(WheelNode.leaf(entry.id().getValue().toString(), shape, name(shape), workable,
                    new WheelCall(MiddleEarth.id("anvil_shape"), call)));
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

    private static Text name(ItemStack shape) {
        return shape.getCount() > 1 ? Text.translatable("wheel." + MiddleEarth.MOD_ID + ".anvil.count", shape.getCount(), shape.getName())
            : shape.getName();
    }
}
