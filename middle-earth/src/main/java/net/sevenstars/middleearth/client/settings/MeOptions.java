package net.sevenstars.middleearth.client.settings;

import com.mojang.serialization.Codec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Middle-earth's video settings: every performance lever, the quality presets that set them, and the values the rest
 * of the client reads. Levers are stored as level indexes (0 = cheapest) in options.txt under "me_". Readers use the
 * effective getters, which apply the Target FPS governor's temporary reductions (never below the preset's floor) and
 * the -Dmiddleearth.* developer overrides.
 */
@Environment(EnvType.CLIENT)
public final class MeOptions {
    public enum Preset { AUTO, POTATO, LOW, MEDIUM, HIGH, ULTRA, CUSTOM }

    // level tables; a lever's stored value indexes its table
    static final int[] FAR_DISTANCES = {0, 4000, 8000, 16000, 24000};
    static final int[] TARGETS = {0, 30, 60, 120, -1};
    static final int[] PRECIP = {25, 50, 75, 100};
    static final float[] BUDGETS = {0.4F, 0.7F, 1F};
    static final int[] BE_DISTANCES = {16, 24, 32, 48, 64};
    static final int[] LEAF_NEAR = {1, 2, 3, 4, 6};
    static final int[] LEAF_FAR = {4, 6, 8, 10, 12};
    static final int[] LEAF_REBUILDS = {8, 16, 24};
    static final int[] LEAF_QUEUE_ROOM = {8, 12, 16};
    static final float[] FOG_SCALES = {0.5F, 0.75F, 1F, 1.5F, 2F};

    private static final List<Lever> LEVERS = new ArrayList<>();
    private static boolean applyingPreset;

