package net.sevenstars.middleearth.client.renderer.refinery;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.refinery.RefineryCrucible;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlock;
import net.sevenstars.middleearth.block.special.refinery.RefineryHearthBlockEntity;
import net.sevenstars.middleearth.block.special.refinery.RefineryLayout;
import net.sevenstars.middleearth.block.special.refinery.RefineryMelt;
import net.sevenstars.middleearth.block.special.refinery.RefineryPartBlock;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import org.jetbrains.annotations.Nullable;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;

/**
 * The melt's panel at the left edge while the player stands at a running refinery, in the forge screen's style: the hot
 * crucible and the piece being made, a lava bar zoomed on the current band with its window and a needle, the fire's
 * flame (how hard a bellows pull hits), and the band's slag nugget with its progress. A thought bubble up and right of the
 * crosshair hints at the next move; it clears once the move is made and only comes back for a new need, or for the same
 * one after a short pause.
 */
@Environment(EnvType.CLIENT)
public final class RefineryMeltHud {
    private static final Identifier THOUGHT = MiddleEarth.id("textures/gui/refinery/thought.png");
    private static final Identifier SHEET = MiddleEarth.id("textures/gui/forge_heating.png");
    private static final Identifier FLAME = Identifier.ofVanilla("container/furnace/lit_progress");
    private static final double REACH = 9;
    /** The bar shows from this far under the band's target up to a little past its burn line. */
    private static final double BELOW = 150, PAST_BURN = 20;
    private static final int PANEL_W = 46, BAR_W = 14;
    private static final int NEW_BAND_TICKS = 60, SETTLE_TICKS = 10, COOLDOWN_TICKS = 60;

    // the bubble's state, client only
    private static String shown = "", pending = "";
    private static long pendingSince;
    private static final Map<String, Long> fulfilled = new HashMap<>();
    private static double lastFlame;

