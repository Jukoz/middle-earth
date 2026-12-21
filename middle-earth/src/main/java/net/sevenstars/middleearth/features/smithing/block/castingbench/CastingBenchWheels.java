package net.sevenstars.middleearth.features.smithing.block.castingbench;

import com.google.gson.JsonObject;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleMould;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelCall;
import net.sevenstars.middleearth.wheel.WheelContext;
import net.sevenstars.middleearth.wheel.WheelNode;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The Casting Bench's mould wheel, which turns every bench of the group, and its look-at panel. */
public final class CastingBenchWheels {
    private static final String WHEEL = "wheel." + MiddleEarth.MOD_ID + ".crucible.", HUD = "hud." + MiddleEarth.MOD_ID + ".casting_bench.";

    private CastingBenchWheels() {}

    public static void register() {
        ActionWheels.registerSource(MiddleEarth.id("casting_bench_moulds"), (context, args) -> {
            List<WheelNode> nodes = new ArrayList<>();
            BlockPos pos = pos(context);
            if (pos == null) return nodes;
            CrucibleMould current = context.world().getBlockState(pos).get(CastingBenchBlock.MOULD);
            boolean empty = CastingBenchBlock.group(context.world(), pos).stream()
                .noneMatch(m -> context.world().getBlockEntity(m) instanceof CastingBenchBlockEntity b && b.hasCast());
            for (CrucibleMould mould : CrucibleMould.values()) {
                JsonObject call = new JsonObject();
                call.addProperty("mould", mould.asString());
                nodes.add(WheelNode.leaf(mould.asString(), icon(mould), Text.translatable(WHEEL + "mould." + mould.asString()),
                    empty && mould != current, new WheelCall(MiddleEarth.id("casting_bench_mould"), call)));
            }
            return nodes;
        });
        ActionWheels.registerAction(MiddleEarth.id("casting_bench_mould"), (context, args) -> {
            BlockPos pos = pos(context);
            if (pos != null) CastingBenchBlock.setMould(context.world(), pos, CrucibleMould.byName(args.get("mould").getAsString()));
        });

        CrosshairHuds.registerSource(MiddleEarth.id("casting_bench"), (context, args) -> {
            BlockPos pos = pos(context);
            if (pos == null || !(context.world().getBlockEntity(pos) instanceof CastingBenchBlockEntity bench)) return null;
            BlockState state = context.world().getBlockState(pos);
            CrucibleMould mould = state.get(CastingBenchBlock.MOULD);
            int benches = CastingBenchBlock.group(context.world(), pos).size();
            Text name = Text.translatable(WHEEL + "mould." + mould.asString());
            if (!bench.hasCast()) {
                return new HudView(List.of(icon(mould)), List.of(), null,
                    Text.translatable(HUD + "mould", name, benches, String.format("%.1f", benches * BenchCells.capacity(mould) * CastingBenchClicks.per(mould) / 144F)));
            }
            return new HudView(List.of(bench.cast().copy()), List.of(), null,
                Text.translatable(HUD + (bench.heat() > 0 ? "take_hot" : "take"), name));
        });
    }

    private static @Nullable BlockPos pos(WheelContext context) {
        return context.target().isBlock() && CastingBenchBlock.isBench(context.world(), context.target().pos()) ? context.target().pos() : null;
    }

    public static ItemStack icon(CrucibleMould mould) {
        return new ItemStack(switch (mould) {
            case NUGGET -> Items.IRON_NUGGET;
            case INGOT -> Items.IRON_INGOT;
            case ROD -> ResourceItemsME.ROD;
            case ARMOR_PLATE -> ResourceItemsME.ARMOR_PLATE;
            case LARGE_ROD -> ResourceItemsME.LARGE_ROD;
        });
    }
}
