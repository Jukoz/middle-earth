package net.sevenstars.middleearth.client.settings;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** "Middle-earth: Advanced…": every lever by group, built from vanilla's option list like the Video Settings page. */
@Environment(EnvType.CLIENT)
public class MeAdvancedOptionsScreen extends GameOptionsScreen {
    private static final String[] GROUPS = {"farView", "sky", "lighting", "weather", "effects", "trees", "chunks", "entities"};

    public MeAdvancedOptionsScreen(Screen parent, GameOptions options) {
        super(parent, options, MeOptions.key("advanced.title"));
    }

    @Override
    protected void addOptions() {
        if (body == null) return;
        body.addHeader(MeOptions.key("group.preset"));
        body.addAll(MeOptions.PRESET, MeOptions.TARGET_FPS);
        body.addAll(MeOptions.VANILLA_VISUALS);
        ButtonWidget redetect = ButtonWidget.builder(MeOptions.key("redetect"), b -> {
            FrameGovernor.redetect();
            clearAndInit();
        }).tooltip(Tooltip.of(MeOptions.key("redetect.tip").append("\n\n").append(hardwareText()))).build();
        body.addWidgetEntry(redetect, null);
        for (String group : GROUPS) {
            body.addHeader(MeOptions.key("group." + group));
            List<SimpleOption<?>> options = new ArrayList<>();
            for (MeOptions.Lever lever : MeOptions.levers()) if (lever.group.equals(group)) options.add(lever.option);
            if (group.equals("sky")) options.add(MeOptions.SKY_WITH_SHADERS);
            if (group.equals("lighting")) {
                options.add(MeOptions.COLOURED_LIGHT);
                options.add(MeOptions.LIGHT_SHADOWS_HELD);
                options.add(MeOptions.LIGHT_SHADOWS_PLACED);
                options.add(MeOptions.LIGHT_SHADOWS_OTHERS);
            }
            if (group.equals("effects")) options.add(MeOptions.FOG_DISTANCE);
            if (group.equals("entities")) {
                options.add(MeOptions.NPC_SPRITES);
                options.add(MeOptions.ENTITY_CULLING);
            }
            body.addAll(options.toArray(SimpleOption[]::new));
        }
        body.addHeader(MeOptions.key("group.engine"));
        body.addAll(MeOptions.ENGINE_MESH, MeOptions.ENGINE_POOL, MeOptions.ENGINE_ARENA, MeOptions.ENGINE_MULTIDRAW, MeOptions.ENGINE_MESHER, MeOptions.ENGINE_COMPACT, MeOptions.ENGINE_HIZ, MeOptions.ENGINE_LIGHT, MeOptions.THREAD_AUTO, MeOptions.MEMORY_ADAPTIVE);
        body.addHeader(MeOptions.key("group.debug"));
        body.addAll(MeOptions.GPU_TIMINGS, MeOptions.GC_NOTICE, MeOptions.HARDWARE_POPUP);
    }

    private static Text hardwareText() {
        String vram = HardwareProfile.vramMb < 0 ? "?" : HardwareProfile.vramMb / 1024 + " GB";
        String ram = HardwareProfile.ramMb < 0 ? "?" : Math.round(HardwareProfile.ramMb / 1024.0) + " GB";
        return MeOptions.key("hardware").append("\n").append(Text.literal(HardwareProfile.gpu + " (" + vram + ")\n"
                + HardwareProfile.threads + " threads, " + ram + ", heap " + HardwareProfile.heapMb / 1024.0 + " GB\n"))
                .append(MeOptions.key("hardware.tier")).append(" ").append(MeOptions.key("preset." + MeOptions.autoPreset().name().toLowerCase(java.util.Locale.ROOT)));
    }
}