    private RefineryMeltHud() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.currentScreen != null || client.options.hudHidden) {
            return;
        }
        RefineryHearthBlockEntity hearth = nearest(client.world, client.player.getBlockPos());
        if (hearth == null) {
            shown = pending = "";
            return;
        }
        RefineryMelt melt = hearth.melt();
        long time = client.world.getTime();
        boolean lit = lit(client.world, hearth);
        if (melt != null) {
            panel(context, client, melt, lit);
        }
        Hint hint = bubbleHint(hint(hearth, melt, lit, time), melt, time);
        if (hint != null) {
            int cx = context.getScaledWindowWidth() / 2, cy = context.getScaledWindowHeight() / 2;
            // a whole-pixel scale that keeps the cloud about a quarter of the screen's height at any GUI scale
            int scale = Math.max(2, Math.round(context.getScaledWindowHeight() / 80F));
            float bob = MathHelper.sin((time + tickCounter.getTickProgress(false)) / 8F) * scale;
            bubble(context, hint.icon, cx + 6 * scale, cy - 26 * scale + Math.round(bob), scale, time);
        }
    }

    private static @Nullable RefineryHearthBlockEntity nearest(ClientWorld world, BlockPos at) {
        RefineryHearthBlockEntity best = null;
        double bestDistance = REACH * REACH;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof RefineryHearthBlockEntity hearth && active(hearth)) {
                        double distance = hearth.getPos().getSquaredDistance(at);
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = hearth;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean active(RefineryHearthBlockEntity hearth) {
        BlockState state = hearth.getCachedState();
        return state.getBlock() instanceof RefineryHearthBlock && state.get(RefineryHearthBlock.FORMED)
            && (hearth.melt() != null || !hearth.mould().isEmpty() || hearth.pouring());
    }

    private static boolean lit(ClientWorld world, RefineryHearthBlockEntity hearth) {
        BlockState bars = world.getBlockState(RefineryLayout.at(hearth.getPos(),
            hearth.getCachedState().get(RefineryHearthBlock.FACING), RefineryLayout.PARTS.get(RefineryLayout.index(RefineryLayout.Kind.BARS))));
        return bars.getBlock() instanceof RefineryPartBlock && bars.get(RefineryPartBlock.LIT);
    }

    private static void panel(DrawContext context, MinecraftClient client, RefineryMelt melt, boolean lit) {
        int screenH = context.getScaledWindowHeight();
        int barH = MathHelper.clamp(screenH - 150, 60, 120);
        int h = barH + 86;
        int x = 4, y = (screenH - h) / 2;
        frame(context, x, y, PANEL_W, h);

        // the hot crucible and what it makes
        context.drawTexture(RenderPipelines.GUI_TEXTURED, SHEET, x + 3, y + 4, 228, 74, 20, 24, 256, 256);
        context.drawItem(product(melt), x + 26, y + 8);

        int bx = x + (PANEL_W - BAR_W) / 2, by = y + 32;
        bar(context, client, melt, bx, by, barH, x + PANEL_W + 3);

        // the flame: its height is how hard the next pull will hit
        int fy = by + barH + 4;
        int flameH = lit ? 3 + (int) Math.round(melt.flame * 11) : 0;
        if (flameH > 0) {
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, FLAME, 14, 14, 0, 14 - flameH, x + (PANEL_W - 14) / 2, fy + 14 - flameH, 14, flameH);
        }

        // the band being driven off
        int sy = fy + 18;
        RefineryMelt.Band band = melt.band();
        if (band != null) {
            ItemStack icon = RefineryMelt.slag(band);
            context.drawItem(icon.isEmpty() ? new ItemStack(Items.COBBLESTONE) : icon.copyWithCount(1), x + 4, sy);
            int w = PANEL_W - 8, done = (int) Math.round(melt.progress() * w);
            context.fill(x + 4, sy + 18, x + 4 + w, sy + 21, 0xFF373737);
            context.fill(x + 4, sy + 18, x + 4 + done, sy + 21, 0xFF6FCF4A);
        }
        String count = Math.min(melt.index() + 1, melt.bands.size()) + "/" + melt.bands.size();
        context.drawText(client.textRenderer, count, x + 22, sy + 5, 0xFF3F3F3F, false);
    }

    /** A window frame like ME's screens: black rim, light top-left, dark bottom-right, grey face. */
    private static void frame(DrawContext context, int x, int y, int w, int h) {
        context.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        context.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        context.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        context.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        context.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        context.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, 0xFF555555);
    }

    private static ItemStack product(RefineryMelt melt) {
        ItemStack stack;
        if (melt.mode == RefineryCrucible.Mode.RING && melt.ringMetal() != null) {
            stack = ToolItemsME.ring(melt.ringMetal(), 100, melt.polarity);
        } else {
            stack = melt.metal.getIngot() == null ? new ItemStack(Items.IRON_INGOT) : new ItemStack(melt.metal.getIngot());
        }
        stack.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        return stack;
    }

    private static void bar(DrawContext context, MinecraftClient client, RefineryMelt melt, int x, int y, int barH, int textX) {
        RefineryMelt.Band band = melt.band();
        double target = band != null ? band.target() : melt.floor() + BELOW / 2;
        double low = target - BELOW, high = band != null ? melt.burnLine() + PAST_BURN : target + 90;
        // a sunken slot like the forge's gauge
        context.fill(x - 1, y - 1, x + BAR_W + 1, y + barH + 1, 0xFF373737);
        context.fill(x, y, x + BAR_W + 1, y + barH + 1, 0xFFFFFFFF);
        context.fill(x, y, x + BAR_W, y + barH, 0xFF2A2420);
        // the lava fill from the forge's own strip, tiled up to the heat
        int fill = (int) Math.round(MathHelper.clamp((melt.heat - low) / (high - low), 0, 1) * barH);
        for (int done = 0; done < fill; ) {
            int piece = Math.min(58, fill - done);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, SHEET, x, y + barH - done - piece, 178, 56 + 58 - piece, BAR_W, piece, 256, 256);
            done += piece;
        }
        if (band != null) {
            int top = row(band.target() + melt.width, low, high, y, barH), bottom = row(band.target() - melt.width, low, high, y, barH);
            context.fill(x, top, x + BAR_W, bottom, 0x40FFFFFF);
            context.fill(x - 3, top, x + BAR_W + 3, top + 1, 0xFFFFD75A);
            context.fill(x - 3, bottom, x + BAR_W + 3, bottom + 1, 0xFFFFD75A);
            // past this red line the round burns
            int burn = row(melt.burnLine(), low, high, y, barH);
            context.fill(x - 3, burn, x + BAR_W + 3, burn + 1, 0xFFE03020);
        }
        // the needle: a mark across the bar with a pointer on its right, and the heat beside the panel
        int needle = row(melt.heat, low, high, y, barH);
        context.fill(x - 2, needle, x + BAR_W + 2, needle + 1, 0xFFFFFFFF);
        context.fill(x + BAR_W + 2, needle - 2, x + BAR_W + 3, needle + 3, 0xFFFFFFFF);
        context.fill(x + BAR_W + 3, needle - 1, x + BAR_W + 4, needle + 2, 0xFFFFFFFF);
        context.drawText(client.textRenderer, Math.round(melt.heat) + "°C", textX, needle - 4, 0xFFFFFFFF, true);
    }

    private static int row(double heat, double low, double high, int y, int barH) {
        return y + barH - (int) Math.round(MathHelper.clamp((heat - low) / (high - low), 0, 1) * barH);
    }

    private record Hint(String key, ItemStack icon) {
    }

    /** What the smith should do next; null while the band is being worked well. */
    private static @Nullable Hint hint(RefineryHearthBlockEntity hearth, @Nullable RefineryMelt melt, boolean lit, long time) {
        ItemStack mould = hearth.mould();
        if (!mould.isEmpty()) {
            return RefineryTongsItem.isHot(mould) ? new Hint("tongs", new ItemStack(ToolItemsME.IRON_SMITHING_TONGS)) : new Hint("take", mould.copyWithCount(1));
        }
        if (melt == null || hearth.pouring()) {
            return null;
        }
        if (melt.clean() || melt.poured()) {
            return new Hint("lever", new ItemStack(Items.LEVER));
        }
        RefineryMelt.Band band = melt.band();
        if (band == null) {
            return null;
        }
        if (!lit) {
            return new Hint("coal", new ItemStack(Items.COAL));
        }
        if (melt.index() > 0 && time - melt.bandAt() < NEW_BAND_TICKS) {
            ItemStack next = RefineryMelt.slag(band);
            return new Hint("band" + melt.index(), next.isEmpty() ? new ItemStack(Items.COBBLESTONE) : next.copyWithCount(1));
        }
        double off = melt.heat - band.target();
        if (off > melt.width) {
            return new Hint("clock", new ItemStack(Items.CLOCK));
        }
        // still climbing to the floor on the fire alone, or the flame is still carrying it up: nothing to do yet
        if (off < -melt.width && melt.heat >= melt.floor() - 5 && melt.flame <= 0.02) {
            return new Hint("bellows", new ItemStack(SmithingBlocks.BELLOWS.asItem()));
        }
        return null;
    }

    /**
     * Turns the raw need into what the bubble shows: a need must hold a moment before it shows, a shown need that is met
     * (the need goes, or the bellows were pulled) clears and starts that need's pause, and it isn't shown again until the
     * pause is over.
     */
    private static @Nullable Hint bubbleHint(@Nullable Hint need, @Nullable RefineryMelt melt, long time) {
        String key = need == null ? "" : need.key;
        boolean pulled = melt != null && melt.flame > lastFlame + 0.05;
        lastFlame = melt == null ? 0 : melt.flame;
        if (!shown.isEmpty() && (!shown.equals(key) || shown.equals("bellows") && pulled)) {
            fulfilled.put(shown, time);
            shown = "";
        }
        if (key.isEmpty()) {
            pending = "";
            return null;
        }
        if (shown.isEmpty()) {
            if (!key.equals(pending)) {
                pending = key;
                pendingSince = time;
            }
            Long met = fulfilled.get(key);
            boolean rested = met == null || time - met >= COOLDOWN_TICKS || time < met;
            if (rested && time - pendingSince >= SETTLE_TICKS) {
                shown = key;
            }
        }
        return shown.equals(key) ? need : null;
    }

    // the cloud, its trail of dots running down-left toward the crosshair and appearing one after the other
    private static void bubble(DrawContext context, ItemStack icon, int x, int y, int scale, long time) {
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(scale, scale);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, THOUGHT, 0, 0, 0, 0, 26, 22, 32, 32);
        long phase = (time / 10) % 4;
        if (phase >= 1) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, THOUGHT, 1, 21, 26, 0, 5, 5, 32, 32);
        }
        if (phase >= 2) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, THOUGHT, -3, 27, 26, 6, 3, 3, 32, 32);
        }
        context.drawItem(icon, 5, 3);
        matrices.popMatrix();
    }
}
