package net.sevenstars.middleearth.client.wheel;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.network.packets.client2server.PacketActionWheelChoose;
import net.sevenstars.middleearth.wheel.WheelNode;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The action wheel. Its shape follows the number of options: a tall diamond with the options at its top and bottom
 * points for two, otherwise a regular polygon (triangle to octagon) with an option on each face, the first on top.
 * The cursor's direction from the centre picks one, marked by a blue pointer outside its face and a blue tint over its
 * slice. The shape is drawn like an ME gui panel; the cursor moving out past the pointers closes the wheel.
 * <p>
 * The wheel key opens it and pressing it again closes it. Left click picks, right click or the centre goes back a
 * level. The player can keep walking; taking damage or walking a couple of blocks off or out of reach closes it.
 * Shapes are drawn in real pixels, sized in gui units, so they stay smooth at every gui scale, and the whole wheel
 * shrinks when the window is too small for it.
 */
@Environment(EnvType.CLIENT)
public class ActionWheelScreen extends Screen {
    // sizes in gui units; an option sits ITEM_REACH of the way out to its face but at least MIN_ITEM_DISTANCE from the
    // centre, ITEM_INSET inside the face and ITEM_SPACING from its neighbours
    private static final float ITEM_REACH = 0.6F, ITEM_INSET = 10, MIN_ITEM_DISTANCE = 22, ITEM_SPACING = 20, DIAMOND_WIDTH = 0.55F;
    // several icons on one option sit ICON_STEP apart along its face, overlapping a little
    private static final float ICON_STEP = 12;
    private static final float POINTER_GAP = 3, POINTER_HEIGHT = 6, RIM_GAP = 6, DEAD_ZONE = 12;
    /** Corner distance shared by every shape: the least that gives the tightest shape (the triangle) room. */
    private static final float CORNER = smallestCorner();
    private static final int TEXT_ROOM = 14;
    private static final double MAX_WALK = 2.0;
    // colours from ME's own gui widgets: the grey panel and its bevel, the blue of a highlighted button
    private static final int PANEL = 0xD9C6C6C6, PANEL_SOLID = 0xFFC6C6C6, LIGHT = 0xFFFFFFFF, SHADOW = 0xFF555555;
    private static final int OUTLINE = 0xFF000000, SLOT = 0xFF8B8B8B, WASH = 0xA08B8B8B, LABEL = 0xFF404040;
    private static final int BLUE = 0xFF8892C9, BLUE_LIGHT = 0xFFAFB6DA, BLUE_OUTLINE = 0xFF00073E, BLUE_SLICE = 0xA08892C9;
    private static final int TEXT = 0xFFFFFFFF, TEXT_MUTED = 0xFFA0A0A0;
    private static final float BEVEL = 2, STUD = 5;
    private static final Text BACK = Text.translatable("wheel.middle-earth.back");

    private final WheelTarget target;
    private final List<WheelNode> levels = new ArrayList<>();
    private int lastHurtTime;
    private Vec3d openedAt;
    private boolean keyReleased;
    private int hovered = -1;
    private int mouseX, mouseY;
    private Shape shape;

    private ActionWheelScreen(WheelTarget target, WheelNode root) {
        super(root.title());
        this.target = target;
        this.levels.add(root);
    }

