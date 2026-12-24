package net.sevenstars.middleearth.client.settings;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntry;
import net.minecraft.client.gui.hud.debug.DebugHudEntryVisibility;
import net.minecraft.client.gui.hud.debug.DebugHudLines;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.mixin.perf.settings.DebugHudEntriesInvoker;
import net.sevenstars.middleearth.perf.cpu.CoreBudget;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The core budget as an F3 entry ("middle-earth:cpu"): cores handed out, pressure, and each kind of work's permits
 * against the threads it is using. It can be turned on from the debug options screen; -Dmiddleearth.cpuStats=true
 * shows it in the F3 overlay from the start.
 */
@Environment(EnvType.CLIENT)
public final class CoreBudgetHud implements DebugHudEntry {
    private static final Identifier ID = MiddleEarth.id("cpu");
    private static boolean registered;
    private static List<String> lines = List.of();

    /** Once a second from the frame governor: registers the entry the first time and refreshes its lines. */
    static void ensure(MinecraftClient client) {
        if (!CoreBudget.enabled()) return;
        if (!registered) {
            if (client.debugHudEntryList == null) return;
            registered = true;
            DebugHudEntriesInvoker.middleearth$register(ID, new CoreBudgetHud());
            if (Boolean.getBoolean("middleearth.cpuStats")) client.debugHudEntryList.setEntryVisibility(ID, DebugHudEntryVisibility.IN_OVERLAY);
        }
        lines = CoreBudget.describe();
    }

    @Override
    public void render(DebugHudLines out, @Nullable World world, @Nullable WorldChunk clientChunk, @Nullable WorldChunk chunk) {
        for (String line : lines) out.addLine(line);
    }

    @Override
    public boolean canShow(boolean reducedDebugInfo) {
        return true;
    }
}
