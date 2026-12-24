package net.sevenstars.middleearth.features.instruments.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.instruments.InstrumentItem;
import net.sevenstars.middleearth.features.instruments.InstrumentKind;
import net.sevenstars.middleearth.features.instruments.InstrumentNotePayload;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The note screen: a small panel at the bottom of the view, so the world and other players stay in sight.
 * Harp and flute show a keyboard of natural and sharp notes; the horn and drum show one button per note.
 * Number keys or clicks play a note at once for this player and send it to the server for everyone nearby.
 */
public class InstrumentScreen extends Screen {
    private static final int NATURAL_W = 18, NATURAL_H = 46, SHARP_W = 12, SHARP_H = 28;
    private static final int BUTTON_W = 46, BUTTON_H = 34, PAD = 8;
    private static final long FLASH_NANOS = 160_000_000L;
    private static final float NOTES_PER_SECOND = 16f;

    private final InstrumentKind kind;
    private final List<Key> keys = new ArrayList<>();
    private final long[] flashUntil;
    private final Set<Integer> heldKeys = new HashSet<>();
    private int panelX, panelY, panelW, panelH;
    private float tokens = NOTES_PER_SECOND;
    private long lastRefill = System.nanoTime();

    /** One clickable note on the panel. Sharps are drawn over the naturals, so they are hit-tested first. */
    private record Key(int note, int x, int y, int w, int h, boolean sharp, String label) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public InstrumentScreen(InstrumentKind kind) {
        super(Text.translatable("block." + MiddleEarth.MOD_ID + "." + blockName(kind)));
        this.kind = kind;
        this.flashUntil = new long[kind.noteCount()];
    }

    private static String blockName(InstrumentKind kind) {
        return switch (kind) {
            case SIGNAL_HORN -> "signal_horn";
            case HARP -> "elven_harp";
            case FLUTE -> "elven_flute";
            case DRUM -> "dwarven_drum";
        };
    }

    @Override
    protected void init() {
        keys.clear();
        if (kind.isChromatic()) layoutKeyboard();
        else layoutButtons();
    }

    private void layoutKeyboard() {
        List<Integer> naturals = new ArrayList<>();
        for (int n = 0; n < kind.noteCount(); n++) if (kind.isNatural(n)) naturals.add(n);
        panelW = naturals.size() * NATURAL_W + PAD * 2;
        panelH = NATURAL_H + PAD * 2 + 22;
        panelX = (width - panelW) / 2;
        panelY = height - panelH - 34;
        int top = panelY + PAD + 12;
        for (int i = 0; i < naturals.size(); i++) {
            int note = naturals.get(i);
            int x = panelX + PAD + i * NATURAL_W;
            keys.add(new Key(note, x, top, NATURAL_W, NATURAL_H, false, label(i)));
            if (note + 1 < kind.noteCount() && !kind.isNatural(note + 1)) {
                keys.add(new Key(note + 1, x + NATURAL_W - SHARP_W / 2, top, SHARP_W, SHARP_H, true, ""));
            }
        }
    }

    // naturals 0-7 are keys 1-8; the next octave repeats them with Shift, starting again from key 1
    private static String label(int natural) {
        return natural < 8 ? String.valueOf(natural + 1) : "\u21e7" + (natural - 6);
    }

    private void layoutButtons() {
        panelW = kind.noteCount() * (BUTTON_W + 4) - 4 + PAD * 2;
        panelH = BUTTON_H + PAD * 2 + 22;
        panelX = (width - panelW) / 2;
        panelY = height - panelH - 34;
        for (int n = 0; n < kind.noteCount(); n++) {
            keys.add(new Key(n, panelX + PAD + n * (BUTTON_W + 4), panelY + PAD + 12, BUTTON_W, BUTTON_H, false, String.valueOf(n + 1)));
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // no blur or dimming: players keep watching the world while they play
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        super.render(context, mouseX, mouseY, deltaTicks);
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xC0101010);
        context.drawStrokedRectangle(panelX, panelY, panelW, panelH, 0xFF8A7A5A);
        context.drawCenteredTextWithShadow(textRenderer, title, panelX + panelW / 2, panelY + 3, 0xFFE8DCC0);
        long now = System.nanoTime();
        for (Key key : keys) if (!key.sharp()) drawKey(context, key, now, mouseX, mouseY);
        for (Key key : keys) if (key.sharp()) drawKey(context, key, now, mouseX, mouseY);
        Text help = kind.isChromatic()
            ? Text.translatable("screen." + MiddleEarth.MOD_ID + ".instrument.keys_chromatic")
            : Text.translatable("screen." + MiddleEarth.MOD_ID + ".instrument.keys_fixed", kind.noteCount());
        context.drawCenteredTextWithShadow(textRenderer, help, panelX + panelW / 2, panelY + panelH - 12, 0xFFB0A890);
    }

