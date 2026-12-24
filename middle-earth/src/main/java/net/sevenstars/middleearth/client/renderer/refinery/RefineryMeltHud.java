package net.sevenstars.middleearth.client.renderer.refinery;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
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
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;
import net.sevenstars.middleearth.item.items.rings.RingKnowledge;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import org.jetbrains.annotations.Nullable;

/**
 * The refinery's HUD; no temperatures anywhere, the fire and the metal are the cues.
 * <ul>
 * <li>Left of the crosshair, near a refinery with a melt, a pour or a filled mould: a faint panel with the next step
 * that isn't about heat (add coal, pull the chain, take the piece, an unlearned craft) and the melt's rounds (cleared,
 * burnt, still to come; the current round's slag and its progress).</li>
 * <li>Aiming at the pull chain: what a pull does now.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class RefineryMeltHud {
    private static final double REACH = 9;
    private static final int GAP = 10, PAD = 3, MARK = 4;
    private static final int FACE = 0x30C6C6C6, LIGHT = 0x40FFFFFF, SHADOW = 0x40555555, OUTLINE = 0x60000000, TEXT = 0xFFFFFFFF;
    private static final int CLEARED = 0xFF6FCF4A, BURNT = 0xFFC03020, AHEAD = 0x80A0A0A0, BAR_BACK = 0xA0202020;
    private static final Identifier HEAT_FLAME = MiddleEarth.id("textures/gui/refinery/heat_flame.png");
    private static final int FLAME_W = 16, FLAME_H = 24, FLAME_FRAMES = 8, FLAME_ROWS = 5;
    private static final int[] FLAME_FPS = {3, 4, 6, 8, 12};

    private RefineryMeltHud() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity player = client.player;
        if (player == null || client.world == null || client.currentScreen != null || client.options.hudHidden) {
            return;
        }
        Aim aim = aim(client);
        if (aim != null && aim.chain) {
            chainHud(context, client, aim.hearth);
        }
        RefineryHearthBlockEntity hearth = nearest(client.world, player.getBlockPos());
        if (hearth != null) {
            minigame(context, client, hearth, aim != null && aim.chain && aim.hearth == hearth);
        }
    }

    // what the crosshair is on

    private record Aim(RefineryHearthBlockEntity hearth, boolean chain) {
    }

    private static @Nullable Aim aim(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockState state = client.world.getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof RefineryPartBlock)
            || !(client.world.getBlockEntity(RefineryPartBlock.hearth(state, hit.getBlockPos())) instanceof RefineryHearthBlockEntity hearth)
            || !hearth.formed()) {
            return null;
        }
        return new Aim(hearth, hearth.controlAt(hit.getPos()) == RefineryHearthBlockEntity.Control.PULL_CHAIN);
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

    // left of the crosshair: next step and rounds

    private record Step(ItemStack icon, Text text) {
    }

    /** The next step that isn't about heat; null while there's nothing to do but work the fire. */
    private static @Nullable Step step(RefineryHearthBlockEntity hearth, @Nullable RefineryMelt melt, boolean lit, boolean onChain) {
        ItemStack mould = hearth.mould();
        if (!mould.isEmpty()) {
            return RefineryTongsItem.isHot(mould) ? new Step(new ItemStack(ToolItemsME.STEEL_SMITHING_TONGS), text("tongs", "Too Hot: Take it with tongs"))
                : new Step(mould.copyWithCount(1), text("take", "Cooled: Take it from the mould"));
        }
        if (melt == null && !hearth.pouring() && hearth.crucible() != null && !hearth.crucible().isEmpty()
            && !RingKnowledge.knows(MinecraftClient.getInstance().player, RingLorePageRegistry.METALS_REFINED)) {
            return new Step(new ItemStack(ToolItemsME.LOST_LORE_PAGE), text("unlearned", "Unlearned: Of Metals Refined"));
        }
        if (melt == null || hearth.pouring()) {
            return null;
        }
        if (melt.clean() || melt.poured()) {
            return onChain ? null : new Step(new ItemStack(Items.IRON_CHAIN), text("pull", "Refined: Pull the chain to pour"));
        }
        if (melt.band() != null && !lit) {
            return new Step(new ItemStack(Items.COAL), text("coal", "Fire Out: Add coal"));
        }
        return null;
    }

    private static void minigame(DrawContext context, MinecraftClient client, RefineryHearthBlockEntity hearth, boolean onChain) {
        TextRenderer font = client.textRenderer;
        RefineryMelt melt = hearth.melt();
        Step step = step(hearth, melt, lit(client.world, hearth), onChain);
        boolean rounds = melt != null && !melt.bands.isEmpty() && !melt.poured();
        if (step == null && !rounds) {
            return;
        }
        int stepW = step == null ? 0 : 16 + 3 + font.getWidth(step.text);
        int n = rounds ? melt.bands.size() : 0;
        int roundsW = rounds ? Math.max(n * (MARK + 1) - 1, 16 + 3 + 30) : 0;
        int flameW = melt == null ? 0 : FLAME_W + 3;
        int width = Math.max(stepW, roundsW) + flameW + 2 * PAD;
        int height = Math.max((step == null ? 0 : 16) + (step != null && rounds ? 3 : 0) + (rounds ? MARK + 2 + 16 : 0),
            melt == null ? 0 : FLAME_H) + 2 * PAD;
        int right = context.getScaledWindowWidth() / 2 - GAP, left = right - width;
        int top = context.getScaledWindowHeight() / 2 - height / 2;
        panel(context, left, top, width, height);
        if (melt != null) {
            flame(context, client, melt, lit(client.world, hearth), right - PAD - FLAME_W, top + (height - FLAME_H) / 2);
            width -= flameW;
        }
        int x = left + PAD, y = top + PAD;
        if (step != null) {
            context.drawItem(step.icon, x, y);
            context.drawTextWithShadow(font, step.text, x + 19, y + 4, TEXT);
            y += 16 + 3;
        }
        if (rounds) {
            for (int k = 0; k < n; k++) {
                int mx = x + k * (MARK + 1);
                int colour = k < melt.index() ? (melt.progress(k) >= 1 ? CLEARED : BURNT) : AHEAD;
                context.fill(mx, y, mx + MARK, y + MARK, colour);
                if (k == melt.index()) {
                    context.fill(mx, y + MARK, mx + MARK, y + MARK + 1, TEXT);
                }
            }
            y += MARK + 2;
            RefineryMelt.Band band = melt.band();
            if (band != null) {
                ItemStack slag = RefineryMelt.slag(band);
                context.drawItem(slag.isEmpty() ? new ItemStack(Items.COBBLESTONE) : slag.copyWithCount(1), x, y);
                int bx = x + 19, by = y + 7, bw = width - 2 * PAD - 19;
                context.fill(bx, by, bx + bw, by + 3, BAR_BACK);
                context.fill(bx, by, bx + (int) Math.round(melt.progress() * bw), by + 3, CLEARED);
            } else {
                context.drawItem(product(melt), x, y);
            }
        }
    }

    /**
     * The flame meter: the fire under the pot as a looping flame, one row of the sheet per heat state (embers with the
     * fire out, then too cool, in the band, hot, burning), each faster than the last; past the burn line it jitters.
     */
    private static void flame(DrawContext context, MinecraftClient client, RefineryMelt melt, boolean lit, int x, int y) {
        double stage = melt.heatStage();
        int row = !lit ? 0 : 1 + MathHelper.clamp((int) stage, 0, 3);
        long ticks = client.world == null ? 0 : client.world.getTime();
        int frame = (int) (ticks * FLAME_FPS[row] / 20 % FLAME_FRAMES);
        int jitter = row == 4 ? (int) ((ticks * 7 + frame) % 3) - 1 : 0;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, HEAT_FLAME, x + jitter, y, frame * FLAME_W, row * FLAME_H,
            FLAME_W, FLAME_H, FLAME_FRAMES * FLAME_W, FLAME_ROWS * FLAME_H);
    }

    private static ItemStack product(RefineryMelt melt) {
        ItemStack stack;
        if (melt.mode == RefineryCrucible.Mode.RING && melt.ringMetal() != null) {
            stack = ToolItemsME.ring(melt.ringMetal(), 100, melt.polarity);
        } else {
            stack = melt.metal.getIcon() == null ? new ItemStack(Items.IRON_INGOT) : new ItemStack(melt.metal.getIcon());
        }
        if (!melt.metal.isPowder()) stack.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        return stack;
    }

    // the pull chain

    private static void chainHud(DrawContext context, MinecraftClient client, RefineryHearthBlockEntity hearth) {
        RefineryMelt melt = hearth.melt();
        ItemStack icon = ItemStack.EMPTY;
        Text text;
        Text second = null;
        if (hearth.pouring()) {
            text = text("pouring", "Pouring: Wait for the mould");
        } else if (!hearth.mould().isEmpty()) {
            text = text("clear_mould", "Mould Full: Clear the mould");
        } else if (melt != null && (melt.clean() || melt.poured())) {
            icon = product(melt);
            text = text("pour", "Refined: Pull to pour");
        } else if (melt != null) {
            text = text("still_refining", "Refining: Not ready to pour");
        } else if (hearth.crucible() != null && !hearth.crucible().isEmpty()) {
            text = text("pull_start", "Loaded: Pull to start refining");
            RefineryCrucible crucible = hearth.crucible();
            if (crucible.metalsFull()) {
                int cost = crucible.ringLoad() == null ? 0 : RefineryMelt.fea(new RefineryCrucible.Melt(RefineryCrucible.Mode.RING, crucible.ringLoad()));
                PlayerEntity player = client.player;
                boolean short_ = player != null && !player.isCreative() && player.experienceLevel < cost;
                second = cost <= 0 ? text("no_cost", "Costs no levels")
                    : Text.translatableWithFallback("hud.middle-earth.refinery.cost", "Costs %s levels", cost)
                    .formatted(short_ ? Formatting.RED : Formatting.GREEN);
            }
        } else {
            text = text("nothing_to_pour", "Empty: Nothing to pour");
        }
        TextRenderer font = client.textRenderer;
        int lines = second == null ? 1 : 2;
        int textW = Math.max(font.getWidth(text), second == null ? 0 : font.getWidth(second));
        int textH = lines * font.fontHeight + (lines - 1) * 2;
        int width = (icon.isEmpty() ? 0 : 19) + textW + 2 * PAD, height = Math.max(icon.isEmpty() ? 0 : 16, textH) + 2 * PAD;
        int left = context.getScaledWindowWidth() / 2 + GAP, top = context.getScaledWindowHeight() / 2 - height / 2;
        panel(context, left, top, width, height);
        int x = left + PAD;
        if (!icon.isEmpty()) {
            context.drawItem(icon, x, top + PAD);
            x += 19;
        }
        int y = top + (height - textH) / 2 + 1;
        context.drawTextWithShadow(font, text, x, y, TEXT);
        if (second != null) {
            context.drawTextWithShadow(font, second, x, y + font.fontHeight + 2, TEXT);
        }
    }

    private static Text text(String key, String fallback) {
        return Text.translatableWithFallback("hud.middle-earth.refinery." + key, fallback);
    }

    // ME's panel, faint: black outline with its corners cut, a light edge top left and a dark one bottom right
    private static void panel(DrawContext context, int x, int y, int w, int h) {
        context.fill(x + 1, y, x + w - 1, y + 1, OUTLINE);
        context.fill(x + 1, y + h - 1, x + w - 1, y + h, OUTLINE);
        context.fill(x, y + 1, x + 1, y + h - 1, OUTLINE);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, OUTLINE);
        context.fill(x + 1, y + 1, x + w - 2, y + 2, LIGHT);
        context.fill(x + 1, y + 2, x + 2, y + h - 2, LIGHT);
        context.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, SHADOW);
        context.fill(x + w - 2, y + 1, x + w - 1, y + h - 2, SHADOW);
        context.fill(x + 2, y + 2, x + w - 2, y + h - 2, FACE);
    }
}
