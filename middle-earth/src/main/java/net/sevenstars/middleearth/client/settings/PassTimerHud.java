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
        if (net.sevenstars.middleearth.client.render.SectionDraws.active())
            lines.addLine("ME terrain draws: " + net.sevenstars.middleearth.client.render.SectionDraws.callsLastFrame() + " calls for " + net.sevenstars.middleearth.client.render.SectionDraws.sectionsLastFrame() + " section layers");
        String meshing = net.sevenstars.middleearth.client.render.FastMesherStats.line();
        if (meshing != null) lines.addLine(meshing);
        String compact = net.sevenstars.middleearth.client.render.CompactTerrain.line();
        if (compact != null) lines.addLine(compact);
        String lightRows = net.sevenstars.middleearth.client.render.RegionLightTable.line();
        if (lightRows != null) lines.addLine(lightRows);
        String occlusion = net.sevenstars.middleearth.client.render.HiZ.line();
        if (occlusion != null) lines.addLine(occlusion);
        String leafDepth = net.sevenstars.middleearth.client.render.LeafDepth.line();
        if (leafDepth != null) lines.addLine(leafDepth);
        String rebuilds = net.sevenstars.middleearth.client.render.RebuildBudget.line();
        if (rebuilds != null) lines.addLine(rebuilds);
        if (!net.sevenstars.middleearth.client.render.SectionDraws.drawOrder()) lines.addLine("ME draw order: off");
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
