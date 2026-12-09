package net.sevenstars.middleearth.features.world.fellowship.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipSyncPayload.Entry;
import net.sevenstars.middleearth.features.world.fellowship.Fellowships;

/**
 * The fellowship screen (O key): one row per member with leader crown, health and distance (or the offline countdown),
 * leader buttons to hand over leadership or remove, an invite box, and leave, disband and chat toggle. Every button runs
 * the matching /fellowship command, and the screen rebuilds whenever a sync arrives.
 */
@Environment(EnvType.CLIENT)
public class FellowshipScreen extends Screen {
    private static final int WIDTH = 260, ROW = 22, BAR_WIDTH = 50;
    private TextFieldWidget inviteName;
    private String typed = "";
    private int left, top;

    public FellowshipScreen() {
        super(Text.translatable(Fellowships.KEY + "screen.title"));
    }

    /** Called when a sync arrives while open. */
    public void refresh() {
        clearAndInit();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        int rows = Math.max(ClientFellowship.members().size(), 1);
        top = Math.max(10, (height - (rows * ROW + 90)) / 2);
        boolean leader = ClientFellowship.amLeader();
        int y = top + 20;
        for (Entry entry : ClientFellowship.members()) {
            if (leader && !isMe(entry)) {
                String name = entry.name();
                addDrawableChild(ButtonWidget.builder(Text.translatable(Fellowships.KEY + "screen.make_leader"),
                        b -> command("fellowship leader " + name)).dimensions(left + WIDTH - 110, y, 54, 18).build());
                addDrawableChild(ButtonWidget.builder(Text.translatable(Fellowships.KEY + "screen.remove"),
                        b -> command("fellowship remove " + name)).dimensions(left + WIDTH - 54, y, 54, 18).build());
            }
            y += ROW;
        }
        if (!ClientFellowship.active())
            y += ROW;
        y += 6;

        boolean canInvite = !ClientFellowship.active() || leader && ClientFellowship.members().size() < FellowshipBook.MAX_MEMBERS;
        inviteName = new TextFieldWidget(textRenderer, left, y, WIDTH - 84, 18, Text.translatable(Fellowships.KEY + "screen.invite_name"));
        inviteName.setMaxLength(16);
        inviteName.setText(typed);
        inviteName.setChangedListener(text -> typed = text);
        inviteName.setPlaceholder(Text.translatable(Fellowships.KEY + "screen.invite_name"));
        inviteName.active = canInvite;
        addDrawableChild(inviteName);
        ButtonWidget invite = addDrawableChild(ButtonWidget.builder(Text.translatable(Fellowships.KEY + "screen.invite"), b -> {
            String name = typed.trim();
            if (!name.isEmpty()) {
                command("fellowship invite " + name);
                typed = "";
                inviteName.setText("");
            }
        }).dimensions(left + WIDTH - 80, y, 80, 18).build());
        invite.active = canInvite;
        y += ROW + 4;

        if (ClientFellowship.active()) {
            int third = (WIDTH - 8) / 3;
            addDrawableChild(ButtonWidget.builder(Text.translatable(Fellowships.KEY + "screen.leave"), b -> command("fellowship leave"))
                    .dimensions(left, y, third, 18).build());
            ButtonWidget disband = addDrawableChild(ButtonWidget.builder(Text.translatable(Fellowships.KEY + "screen.disband"),
                    b -> command("fellowship disband")).dimensions(left + third + 4, y, third, 18).build());
            disband.active = leader;
            addDrawableChild(ButtonWidget.builder(Text.translatable(Fellowships.KEY + (ClientFellowship.chatOn() ? "screen.chat_on" : "screen.chat_off")),
                    b -> command("fellowship chat")).dimensions(left + 2 * (third + 4), y, third, 18).build());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int count = ClientFellowship.members().size();
        Text title = ClientFellowship.active()
                ? Text.translatable(Fellowships.KEY + "screen.title_count", count, FellowshipBook.MAX_MEMBERS)
                : getTitle();
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top, 0xFFFFFFFF);
        int y = top + 20;
        if (!ClientFellowship.active()) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable(Fellowships.KEY + "screen.none"), width / 2, y + 5, 0xFFA0A0A0);
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        for (Entry entry : ClientFellowship.members()) {
            String name = (entry.id().equals(ClientFellowship.leader()) ? "♛ " : "") + entry.name();
            context.drawTextWithShadow(textRenderer, name, left, y + 5, entry.online() ? 0xFFFFFFFF : 0xFF909090);
            int barX = left + 92;
            if (entry.online()) {
                float[] health = FellowshipHud.health(client, entry);
                int filled = health[1] <= 0 ? 0 : Math.round(BAR_WIDTH * Math.min(1, health[0] / health[1]));
                context.fill(barX, y + 7, barX + BAR_WIDTH, y + 10, 0xC0202020);
                context.fill(barX, y + 7, barX + filled, y + 10, 0xFFD03030);
            }
            if (!isMe(entry))
                context.drawTextWithShadow(textRenderer, where(client, entry), barX + BAR_WIDTH + 4, y + 5, 0xFFA0A0A0);
            y += ROW;
        }
    }

    private static Text where(MinecraftClient client, Entry entry) {
        if (!entry.online())
            return Text.literal(clock(entry.secondsLeft()));
        if (client.player == null || client.world == null || !client.world.getRegistryKey().getValue().equals(entry.world()))
            return Text.translatable(Fellowships.KEY + "screen.elsewhere");
        PlayerEntity loaded = client.world.getPlayerByUuid(entry.id());
        double dx = (loaded != null ? loaded.getX() : entry.x()) - client.player.getX();
        double dz = (loaded != null ? loaded.getZ() : entry.z()) - client.player.getZ();
        return Text.translatable(Fellowships.KEY + "screen.distance", (int) Math.sqrt(dx * dx + dz * dz));
    }

    static String clock(int seconds) {
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }

    private static boolean isMe(Entry entry) {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && client.player.getUuid().equals(entry.id());
    }

    private static void command(String command) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null)
            client.player.networkHandler.sendChatCommand(command);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