    // preset columns: POTATO, LOW, MEDIUM, HIGH, ULTRA; FLOOR is the governor's lowest step on Potato
    public static final Lever FAR_DISTANCE = lever("far_distance", "farView", 1, 2, 3, 4, 4, 0, i -> i == 0 ? ScreenTexts.OFF : Text.literal(FAR_DISTANCES[i] / 1000 + "k"));
    public static final Lever FAR_DETAIL = lever("far_detail", "farView", 0, 0, 1, 2, 2, 0, MeOptions::lowMedHigh);
    public static final Lever FAR_TREES = lever("far_trees", "farView", 0, 1, 1, 2, 2, 0, i -> key("far_trees." + i));
    public static final Lever FAR_TREE_DETAIL = lever("far_tree_detail", "farView", 0, 1, 1, 2, 2, 0, MeOptions::lowMedHigh);
    public static final Lever FAR_THREADS = lever("far_threads", "farView", 0, 0, 0, 0, 0, 0, i -> i == 0 ? key("auto") : Text.literal(String.valueOf(i))).max(8).noScale();
    public static final Lever CLOUDS = lever("clouds", "sky", 1, 1, 2, 2, 3, 0, i -> key("clouds." + i));
    // cloud shadows only from High up: on mid and low machines they cost more than they show
    public static final Lever CLOUD_SHADOWS = lever("cloud_shadows", "sky", 0, 0, 0, 1, 1, 0, MeOptions::onOff);
    public static final Lever HIGH_CLOUDS = lever("high_clouds", "sky", 0, 0, 1, 1, 1, 0, MeOptions::onOff);
    public static final Lever NIGHT_SKY = lever("night_sky", "sky", 0, 0, 1, 1, 1, 0, i -> i == 0 ? key("low") : key("high"));
    public static final Lever PRECIPITATION = lever("precipitation", "weather", 1, 2, 3, 3, 3, 0, i -> Text.literal(PRECIP[i] + "%"));
    public static final Lever LIGHTNING = lever("lightning", "weather", 1, 1, 2, 2, 2, 1, i -> i == 0 ? ScreenTexts.OFF : key("lightning." + i));
    public static final Lever REGION_EFFECTS = lever("region_effects", "effects", 0, 0, 1, 2, 2, 0, MeOptions::lowMedHigh);
    public static final Lever AMBIENT_PARTICLES = lever("ambient_particles", "effects", 0, 0, 1, 2, 2, 0, MeOptions::lowMedHigh);
    public static final Lever COLOUR_BLEND = lever("colour_blend", "effects", 1, 1, 2, 2, 3, 0, i -> key("colour_blend." + i)).noScale();
    public static final Lever RIVER_FLOW = lever("river_flow", "effects", 1, 1, 2, 2, 2, 0, i -> key("river_flow." + i)).noScale();
    public static final Lever LEAF_NEAR_RING = lever("leaf_near", "trees", 1, 1, 2, 2, 3, 0, i -> Text.literal(String.valueOf(LEAF_NEAR[i])));
    public static final Lever LEAF_FAR_RING = lever("leaf_far", "trees", 0, 1, 2, 2, 4, 0, i -> Text.literal(String.valueOf(LEAF_FAR[i])));
    public static final Lever LEAF_SPEED = lever("leaf_speed", "trees", 0, 0, 1, 2, 2, 0, i -> key("leaf_speed." + i)).max(LEAF_REBUILDS.length - 1).noScale();
    public static final Lever BUILDER_THREADS = lever("builder_threads", "chunks", 0, 0, 0, 0, 0, 0, i -> i == 0 ? key("auto") : Text.literal(String.valueOf(i))).max(16).noScale().restart();
    public static final Lever CHUNK_BUDGET = lever("chunk_budget", "chunks", 0, 0, 0, 0, 0, 0, i -> i == 0 ? key("auto") : Text.literal(i + " ms")).max(8).noScale();
    public static final Lever NPC_DETAIL = lever("npc_detail", "entities", 0, 0, 1, 2, 2, 0, i -> key("npc_detail." + i));
    public static final SimpleOption<Boolean> NPC_SPRITES = SimpleOption.ofBoolean("me_settings.npc_sprites", SimpleOption.constantTooltip(key("npc_sprites.tip")), true);
    public static final SimpleOption<Boolean> ENTITY_CULLING = SimpleOption.ofBoolean("me_settings.entity_culling", SimpleOption.constantTooltip(key("entity_culling.tip")), true);
    public static final Lever BE_DISTANCE = lever("be_distance", "entities", 2, 2, 3, 4, 4, 1, i -> Text.literal(String.valueOf(BE_DISTANCES[i])));
    public static final Lever SHADOWS = lever("shadows", "lighting", 1, 1, 2, 3, 4, 0, i -> key("shadows." + i));
    public static final Lever LIGHT_SHADOWS = lever("light_shadows", "lighting", 0, 1, 2, 3, 4, 0, i -> key("shadows." + i));
    // which lights cast them, outside the presets
    public static final SimpleOption<Boolean> LIGHT_SHADOWS_HELD = SimpleOption.ofBoolean("me_settings.light_shadows_held", SimpleOption.constantTooltip(key("light_shadows_held.tip")), true);
    public static final SimpleOption<Boolean> LIGHT_SHADOWS_PLACED = SimpleOption.ofBoolean("me_settings.light_shadows_placed", SimpleOption.constantTooltip(key("light_shadows_placed.tip")), true);
    public static final SimpleOption<Boolean> LIGHT_SHADOWS_OTHERS = SimpleOption.ofBoolean("me_settings.light_shadows_others", SimpleOption.constantTooltip(key("light_shadows_others.tip")), true);
    // read once at startup from options.txt by LightBrickAtlas
    public static final Lever LIGHT_QUALITY = lever("light_quality", "lighting", 0, 0, 1, 2, 2, 0, MeOptions::lowMedHigh).noScale().restart();

    // a look preference, so it stays out of the presets
    public static final SimpleOption<Integer> FOG_DISTANCE = new SimpleOption<>("me_settings.fog_distance",
            SimpleOption.constantTooltip(key("fog_distance.tip")),
            (text, i) -> Text.literal(Math.round(FOG_SCALES[i] * 100) + "%"),
            new SimpleOption.PotentialValuesBasedCallbacks<>(List.of(0, 1, 2, 3, 4), Codec.INT),
            2, v -> {
            });

