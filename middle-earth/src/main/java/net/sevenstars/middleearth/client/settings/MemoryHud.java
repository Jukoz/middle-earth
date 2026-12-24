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
import net.sevenstars.middleearth.perf.memory.MemoryGovernor;
import org.jspecify.annotations.Nullable;

/**
 * The memory governor as an F3 entry ("middle-earth:memory"): heap in use, held from the system, the ceiling and
 * whether it is adaptive. It can be turned on from the debug options screen; -Dmiddleearth.cpuStats=true shows it in
 * the F3 overlay from the start, next to the CPU entry.
 */
@Environment(EnvType.CLIENT)
public final class MemoryHud implements DebugHudEntry {
    private static final Identifier ID = MiddleEarth.id("memory");
    private static boolean registered;
    private static String line = "";

    /** Once a second from the frame governor: registers the entry the first time and refreshes its line. */
    static void ensure(MinecraftClient client) {
        if (!registered) {
            if (client.debugHudEntryList == null) return;
            registered = true;
            DebugHudEntriesInvoker.middleearth$register(ID, new MemoryHud());
            if (Boolean.getBoolean("middleearth.cpuStats")) client.debugHudEntryList.setEntryVisibility(ID, DebugHudEntryVisibility.IN_OVERLAY);
        }
        line = MemoryGovernor.describe();
    }

    @Override
    public void render(DebugHudLines out, @Nullable World world, @Nullable WorldChunk clientChunk, @Nullable WorldChunk chunk) {
        out.addLine(line);
    }

    @Override
    public boolean canShow(boolean reducedDebugInfo) {
        return true;
    }
}