    public static void open(WheelTarget target, WheelNode root) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof ActionWheelScreen open && open.target.equals(target)) {
            open.refresh(root);
            return;
        }
        if (client.player == null || client.currentScreen != null || root.children().isEmpty()) {
            return;
        }
        ActionWheelScreen screen = new ActionWheelScreen(target, root);
        screen.lastHurtTime = client.player.hurtTime;
        screen.openedAt = client.player.getEntityPos();
        client.setScreen(screen);
    }

    /** The wheel sent again after a stay pick: the same levels, by id, as far as they still exist. */
    private void refresh(WheelNode root) {
        if (root.children().isEmpty()) {
            close();
            return;
        }
        List<WheelNode> fresh = new ArrayList<>();
        fresh.add(root);
        for (int i = 1; i < levels.size(); i++) {
            WheelNode next = fresh.getLast().child(levels.get(i).id());
            if (next == null || !next.isBranch()) {
                break;
            }
            fresh.add(next);
        }
        levels.clear();
        levels.addAll(fresh);
    }

    private WheelNode level() {
        return levels.getLast();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void tick() {
        if (!keyReleased && !ActionWheelClient.keyDown(client)) {
            keyReleased = true;
        }
        ClientPlayerEntity player = client.player;
        // hurtTime jumps back up on every hit, so a rise means fresh damage
        boolean hurt = player != null && player.hurtTime > lastHurtTime;
        boolean walkedOff = player != null && player.getEntityPos().squaredDistanceTo(openedAt) > MAX_WALK * MAX_WALK;
        if (player == null || hurt || walkedOff || !inReach(player) || outsideRim()) {
            close();
            return;
        }
        lastHurtTime = player.hurtTime;
        passMovementKeys();
    }

    private boolean outsideRim() {
        if (shape == null) {
            return false;
        }
        float dx = mouseX - width / 2f, dy = mouseY - height / 2f;
        return dx * dx + dy * dy > shape.rim * shape.rim;
    }

    private boolean inReach(ClientPlayerEntity player) {
        if (target.isBlock()) {
            return player.canInteractWithBlockAt(target.pos(), 0.0);
        }
        if (target.isEntity()) {
            Entity entity = player.getEntityWorld().getEntityById(target.entityId());
            return entity != null && entity.isAlive() && player.canInteractWithEntity(entity, 0.0);
        }
        return true;
    }

    // a screen normally swallows the keyboard, so the movement keys are read straight from it
    private void passMovementKeys() {
        GameOptions options = client.options;
        for (KeyBinding key : new KeyBinding[]{options.forwardKey, options.backKey, options.leftKey, options.rightKey, options.jumpKey}) {
            key.setPressed(ActionWheelClient.keyDown(client, key));
        }
        // toggled sneak/sprint flip on every press, so they keep the state they had
        if (!options.getSneakToggled().getValue()) {
            options.sneakKey.setPressed(ActionWheelClient.keyDown(client, options.sneakKey));
        }
        if (!options.getSprintToggled().getValue()) {
            options.sprintKey.setPressed(ActionWheelClient.keyDown(client, options.sprintKey));
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        List<WheelNode> options = level().children();
        float cx = width / 2f, cy = height / 2f;
        shape = Shape.of(options.size(), Math.min(width, height - 2 * TEXT_ROOM) / 2f - 2);
        updateHover(mouseX - cx, mouseY - cy);

        int scale = client.getWindow().getScaleFactor();
        int step = Math.max(1, scale / 2);
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1f / scale, 1f / scale);
        // an ME panel: black outline, white bevel top left and dark bottom right, translucent grey face
        float line = scale, bevel = BEVEL * shape.size * scale;
        float[][] bevelOuter = shape.body(cx, cy, scale, line), face = shape.body(cx, cy, scale, line + bevel);
        Raster.ring(context, shape.body(cx, cy, scale, 0), bevelOuter, OUTLINE, step);
        Raster.bevel(context, bevelOuter, face, LIGHT, SHADOW);
        Raster.fill(context, face, PANEL, step);
        WheelNode hoveredOption = hoveredOption();
        if (hoveredOption != null) {
            boolean enabled = hoveredOption.enabled();
            if (enabled) {
                Raster.fill(context, shape.slice(hovered, face, cx * scale, cy * scale), BLUE_SLICE, step);
            }
            float[][] pointer = shape.pointer(hovered, cx, cy, scale);
            Raster.fill(context, pointer, enabled ? BLUE_OUTLINE : OUTLINE, step);
            Raster.fill(context, Raster.inset(pointer, line), enabled ? BLUE : SLOT, step);
        }
        boolean centre = hovered == -1 && levels.size() > 1;
        if (levels.size() > 1) {
            float stud = STUD * shape.size;
            float[][] studEdge = Shape.circle(cx, cy, stud, scale, line);
            float[][] studFace = Shape.circle(cx, cy, stud, scale, line + bevel * 0.75F);
            Raster.ring(context, Shape.circle(cx, cy, stud, scale, 0), studEdge, centre ? BLUE_OUTLINE : OUTLINE, step);
            Raster.bevel(context, studEdge, studFace, centre ? BLUE_LIGHT : LIGHT, SHADOW);
            Raster.fill(context, studFace, centre ? BLUE : PANEL_SOLID, step);
        }
        context.getMatrices().popMatrix();

        for (int i = 0; i < options.size(); i++) {
            WheelNode option = options.get(i);
            int x = Math.round(cx + shape.itemX[i]), y = Math.round(cy + shape.itemY[i]);
            if (option.sprite() != null) {
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, option.sprite(), x - 12, y - 12, 24, 24); // wheel sprites are 24x24
            } else if (option.icons().isEmpty()) {
                context.drawText(textRenderer, option.label(), x - textRenderer.getWidth(option.label()) / 2, y - 4, LABEL, false);
            } else {
                float[][] spots = shape.iconSpots(i, option.icons().size());
                for (int k = 0; k < spots.length; k++) {
                    context.drawItem(option.icons().get(k), Math.round(cx + spots[k][0]) - 8, Math.round(cy + spots[k][1]) - 8);
                }
            }
        }
        // options that can't be picked: their whole slice of the plate is washed over, icon and all
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1f / scale, 1f / scale);
        for (int i = 0; i < options.size(); i++) {
            if (!options.get(i).enabled()) {
                Raster.fill(context, shape.slice(i, face, cx * scale, cy * scale), WASH, step);
            }
        }
        context.getMatrices().popMatrix();
        int top = Math.round(cy - shape.rim) - 12, bottom = Math.round(cy + shape.rim) + 4;
        context.drawCenteredTextWithShadow(textRenderer, level().title(), Math.round(cx), top, TEXT);
        if (hoveredOption != null) {
            context.drawCenteredTextWithShadow(textRenderer, hoveredOption.label(), Math.round(cx), bottom, hoveredOption.enabled() ? TEXT : TEXT_MUTED);
        } else if (centre) {
            context.drawCenteredTextWithShadow(textRenderer, BACK, Math.round(cx), bottom, TEXT);
        }
    }

    private static float smallestCorner() {
        float corner = 0;
        for (int sides = 3; sides <= WheelNode.MAX_OPTIONS; sides++) {
            double half = Math.PI / sides;
            float centreRoom = (MIN_ITEM_DISTANCE + ITEM_INSET) / (float) Math.cos(half);
            float spacing = ITEM_SPACING / (2 * (float) Math.sin(half));
            float spacingRoom = Math.max(spacing / ITEM_REACH, spacing + ITEM_INSET) / (float) Math.cos(half);
            corner = Math.max(corner, Math.max(centreRoom, spacingRoom));
        }
        return (float) Math.ceil(corner);
    }

    private void updateHover(float dx, float dy) {
        int count = level().children().size();
        float dead = DEAD_ZONE * shape.size;
        if (dx * dx + dy * dy < dead * dead || count == 0) {
            hovered = -1;
        } else {
            double turn = Math.atan2(dy, dx) + Math.PI / 2;
            hovered = Math.floorMod((int) Math.round(turn / (2 * Math.PI) * count), count);
        }
    }

    private WheelNode hoveredOption() {
        return hovered >= 0 && hovered < level().children().size() ? level().children().get(hovered) : null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            back();
        } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            pick();
        }
        return true;
    }

    // the press that opened the wheel is still held and repeating, so only a fresh press closes it
    @Override
    public boolean keyPressed(KeyInput input) {
        if (ActionWheelClient.wheelKey.matchesKey(input)) {
            if (keyReleased) {
                close();
            }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        ActionWheelClient.waitForRelease();
        super.close();
    }

    private void pick() {
        WheelNode option = hoveredOption();
        if (option == null) {
            if (levels.size() > 1) {
                back();
            }
            return;
        }
        if (!option.enabled()) {
            return;
        }
        if (option.isBranch()) {
            levels.add(option);
            recentre();
            client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.2F));
            return;
        }
        List<String> path = new ArrayList<>();
        for (int i = 1; i < levels.size(); i++) {
            path.add(levels.get(i).id());
        }
        path.add(option.id());
        ClientPlayNetworking.send(new PacketActionWheelChoose(target, path));
        if (option.stay()) {
            client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.4F));
            return;
        }
        close();
    }

    /** A new level starts with the cursor back in the middle, so the click that opened it picks nothing there. */
    private void recentre() {
        hovered = -1;
        InputUtil.setCursorParameters(client.getWindow(), InputUtil.GLFW_CURSOR_NORMAL,
            client.getWindow().getWidth() / 2.0, client.getWindow().getHeight() / 2.0);
    }

    private void back() {
        if (levels.size() > 1) {
            levels.removeLast();
            recentre();
        } else {
            close();
        }
    }

    /**
     * One level's layout in gui units around the centre, already shrunk by {@code size} to fit the window. Every shape
     * has its corners at CORNER, so the edge circle is the same for all. Option i sits at angle -90° + i·360°/n.
     */
    private record Shape(float[] cornerX, float[] cornerY, float[] itemX, float[] itemY, float[][] pointers,
                         float rim, float size) {
        static Shape of(int count, float room) {
            Shape full = build(count, 1);
            return full.rim <= room ? full : build(count, Math.max(0.4F, room / full.rim));
        }

        private static Shape build(int count, float size) {
            float gap = POINTER_GAP * size, tall = POINTER_HEIGHT * size;
            float[] cx, cy;
            float[] ix = new float[count], iy = new float[count];
            float[][] pointers = new float[count][];
            float corner = CORNER * size;
            if (count <= 2) {
                float h = corner, w = corner * DIAMOND_WIDTH;
                cx = new float[]{0, w, 0, -w};
                cy = new float[]{-h, 0, h, 0};
                for (int i = 0; i < count; i++) {
                    float sign = i == 0 ? -1 : 1;
                    iy[i] = sign * Math.max(MIN_ITEM_DISTANCE * size, h * 0.45F);
                    pointers[i] = new float[]{-w * 0.35F, sign * (h + gap), w * 0.35F, sign * (h + gap), 0, sign * (h + gap + tall)};
                }
            } else {
                double half = Math.PI / count;
                float apothem = corner * (float) Math.cos(half);
                float halfBase = corner * (float) Math.sin(half) * 0.6F;
                cx = new float[count];
                cy = new float[count];
                for (int i = 0; i < count; i++) {
                    double face = -Math.PI / 2 + i * 2 * half;
                    double edge = face + half;
                    cx[i] = corner * (float) Math.cos(edge);
                    cy[i] = corner * (float) Math.sin(edge);
                    float nx = (float) Math.cos(face), ny = (float) Math.sin(face);
                    float reach = Math.min(Math.max(apothem * ITEM_REACH, MIN_ITEM_DISTANCE * size), apothem - ITEM_INSET * size);
                    ix[i] = nx * reach;
                    iy[i] = ny * reach;
                    float bx = nx * (apothem + gap), by = ny * (apothem + gap);
                    pointers[i] = new float[]{bx - ny * halfBase, by + nx * halfBase, bx + ny * halfBase, by - nx * halfBase,
                        nx * (apothem + gap + tall), ny * (apothem + gap + tall)};
                }
            }
            // the diamond's pointer, past a corner, reaches furthest
            return new Shape(cx, cy, ix, iy, pointers, corner + gap + tall + RIM_GAP * size, size);
        }

        /** The body's corners in real pixels, moved in by {@code inset} pixels (for the edge line's inner side). */
        /**
         * Centres for an option's icons, spread along its face. When a 16x16 icon box would cross the plate's edge
         * (a wide pair near a slanted face), the whole row is drawn in toward the middle until every box fits.
         */
        float[][] iconSpots(int option, int icons) {
            float x = itemX[option], y = itemY[option];
            float length = (float) Math.sqrt(x * x + y * y);
            float tx = length == 0 ? 1 : -y / length, ty = length == 0 ? 0 : x / length;
            float[][] spots = new float[icons][2];
            for (float reach = 1; reach >= 0; reach -= 0.05F) {
                boolean fits = true;
                for (int k = 0; k < icons; k++) {
                    float along = (k - (icons - 1) / 2F) * ICON_STEP;
                    spots[k][0] = x * reach + tx * along;
                    spots[k][1] = y * reach + ty * along;
                    fits &= boxInside(spots[k][0], spots[k][1], 8 + (BEVEL + 4) * size);
                }
                if (fits) {
                    break;
                }
            }
            return spots;
        }

        // (x, y) is at least r inside every edge, so an icon gets the same room from a slanted face as from a flat one
        private boolean boxInside(float x, float y, float r) {
            for (int e = 0; e < cornerX.length; e++) {
                float ax = cornerX[e], ay = cornerY[e];
                float ex = cornerX[(e + 1) % cornerX.length] - ax, ey = cornerY[(e + 1) % cornerX.length] - ay;
                float length = (float) Math.sqrt(ex * ex + ey * ey);
                float inward = Math.signum(ex * -ay - ey * -ax);
                if (inward * (ex * (y - ay) - ey * (x - ax)) / length < r) {
                    return false;
                }
            }
            return true;
        }

        float[][] body(float centreX, float centreY, int scale, float inset) {
            return Raster.inset(toPixels(cornerX, cornerY, centreX, centreY, scale), inset);
        }

        /** Option {@code index}'s slice of {@code face} (real pixels): the diamond's half, else centre to its face. */
        float[][] slice(int index, float[][] face, float centreX, float centreY) {
            float[] xs = face[0], ys = face[1];
            if (pointers.length <= 2) {
                int tip = index == 0 ? 0 : 2;
                return new float[][]{{xs[3], xs[tip], xs[1]}, {ys[3], ys[tip], ys[1]}};
            }
            int before = (index + xs.length - 1) % xs.length;
            return new float[][]{{centreX, xs[before], xs[index]}, {centreY, ys[before], ys[index]}};
        }

        float[][] pointer(int index, float centreX, float centreY, int scale) {
            float[] p = pointers[index];
            return toPixels(new float[]{p[0], p[2], p[4]}, new float[]{p[1], p[3], p[5]}, centreX, centreY, scale);
        }

        static float[][] circle(float centreX, float centreY, float radius, int scale, float inset) {
            int sides = 96;
            float[] xs = new float[sides], ys = new float[sides];
            for (int i = 0; i < sides; i++) {
                double a = i * 2 * Math.PI / sides;
                xs[i] = radius * (float) Math.cos(a);
                ys[i] = radius * (float) Math.sin(a);
            }
            return Raster.inset(toPixels(xs, ys, centreX, centreY, scale), inset);
        }

        private static float[][] toPixels(float[] xs, float[] ys, float centreX, float centreY, int scale) {
            float[] px = new float[xs.length], py = new float[ys.length];
            for (int i = 0; i < xs.length; i++) {
                px[i] = (centreX + xs[i]) * scale;
                py[i] = (centreY + ys[i]) * scale;
            }
            return new float[][]{px, py};
        }
    }

    /** Convex polygons filled as rows of rectangles, {@code step} pixels tall. */
    private static final class Raster {
        static void fill(DrawContext context, float[][] poly, int colour, int step) {
            float[] ys = poly[1];
            for (int y = (int) Math.floor(min(ys)); y < Math.ceil(max(ys)); y += step) {
                float[] span = span(poly, y + step / 2f);
                if (span != null) {
                    context.fill(Math.round(span[0]), y, Math.round(span[1]), y + step, colour);
                }
            }
        }

        /** The band between {@code outer} and {@code inner}, which lies inside it. */
        static void ring(DrawContext context, float[][] outer, float[][] inner, int colour, int step) {
            float[] ys = outer[1];
            for (int y = (int) Math.floor(min(ys)); y < Math.ceil(max(ys)); y += step) {
                float row = y + step / 2f;
                float[] out = span(outer, row);
                if (out == null) {
                    continue;
                }
                float[] in = span(inner, row);
                if (in == null) {
                    context.fill(Math.round(out[0]), y, Math.round(out[1]), y + step, colour);
                } else {
                    context.fill(Math.round(out[0]), y, Math.round(in[0]), y + step, colour);
                    context.fill(Math.round(in[1]), y, Math.round(out[1]), y + step, colour);
                }
            }
        }

        /** The band between {@code outer} and {@code inner}, each side shaded by how much it faces the top left. */
        static void bevel(DrawContext context, float[][] outer, float[][] inner, int light, int dark) {
            float[] ox = outer[0], oy = outer[1], ix = inner[0], iy = inner[1];
            int n = ox.length;
            float mx = 0, my = 0;
            for (int i = 0; i < n; i++) {
                mx += ox[i] / n;
                my += oy[i] / n;
            }
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float nx = (ox[i] + ox[j]) / 2 - mx, ny = (oy[i] + oy[j]) / 2 - my;
                float len = (float) Math.sqrt(nx * nx + ny * ny);
                float lit = len == 0 ? 0.5F : MathHelper.clamp((1 - (nx + ny) / (len * 1.4142F)) / 2, 0, 1);
                fill(context, new float[][]{{ox[i], ox[j], ix[j], ix[i]}, {oy[i], oy[j], iy[j], iy[i]}},
                    ColorHelper.lerp(lit, dark, light), 1);
            }
        }

        // left and right edge of a convex polygon along the row at height y, or null when the row misses it
        private static float[] span(float[][] poly, float y) {
            float[] xs = poly[0], ys = poly[1];
            float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
            for (int i = 0; i < xs.length; i++) {
                int j = (i + 1) % xs.length;
                if ((ys[i] <= y && ys[j] > y) || (ys[j] <= y && ys[i] > y)) {
                    float x = xs[i] + (y - ys[i]) / (ys[j] - ys[i]) * (xs[j] - xs[i]);
                    lo = Math.min(lo, x);
                    hi = Math.max(hi, x);
                }
            }
            return lo <= hi ? new float[]{lo, hi} : null;
        }

        // every edge moved inward by d; the new corners are where neighbouring moved edges cross
        static float[][] inset(float[][] poly, float d) {
            if (d == 0) {
                return poly;
            }
            float[] xs = poly[0], ys = poly[1];
            int n = xs.length;
            float mx = 0, my = 0;
            for (int i = 0; i < n; i++) {
                mx += xs[i] / n;
                my += ys[i] / n;
            }
            float[] ox = new float[n], oy = new float[n], dx = new float[n], dy = new float[n];
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                dx[i] = xs[j] - xs[i];
                dy[i] = ys[j] - ys[i];
                float len = (float) Math.sqrt(dx[i] * dx[i] + dy[i] * dy[i]);
                float nx = -dy[i] / len, ny = dx[i] / len;
                if (nx * (mx - xs[i]) + ny * (my - ys[i]) < 0) {
                    nx = -nx;
                    ny = -ny;
                }
                ox[i] = xs[i] + nx * d;
                oy[i] = ys[i] + ny * d;
            }
            float[] rx = new float[n], ry = new float[n];
            for (int i = 0; i < n; i++) {
                int p = (i + n - 1) % n;
                float cross = dx[p] * dy[i] - dy[p] * dx[i];
                float t = ((ox[i] - ox[p]) * dy[i] - (oy[i] - oy[p]) * dx[i]) / cross;
                rx[i] = ox[p] + dx[p] * t;
                ry[i] = oy[p] + dy[p] * t;
            }
            return new float[][]{rx, ry};
        }

        private static float min(float[] values) {
            float m = Float.MAX_VALUE;
            for (float v : values) {
                m = Math.min(m, v);
            }
            return m;
        }

        private static float max(float[] values) {
            float m = -Float.MAX_VALUE;
            for (float v : values) {
                m = Math.max(m, v);
            }
            return m;
        }
    }
}