    private void drawKey(DrawContext context, Key key, long now, int mouseX, int mouseY) {
        boolean lit = now < flashUntil[key.note()];
        boolean hover = key.contains(mouseX, mouseY) && keyAt(mouseX, mouseY) == key;
        int face;
        if (key.sharp()) face = lit ? 0xFF8C6A2C : hover ? 0xFF4A4038 : 0xFF2A2420;
        else if (kind.isChromatic()) face = lit ? 0xFFF0C860 : hover ? 0xFFFFF8E8 : 0xFFE6DCC6;
        else face = lit ? 0xFF8C6A2C : hover ? 0xFF5A4E40 : 0xFF3E352C;
        context.fill(key.x(), key.y(), key.x() + key.w(), key.y() + key.h(), face);
        context.drawStrokedRectangle(key.x(), key.y(), key.w(), key.h(), 0xFF1A1612);
        if (kind.isChromatic()) {
            if (!key.label().isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, key.label(), key.x() + key.w() / 2, key.y() + key.h() - 11, 0xFF5A4A30);
            }
        } else {
            context.drawCenteredTextWithShadow(textRenderer, key.label(), key.x() + key.w() / 2, key.y() + 5, 0xFFF0E6D0);
            Text name = Text.translatable("screen." + MiddleEarth.MOD_ID + ".instrument.note." + kind.id + "." + kind.notes.get(key.note()));
            context.drawCenteredTextWithShadow(textRenderer, name, key.x() + key.w() / 2, key.y() + 19, 0xFFC8BCA0);
        }
    }

    private Key keyAt(double mx, double my) {
        for (Key key : keys) if (key.sharp() && key.contains(mx, my)) return key;
        for (Key key : keys) if (!key.sharp() && key.contains(mx, my)) return key;
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            Key key = keyAt(click.x(), click.y());
            if (key != null) {
                play(key.note());
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int digit = digit(input.key());
        if (digit > 0) {
            // a held key repeats; only a fresh press plays
            if (heldKeys.add(input.key())) {
                int note = kind.noteForKey(digit, input.hasShift(), input.hasCtrl());
                if (note >= 0) play(note);
            }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean keyReleased(KeyInput input) {
        heldKeys.remove(input.key());
        return super.keyReleased(input);
    }

    private static int digit(int key) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9) return key - GLFW.GLFW_KEY_1 + 1;
        if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_9) return key - GLFW.GLFW_KEY_KP_1 + 1;
        return -1;
    }

    private void play(int note) {
        ClientPlayerEntity player = client == null ? null : client.player;
        if (player == null || !takeToken()) return;
        player.getEntityWorld().playSoundClient(player.getX(), player.getEyeY() - 0.2, player.getZ(),
            kind.sound(note), SoundCategory.RECORDS, 1.0f, 1.0f, false);
        ClientPlayNetworking.send(new InstrumentNotePayload(kind.ordinal(), note));
        flashUntil[note] = System.nanoTime() + FLASH_NANOS;
    }

    // mirrors the server's limit, so the player never hears a note that nobody else does
    private boolean takeToken() {
        long now = System.nanoTime();
        tokens = Math.min(NOTES_PER_SECOND, tokens + (now - lastRefill) / 1e9f * NOTES_PER_SECOND);
        lastRefill = now;
        if (tokens < 1f) return false;
        tokens -= 1f;
        return true;
    }

    @Override
    public void tick() {
        ClientPlayerEntity player = client == null ? null : client.player;
        if (player == null || !holds(player)) close();
    }

    private boolean holds(ClientPlayerEntity player) {
        for (Hand hand : Hand.values()) {
            if (player.getStackInHand(hand).getItem() instanceof InstrumentItem item && item.kind() == kind) return true;
        }
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
