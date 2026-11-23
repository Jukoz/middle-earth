package net.sevenstars.middleearth.client.wheel;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.network.packets.client2server.PacketActionWheelChoose;
import net.sevenstars.middleearth.wheel.WheelNode;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The action wheel. Options sit on a circle starting at the top; the cursor's direction from the centre picks one.
 * Opened by holding the wheel key, letting go picks the hovered option (resting on a further wheel opens it);
 * otherwise it works by clicking. The centre goes back a level, or cancels at the top. Above the wheel is what to do,
 * below it the hovered option's name.
 */
@Environment(EnvType.CLIENT)
public class ActionWheelScreen extends Screen {
    private static final int RADIUS = 52, BOX = 11, DEAD_ZONE = 16, DWELL_TICKS = 8;
    private static final int GOLD = 0xFFE8C468, GREY = 0xFF8A8A8A, WHITE = 0xFFFFFFFF;
    private static final Text BACK = Text.translatable("wheel.middle-earth.back");

    private final WheelTarget target;
    private final List<WheelNode> levels = new ArrayList<>();
    private boolean holding;
    private int hovered = -1;
    private int hoverTicks;

    private ActionWheelScreen(WheelTarget target, WheelNode root, boolean holding) {
        super(root.title());
        this.target = target;
        this.levels.add(root);
        this.holding = holding;
    }

    public static void open(WheelTarget target, WheelNode root, boolean byKey) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null || root.children().isEmpty()) {
            return;
        }
        client.setScreen(new ActionWheelScreen(target, root, byKey && ActionWheelClient.keyDown(client)));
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
        context.fill(0, 0, width, height, 0x50000000);
    }

    @Override
    public void tick() {
        if (holding && !ActionWheelClient.keyDown(client)) {
            holding = false;
            pick(hovered, true);
            return;
        }
        WheelNode option = hoveredOption();
        if (holding && option != null && option.isBranch() && option.enabled() && ++hoverTicks >= DWELL_TICKS) {
            enter(option);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2, cy = height / 2;
        updateHover(mouseX - cx, mouseY - cy);
        List<WheelNode> options = level().children();
        for (int i = 0; i < options.size(); i++) {
            WheelNode option = options.get(i);
            int x = cx + Math.round(MathHelper.cos(angle(i, options.size())) * RADIUS);
            int y = cy + Math.round(MathHelper.sin(angle(i, options.size())) * RADIUS);
            context.fill(x - BOX, y - BOX, x + BOX, y + BOX, i == hovered ? 0xC0302818 : 0xA0101010);
            context.drawStrokedRectangle(x - BOX, y - BOX, BOX * 2, BOX * 2, i == hovered ? (option.enabled() ? GOLD : GREY) : 0xFF404040);
            if (option.icon().isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, option.label(), x, y - 4, option.enabled() ? WHITE : GREY);
            } else {
                context.drawItem(option.icon(), x - 8, y - 8);
                if (!option.enabled()) {
                    context.fill(x - 8, y - 8, x + 8, y + 8, 0xB0282828);
                }
            }
            if (option.isBranch()) {
                context.drawText(textRenderer, "▸", x + BOX - 6, y + BOX - 9, option.enabled() ? GOLD : GREY, true);
            }
        }
        boolean centre = hovered == -1 && levels.size() > 1;
        context.fill(cx - 6, cy - 6, cx + 6, cy + 6, centre ? 0xC0302818 : 0x80101010);
        context.drawCenteredTextWithShadow(textRenderer, level().title(), cx, cy - RADIUS - BOX - 16, WHITE);
        WheelNode option = hoveredOption();
        if (option != null) {
            context.drawCenteredTextWithShadow(textRenderer, option.label(), cx, cy + RADIUS + BOX + 8, option.enabled() ? WHITE : GREY);
        } else if (centre) {
            context.drawCenteredTextWithShadow(textRenderer, BACK, cx, cy + RADIUS + BOX + 8, WHITE);
        }
    }

    private static float angle(int index, int count) {
        return (float) (-Math.PI / 2 + index * 2 * Math.PI / count);
    }

    private void updateHover(int dx, int dy) {
        int before = hovered;
        int count = level().children().size();
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE || count == 0) {
            hovered = -1;
        } else {
            double turn = Math.atan2(dy, dx) + Math.PI / 2;
            hovered = Math.floorMod((int) Math.round(turn / (2 * Math.PI) * count), count);
        }
        if (hovered != before) {
            hoverTicks = 0;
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
            holding = false;
            pick(hovered, false);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (!holding && ActionWheelClient.wheelKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    /** Letting the key go on nothing at the top level closes the wheel; a click there does nothing. */
    private void pick(int index, boolean released) {
        WheelNode option = index >= 0 && index < level().children().size() ? level().children().get(index) : null;
        if (option == null) {
            if (levels.size() > 1) {
                back();
            } else if (released) {
                close();
            }
            return;
        }
        if (!option.enabled()) {
            return;
        }
        if (option.isBranch()) {
            enter(option);
            return;
        }
        List<String> path = new ArrayList<>();
        for (int i = 1; i < levels.size(); i++) {
            path.add(levels.get(i).id());
        }
        path.add(option.id());
        ClientPlayNetworking.send(new PacketActionWheelChoose(target, path));
        close();
    }

    private void enter(WheelNode option) {
        levels.add(option);
        recentre();
        client.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.2F));
    }

    /** A new level starts with the cursor back in the middle, so nothing is picked by the move that opened it. */
    private void recentre() {
        hovered = -1;
        hoverTicks = 0;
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
}
