package net.sevenstars.middleearth.client.clouds;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntry;
import net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility;
import net.minecraft.client.gui.hud.debug.DebugHudLines;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.common.weather.ShireCalendar;
import net.sevenstars.middleearth.mixin.perf.settings.DebugHudEntriesInvoker;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

// F3: the Shire Reckoning date and the climate where the player stands (annual mean, today's seasonal offset, the
// coldest month and the air now)
public final class CalendarDebugEntry implements DebugHudEntry {
    private static final Identifier ID = MiddleEarth.id("shire_calendar");
    private static boolean registered;

    static void register() {
        if (registered) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.debugHudEntryList == null) return;
        registered = true;
        DebugHudEntriesInvoker.middleearth$register(ID, new CalendarDebugEntry());
        client.debugHudEntryList.setEntryVisibility(ID, DebugHudEntryVisibility.IN_OVERLAY);
    }

    @Override
    public void render(DebugHudLines out, @Nullable World world, @Nullable WorldChunk clientChunk, @Nullable WorldChunk chunk) {
        PlayerEntity p = MinecraftClient.getInstance().player;
        if (world == null || p == null) return;
        long tod = world.getTimeOfDay();
        out.addLine("ME date: " + ShireCalendar.date(Math.floorDiv(tod, 24000L)).text());
        out.addLine(String.format(Locale.ROOT, "ME climate: mean %.1f°C, season %+.1f, coldest month %.1f, air %.1f",
                Climate.mean(p.getX(), p.getY(), p.getZ()), Climate.seasonal(p.getX(), p.getZ(), tod),
                Climate.coldestMonth(p.getX(), p.getY(), p.getZ()), Climate.air(p.getX(), p.getY(), p.getZ(), world.getTime(), tod)));
    }

    @Override
    public boolean canShow(boolean reducedDebugInfo) {
        return !reducedDebugInfo;
    }
}