    public static final SimpleOption<Preset> PRESET = new SimpleOption<>("me_settings.preset",
            v -> Tooltip.of(key("preset." + v.name().toLowerCase(java.util.Locale.ROOT) + ".tip")),
            (text, v) -> v == Preset.AUTO ? key("preset.auto").append(" (").append(key("preset." + autoPreset().name().toLowerCase(java.util.Locale.ROOT))).append(")") : key("preset." + v.name().toLowerCase(java.util.Locale.ROOT)),
            new SimpleOption.PotentialValuesBasedCallbacks<>(List.of(Preset.values()), Codec.STRING.xmap(MeOptions::presetOf, p -> p.name().toLowerCase(java.util.Locale.ROOT))),
            Preset.AUTO, MeOptions::applyPreset);

    public static final SimpleOption<Integer> TARGET_FPS = new SimpleOption<>("me_settings.target_fps",
            SimpleOption.constantTooltip(key("target_fps.tip")),
            (text, i) -> targetText(i),
            new SimpleOption.PotentialValuesBasedCallbacks<>(List.of(0, 1, 2, 3, 4), Codec.INT),
            0, v -> FrameGovernor.reset());

    public static final SimpleOption<Boolean> VANILLA_VISUALS = SimpleOption.ofBoolean("me_settings.vanilla_visuals",
            SimpleOption.constantTooltip(key("vanilla_visuals.tip")), false, on -> net.sevenstars.middleearth.client.light.MeLightPath.recheck());

    public static final SimpleOption<Boolean> SKY_WITH_SHADERS = SimpleOption.ofBoolean("me_settings.sky_with_shaders",
            SimpleOption.constantTooltip(key("sky_with_shaders.tip")), false);

    public static final SimpleOption<Boolean> GPU_TIMINGS = SimpleOption.ofBoolean("me_settings.gpu_timings",
            SimpleOption.constantTooltip(key("gpu_timings.tip")), false, v -> PassTimerHud.sync());

    // the title-screen popup with what auto-detect found and the preset it recommends
    public static final SimpleOption<Boolean> HARDWARE_POPUP = SimpleOption.ofBoolean("me_settings.hardware_popup",
            SimpleOption.constantTooltip(key("hardware_popup.tip")), true);

    public static final SimpleOption<Boolean> GC_NOTICE = SimpleOption.ofBoolean("me_settings.gc_notice",
            SimpleOption.constantTooltip(key("gc_notice.tip")), true);

