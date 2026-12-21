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
import net.sevenstars.middleearth.mixin.perf.settings.DebugHudEntriesInvoker;
import org.jetbrains.annotations.Nullable;

/** The F3 entry for the GPU Timings setting: one line per render pass. Shown with F3 while the setting is on. */
@Environment(EnvType.CLIENT)
public final class PassTimerHud implements DebugHudEntry {
    public static final Identifier ID = Identifier.of("middle-earth", "pass_timings");
    private static boolean registered;

    @Override
    public void render(DebugHudLines lines, @Nullable World world, @Nullable WorldChunk clientChunk, @Nullable WorldChunk chunk) {
        PassTimer.lines(lines::addLine);
        GpuMemory.lines(lines::addLine);
        lines.addLine("ME entities hidden behind terrain: " + net.sevenstars.middleearth.client.render.EntityCulling.culledLastFrame());
        lines.addLine("ME NPC sprite outfits: " + net.sevenstars.middleearth.client.render.NpcSprites.bakedCount() + " (baked " + net.sevenstars.middleearth.client.render.NpcSprites.bakesTotal() + ")");
    }

    @Override
    public boolean canShow(boolean reducedDebugInfo) {
        return true;
    }

    /** Registers the entry once and matches its F3 visibility to the setting. */
    public static void sync() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.debugHudEntryList == null) return;
        if (!registered) {
            DebugHudEntriesInvoker.middleearth$register(ID, new PassTimerHud());
            registered = true;
        }
        DebugHudEntryVisibility want = MeOptions.GPU_TIMINGS.getValue() ? DebugHudEntryVisibility.IN_OVERLAY : DebugHudEntryVisibility.NEVER;
        if (client.debugHudEntryList.getVisibility(ID) != want) client.debugHudEntryList.setEntryVisibility(ID, want);
    }
}