    // engine switches are read once at startup by the perf mixin plugin
    public static final SimpleOption<Boolean> ENGINE_MESH = SimpleOption.ofBoolean("me_settings.engine_mesh", SimpleOption.constantTooltip(key("engine_mesh.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_POOL = SimpleOption.ofBoolean("me_settings.engine_pool", SimpleOption.constantTooltip(key("engine_pool.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_LIGHT = SimpleOption.ofBoolean("me_settings.engine_light", SimpleOption.constantTooltip(key("engine_light.tip")), true);
    public static final SimpleOption<Boolean> VRAM_BUDGET = SimpleOption.ofBoolean("me_settings.vram_budget", SimpleOption.constantTooltip(key("vram_budget.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_ARENA = SimpleOption.ofBoolean("me_settings.engine_arena", SimpleOption.constantTooltip(key("engine_arena.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_MULTIDRAW = SimpleOption.ofBoolean("me_settings.engine_multidraw", SimpleOption.constantTooltip(key("engine_multidraw.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_MESHER = SimpleOption.ofBoolean("me_settings.engine_mesher", SimpleOption.constantTooltip(key("engine_mesher.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_COMPACT = SimpleOption.ofBoolean("me_settings.engine_compact", SimpleOption.constantTooltip(key("engine_compact.tip")), true);
    public static final SimpleOption<Boolean> ENGINE_HIZ = SimpleOption.ofBoolean("me_settings.engine_hiz", SimpleOption.constantTooltip(key("engine_hiz.tip")), true);
    // Auto lets the core budget share worker cores between meshing, the long view and the sky; Manual keeps fixed sizes
    public static final SimpleOption<Boolean> THREAD_AUTO = SimpleOption.ofBoolean("me_settings.thread_auto", SimpleOption.constantTooltip(key("thread_auto.tip")),
            (text, auto) -> auto ? key("auto") : key("manual"), true, auto -> net.sevenstars.middleearth.perf.cpu.CoreBudget.clientAuto = auto);
    // Adaptive lets the Java heap shrink back to what the game uses while it is calm; Fixed keeps the launcher's settings
    public static final SimpleOption<Boolean> MEMORY_ADAPTIVE = SimpleOption.ofBoolean("me_settings.memory_adaptive", SimpleOption.constantTooltip(key("memory_adaptive.tip")),
            (text, adaptive) -> adaptive ? key("adaptive") : key("fixed"), true, adaptive -> net.sevenstars.middleearth.perf.memory.MemoryGovernor.adaptive = adaptive);
    public static final SimpleOption<Boolean> COLOURED_LIGHT = SimpleOption.ofBoolean("me_settings.coloured_light", SimpleOption.constantTooltip(key("coloured_light.tip")), true,
            on -> net.sevenstars.middleearth.client.light.MeLightPath.recheck());

    // hardware tier picked by auto-detect (-1 = not yet), and the detect logic version it came from
    static int detectedTier = -1;
    static int detectVersion;
    static int autoCheckSeconds;
    // the detect logic version the hardware popup was last answered for
    static int popupVersion;

    private MeOptions() {
    }

    /** Writes and reads every setting through options.txt (called from GameOptions.accept). */
    public static void visit(Visitor visitor) {
        visitor.accept("me_preset", PRESET);
        // new key so targets saved before the governor went opt-in start Off
        visitor.accept("me_governor_target", TARGET_FPS);
        for (Lever lever : LEVERS) visitor.accept("me_" + lever.name, lever.option);
        visitor.accept("me_sky_with_shaders", SKY_WITH_SHADERS);
        visitor.accept("me_vanilla_visuals", VANILLA_VISUALS);
        visitor.accept("me_gc_notice", GC_NOTICE);
        visitor.accept("me_hardware_popup", HARDWARE_POPUP);
        visitor.accept("me_gpu_timings", GPU_TIMINGS);
        visitor.accept("me_engine_mesh", ENGINE_MESH);
        visitor.accept("me_engine_pool", ENGINE_POOL);
        visitor.accept("me_engine_light", ENGINE_LIGHT);
        visitor.accept("me_engine_arena", ENGINE_ARENA);
        visitor.accept("me_engine_multidraw", ENGINE_MULTIDRAW);
        visitor.accept("me_engine_mesher", ENGINE_MESHER);
        visitor.accept("me_engine_compact", ENGINE_COMPACT);
        visitor.accept("me_engine_hiz", ENGINE_HIZ);
        visitor.accept("me_thread_auto", THREAD_AUTO);
        net.sevenstars.middleearth.perf.cpu.CoreBudget.clientAuto = THREAD_AUTO.getValue();
        visitor.accept("me_memory_adaptive", MEMORY_ADAPTIVE);
        net.sevenstars.middleearth.perf.memory.MemoryGovernor.adaptive = MEMORY_ADAPTIVE.getValue();
        visitor.accept("me_vram_budget", VRAM_BUDGET);
        visitor.accept("me_entity_culling", ENTITY_CULLING);
        visitor.accept("me_npc_sprites", NPC_SPRITES);
        visitor.accept("me_coloured_light", COLOURED_LIGHT);
        visitor.accept("me_light_shadows_held", LIGHT_SHADOWS_HELD);
        visitor.accept("me_light_shadows_placed", LIGHT_SHADOWS_PLACED);
        visitor.accept("me_light_shadows_others", LIGHT_SHADOWS_OTHERS);
        visitor.accept("me_fog_distance", FOG_DISTANCE);
        detectedTier = visitor.visitInt("me_detected_tier", detectedTier);
        detectVersion = visitor.visitInt("me_detect_version", detectVersion);
        autoCheckSeconds = visitor.visitInt("me_auto_check_seconds", autoCheckSeconds);
        popupVersion = visitor.visitInt("me_popup_version", popupVersion);
    }

    /** The bits of GameOptions' visitor we use; the mixin adapts vanilla's package-private one to this. */
    public interface Visitor {
        <T> void accept(String key, SimpleOption<T> option);

        int visitInt(String key, int current);
    }

    public static List<Lever> levers() {
        return LEVERS;
    }

    // ---- effective values read by the renderers ----

    /** Far view radius in blocks, 0 when off. */
    // read once, as a per-call lookup is costly on the render thread
    private static final Integer DEV_LOD_RANGE = Integer.getInteger("middleearth.lodRange");

    public static int farViewDistance() {
        if (DEV_LOD_RANGE != null) return DEV_LOD_RANGE;
        return vanillaVisuals() ? 0 : FAR_DISTANCES[FAR_DISTANCE.effective()];
    }

    /** 0 low, 1 medium, 2 high: mesh step and ring count. */
    public static int farViewDetail() {
        return FAR_DETAIL.effective();
    }

    /** 0 off, 1 simple cards, 2 full. */
    public static int farTrees() {
        return FAR_TREES.effective();
    }

    /** 0 low (cards), 1 medium (trees seen in loaded chunks drawn as their real crowns), 2 high (real block textures). */
    public static int farTreeDetail() {
        return FAR_TREE_DETAIL.effective();
    }

    /** Far view mesher threads; 0 = the renderer's own choice. */
    public static int farViewThreads() {
        return FAR_THREADS.effective();
    }

    /** 0 off, 1 fast, 2 fancy, 3 fabulous. Our clouds and sky step aside for a shader pack unless asked not to. */
    public static int clouds() {
        return ourSkyActive() && !vanillaVisuals() ? CLOUDS.effective() : 0;
    }

    public static boolean cloudShadows() {
        return CLOUD_SHADOWS.effective() > 0 && clouds() > 0;
    }

    public static boolean highClouds() {
        return HIGH_CLOUDS.effective() > 0 && clouds() > 0;
    }

    /** 0 low, 1 high. */
    public static int nightSkyDetail() {
        return NIGHT_SKY.effective();
    }

    /** Share of rain and snow columns drawn, 0.25..1. */
    public static float precipitationDensity() {
        return PRECIP[PRECIPITATION.effective()] / 100F;
    }

    /** 0 off, 1 soft, 2 full. */
    public static int lightning() {
        return LIGHTNING.effective();
    }

    /** Multiplier for region effects such as Taur-nu-Fuin's fog banks. */
    public static float regionEffects() {
        return BUDGETS[REGION_EFFECTS.effective()];
    }

    /** Multiplier for ambient and block particles on top of vanilla's Particles setting. */
    public static float ambientParticles() {
        return BUDGETS[AMBIENT_PARTICLES.effective()];
    }

    /** 0 vanilla blend, 1..3 wide map-driven blend (see WideBiomeBlend). */
    public static int colourBlend() {
        return COLOUR_BLEND.option.getValue();
    }

    public static int riverFlow() {
        return RIVER_FLOW.option.getValue();
    }

    /** River flow as the water draws it: still under vanilla visuals, while the falls' spray and sound follow riverFlow(). */
    public static int riverFlowLook() {
        return vanillaVisuals() ? 0 : riverFlow();
    }

    public static int leafNearChunks() {
        return LEAF_NEAR[LEAF_NEAR_RING.effective()];
    }

    public static int leafFarChunks() {
        return Math.max(LEAF_FAR[LEAF_FAR_RING.effective()], leafNearChunks());
    }

    public static int leafRebuildsPerTick() {
        return LEAF_REBUILDS[LEAF_SPEED.effective()];
    }

    /** Leaf rebuilds wait while the chunk builder has this many tasks or more queued. */
    public static int leafQueueRoom() {
        return LEAF_QUEUE_ROOM[LEAF_SPEED.effective()];
    }

    /** Multiplier on how far Middle-earth's biome and cave fog reaches; 1 is the default look. */
    public static float fogDistance() {
        return FOG_SCALES[FOG_DISTANCE.getValue()];
    }

    /** Section builder threads; 0 = half the cores. Read once when the pool starts. */
    public static int sectionBuilderThreads() {
        return BUILDER_THREADS.effective();
    }

    /** Render-thread time for arrived chunks' light and neighbour updates each frame. Auto is a quarter of the frame target, 1..4 ms. */
    public static long chunkUpdateBudgetNanos() {
        int ms = CHUNK_BUDGET.effective();
        if (ms > 0) return ms * 1_000_000L;
        int fps = FrameGovernor.targetFps();
        if (fps <= 0) return 4_000_000L;
        return Math.max(1_000_000L, Math.min(4_000_000L, 250_000_000L / fps));
    }

    public static int blockEntityDistance() {
        return BE_DISTANCES[BE_DISTANCE.effective()];
    }

    /** Sun shadows: 0 off, 1 low (contact and far shadows only), 2 medium, 3 high, 4 ultra. */
    public static int shadows() {
        return vanillaVisuals() ? 0 : SHADOWS.effective();
    }

    /** Shadows from torches and carried lights: 0 off, 1 low (screen-space only), 2 medium, 3 high, 4 ultra. */
    public static int lightShadows() {
        return vanillaVisuals() ? 0 : LIGHT_SHADOWS.effective();
    }

    /**
     * Vanilla visuals: clouds, sun shadows, coloured light, the far view and the river water's look go back to vanilla's.
     * Gameplay, every speed-up, the night sky and vanilla-like effects (fog, weather, spray, colour blend) stay.
     */
    public static boolean vanillaVisuals() {
        return VANILLA_VISUALS.getValue();
    }

    /** True unless an Iris shader pack is in use and the player hasn't asked to keep our sky. */
    public static boolean ourSkyActive() {
        return SKY_WITH_SHADERS.getValue() || !ShaderPacks.inUse();
    }

    // ---- presets ----

    public static Preset autoPreset() {
        return switch (Math.max(detectedTier, 0)) {
            case 0 -> Preset.POTATO;
            case 1 -> Preset.LOW;
            case 2 -> Preset.MEDIUM;
            default -> Preset.HIGH;
        };
    }

    /** The preset whose values are in force (Auto resolves to the detected tier; Custom has none). */
    public static Preset activePreset() {
        Preset p = PRESET.getValue();
        return p == Preset.AUTO ? autoPreset() : p;
    }

    static void applyPreset(Preset preset) {
        Preset p = preset == Preset.AUTO ? autoPreset() : preset;
        if (p == Preset.CUSTOM) return;
        applyingPreset = true;
        try {
            for (Lever lever : LEVERS) lever.option.setValue(lever.presetValue(p));
        } finally {
            applyingPreset = false;
        }
        FrameGovernor.reset();
        refreshScreen();
    }

    /** Re-applies Auto after the tier changed. */
    static void tierChanged() {
        if (PRESET.getValue() == Preset.AUTO) applyPreset(Preset.AUTO);
        refreshScreen();
    }

    private static void leverChanged() {
        net.sevenstars.middleearth.client.render.WideBiomeBlend.settingChanged();
        if (!applyingPreset && PRESET.getValue() != Preset.CUSTOM) {
            applyingPreset = true;
            try {
                PRESET.setValue(Preset.CUSTOM);
            } finally {
                applyingPreset = false;
            }
            refreshScreen();
        }
    }

    private static void refreshScreen() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.currentScreen instanceof GameOptionsScreen screen) {
            screen.update(PRESET);
            for (Lever lever : LEVERS) screen.update(lever.option);
        }
    }

    private static Preset presetOf(String s) {
        try {
            return Preset.valueOf(s.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Preset.AUTO;
        }
    }

    // ---- levers ----

    public static final class Lever {
        public final String name;
        public final String group;
        final int[] presets; // POTATO, LOW, MEDIUM, HIGH, ULTRA, FLOOR
        final IntFunction<Text> label;
        int max;
        boolean scales = true;
        boolean restart;
        public SimpleOption<Integer> option;

        Lever(String name, String group, int[] presets, IntFunction<Text> label) {
            this.name = name;
            this.group = group;
            this.presets = presets;
            this.label = label;
        }

        Lever max(int max) {
            this.max = max;
            build();
            return this;
        }

        Lever noScale() {
            scales = false;
            return this;
        }

        Lever restart() {
            restart = true;
            build();
            return this;
        }

        public boolean needsRestart() {
            return restart;
        }

        void build() {
            List<Integer> values = new ArrayList<>();
            for (int i = 0; i <= max; i++) values.add(i);
            Text tip = restart ? key(name + ".tip").append("\n").append(key("restart")) : key(name + ".tip");
            option = new SimpleOption<>("me_settings." + name, SimpleOption.constantTooltip(tip),
                    (text, v) -> label.apply(v),
                    new SimpleOption.PotentialValuesBasedCallbacks<>(values, Codec.INT),
                    presets[Preset.ULTRA.ordinal() - 1], v -> leverChanged());
        }

        int presetValue(Preset p) {
            return Math.min(max, presets[p.ordinal() - 1]);
        }

        /**
         * The floor the governor may not go below: one step under the stored value on Custom, the preset one step
         * down otherwise. Only Potato may turn a feature fully off.
         */
        int floor() {
            int v = option.getValue();
            Preset p = activePreset();
            if (p == Preset.POTATO) return Math.min(v, presets[5]);
            int floor = p == Preset.CUSTOM ? v - 1 : Math.min(v, presets[p.ordinal() - 2]);
            return offAtZero() ? Math.max(floor, Math.min(v, 1)) : Math.max(floor, 0);
        }

        private boolean offAtZero() {
            return switch (name) {
                case "far_distance", "far_trees", "clouds", "cloud_shadows", "high_clouds", "lightning", "shadows", "light_shadows" -> true;
                default -> false;
            };
        }

        /** The stored value minus the governor's current reduction for this lever. */
        public int effective() {
            int v = option.getValue();
            if (!scales) return v;
            int cut = FrameGovernor.reductionFor(this);
            return cut == 0 ? v : Math.max(floor(), v - cut);
        }
    }

    private static Lever lever(String name, String group, int potato, int low, int medium, int high, int ultra, int floor, IntFunction<Text> label) {
        int max = Math.max(Math.max(potato, low), Math.max(Math.max(medium, high), ultra));
        Lever lever = new Lever(name, group, new int[]{potato, low, medium, high, ultra, floor}, label);
        lever.max = name.equals("far_distance") ? FAR_DISTANCES.length - 1 : name.equals("precipitation") ? PRECIP.length - 1
                : name.equals("be_distance") ? BE_DISTANCES.length - 1 : name.startsWith("leaf_") ? LEAF_NEAR.length - 1
                : name.equals("clouds") ? 3 : max;
        lever.build();
        LEVERS.add(lever);
        return lever;
    }

    // shows the frame rate actually aimed for when vanilla's Max Framerate or VSync is lower
    private static Text targetText(int i) {
        if (i == 0) return ScreenTexts.OFF;
        Text set = i == 4 ? key("target_fps.monitor") : Text.literal(String.valueOf(TARGETS[i]));
        int aimed = FrameGovernor.targetFpsFor(i);
        int asSet = i == 4 ? FrameGovernor.refreshRate() : TARGETS[i];
        return aimed < asSet ? Text.translatable("me_settings.target_fps.capped", aimed) : set;
    }

    static net.minecraft.text.MutableText key(String k) {
        return Text.translatable("me_settings." + k);
    }

    private static Text lowMedHigh(int i) {
        return key(i == 0 ? "low" : i == 1 ? "medium" : "high");
    }

    private static Text onOff(int i) {
        return i > 0 ? ScreenTexts.ON : ScreenTexts.OFF;
    }

}
