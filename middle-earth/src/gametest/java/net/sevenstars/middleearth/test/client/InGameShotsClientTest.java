package net.sevenstars.middleearth.test.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.rule.GameRules;
import net.sevenstars.middleearth.client.MapPreparationScreen;
import net.sevenstars.middleearth.client.settings.MeAdvancedOptionsScreen;
import net.sevenstars.middleearth.client.settings.MeOptions;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.map.MapBiomeLocator;
import net.sevenstars.middleearth.features.generation.map.MapPreparation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Optional;

/**
 * Release check screenshots from a real client: the first-launch map preparation screen, the title screen, the
 * Video Settings Middle-earth group and the Advanced page, then a test world whose player is sent straight into
 * Middle-earth by command (the onboarding screens are never opened): river ice at falling temperatures, level pools
 * and falls, the Mount Doom plume, biome fog, and Vanilla Visuals off and on at noon and at night from one fixed view.
 * Screenshots land in the run directory's screenshots folder. A shot that fails is logged and the rest still run.
 * The ME_SHOTS environment variable (e.g. "ice,vanilla") limits the world shots to those sections.
 */
public class InGameShotsClientTest implements FabricClientGameTest {
    private static final Logger LOG = LoggerFactory.getLogger("middle-earth-shots");
    private static final String DIM = DimensionRegistryME.ME_DIMENSION_ID.toString();
    private static final int VIEW_DISTANCE = 12, PREGEN = 12;
    private static final String ONLY = System.getenv().getOrDefault("ME_SHOTS", "");

    // ME_OPTS ("me_shadows=0,me_far_distance=0") overrides options.txt lines for comparison runs
    // reloads the world renderer five times where it stands, as a settings change does, so outside sampling can check
    // that memory settles back instead of climbing with each one
    private static void reloads(ClientGameTestContext ctx) {
        ctx.waitTicks(300);
        for (int i = 1; i <= 5; i++) {
            int n = i;
            ctx.runOnClient(client -> {
                client.worldRenderer.reload();
                LOG.info("Renderer reload {}", n);
            });
            ctx.waitTicks(400);
            ctx.runOnClient(client -> {
                StringBuilder sb = new StringBuilder("Video memory after reload " + n + ":");
                net.sevenstars.middleearth.client.settings.GpuMemory.lines(line -> sb.append("\n  ").append(line));
                sb.append(String.format(java.util.Locale.ROOT, "%n  section arenas %d", net.sevenstars.middleearth.client.render.SectionArena.arenaCount()));
                LOG.info("{}", sb);
            });
        }
    }

    private static void applyOptionOverrides(MinecraftClient client) {
        String spec = System.getenv().getOrDefault("ME_OPTS", "");
        if (spec.isBlank()) return;
        client.options.write();
        java.nio.file.Path file = client.runDirectory.toPath().resolve("options.txt");
        try {
            java.util.List<String> lines = new java.util.ArrayList<>(java.nio.file.Files.readAllLines(file));
            for (String pair : spec.split(",")) {
                String key = pair.substring(0, pair.indexOf('=')), value = pair.substring(pair.indexOf('=') + 1);
                lines.removeIf(line -> line.startsWith(key + ":"));
                lines.add(key + ":" + value);
            }
            java.nio.file.Files.write(file, lines);
            client.options.load();
            client.worldRenderer.reload();
            org.slf4j.LoggerFactory.getLogger("ME tests").info("Option overrides applied: {}", spec);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        mapPreparation(ctx);
        titleAndSettings(ctx);
        try (TestSingleplayerContext sp = ctx.worldBuilder()
                .adjustSettings(creator -> creator.setCheatsEnabled(true))
                .create()) {
            ctx.runOnClient(client -> {
                client.options.getViewDistance().setValue(VIEW_DISTANCE);
                client.options.getCloudRenderMode().setValue(CloudRenderMode.FANCY);
                client.options.hudHidden = true;
                applyOptionOverrides(client);
            });
            command(sp, "gamemode spectator @a");
            command(sp, "time set noon");
            command(sp, "weather clear");
            section("ice", () -> riverIce(ctx, sp));
            section("falls", () -> fallsAndPools(ctx, sp));
            section("doom", () -> mountDoom(ctx, sp));
            section("fog", () -> fog(ctx, sp));
            section("reloads", () -> reloads(ctx));
            section("leaves", () -> leafParticleColours(ctx));
            section("vanilla", () -> vanillaVisuals(ctx, sp));
            command(sp, "time set noon");
            command(sp, "weather clear");
            ctx.runOnClient(client -> client.options.hudHidden = false);
        }
    }

    private static void mapPreparation(ClientGameTestContext ctx) {
        try {
            ctx.waitFor(client -> client.currentScreen instanceof MapPreparationScreen && MapPreparation.stage() != null, 20 * 120);
            ctx.waitTicks(40);
            shot(ctx, "01a_map_preparation_" + MapPreparation.stage());
            ctx.waitFor(client -> MapPreparation.isReady() || MapPreparation.TERRAIN.equals(MapPreparation.stage()), 20 * 60 * 20);
            if (!MapPreparation.isReady()) {
                ctx.waitTicks(60);
                shot(ctx, "01b_map_preparation_" + MapPreparation.stage());
            }
        } catch (AssertionError e) {
            LOG.warn("Map preparation screen not seen (stage {}, ready {})", MapPreparation.stage(), MapPreparation.isReady(), e);
        }
        ctx.waitFor(client -> MapPreparation.isReady(), 20 * 60 * 30);
        if (MapPreparation.failure() != null) throw new AssertionError("map preparation failed", MapPreparation.failure());
    }

    private static void titleAndSettings(ClientGameTestContext ctx) {
        // the hardware popup opens over the title screen once auto-detect has run
        ctx.waitFor(client -> client.currentScreen != null && !(client.currentScreen instanceof MapPreparationScreen), 20 * 60);
        ctx.waitTicks(40);
        if (ctx.computeOnClient(client -> client.currentScreen.getClass().getSimpleName().equals("HardwarePopupScreen"))) {
            shot(ctx, "02a_hardware_popup");
            ctx.clickScreenButton("gui.yes");
        }
        ctx.waitForScreen(TitleScreen.class);
        ctx.waitTicks(40);
        shot(ctx, "02_title_screen");

        ctx.setScreen(() -> new VideoOptionsScreen(new TitleScreen(), MinecraftClient.getInstance(), MinecraftClient.getInstance().options));
        ctx.waitTicks(10);
        shot(ctx, "03a_video_settings_top");
        scrollList(ctx, -60);
        shot(ctx, "03b_video_settings_middle_earth_group");
        if (!ctx.tryClickScreenButton("me_settings.advanced")) {
            ctx.setScreen(() -> new MeAdvancedOptionsScreen(MinecraftClient.getInstance().currentScreen, MinecraftClient.getInstance().options));
        }
        ctx.waitForScreen(MeAdvancedOptionsScreen.class);
        ctx.waitTicks(10);
        shot(ctx, "03c_advanced_top");
        for (int page = 1; page <= 4; page++) {
            scrollList(ctx, -8);
            shot(ctx, "03c_advanced_page" + page);
        }
        ctx.setScreen(TitleScreen::new);
        ctx.waitTicks(10);
    }

    private static void scrollList(ClientGameTestContext ctx, double amount) {
        double w = ctx.computeOnClient(client -> (double) client.getWindow().getWidth());
        double h = ctx.computeOnClient(client -> (double) client.getWindow().getHeight());
        ctx.getInput().setCursorPos(w / 2, h / 2);
        ctx.getInput().scroll(amount);
        ctx.waitTicks(10);
    }

    private static void riverIce(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        BlockPos water = waterNear(sp, 108100, 40400, 48);
        float[] dir = riverDirection(sp, water);
        View view = View.along(water, dir, 28, 26, 40);
        go(ctx, sp, view, 100);
        shot(ctx, "04a_river_ice_before");
        logIce(sp, water, "before");
        // the ice ticker normally visits a column every couple of minutes; raise its budget and the tick speed
        int budget = WeatherConfigME.ICE_TICK_BUDGET;
        int tickSpeed = sp.getServer().computeOnServer(server -> server.getOverworld().getGameRules().getValue(GameRules.RANDOM_TICK_SPEED));
        sp.getServer().runOnServer(server -> {
            WeatherConfigME.ICE_TICK_BUDGET = 4096;
            server.getOverworld().getGameRules().setValue(GameRules.RANDOM_TICK_SPEED, 100, server);
        });
        try {
            // thawed first, so each step shows what that cold alone makes
            for (int celsius : new int[]{8, -3, -7, -10, -25}) {
                command(sp, String.format(Locale.ROOT, "execute in %s positioned %d %d %d run weather temperature set %d",
                        DIM, water.getX(), water.getY() + 1, water.getZ(), celsius));
                ctx.waitTicks(400);
                String step = celsius > 0 ? "thawed_" + celsius + "C" : (-celsius) + "C_below";
                shot(ctx, "04b_river_ice_" + step);
                logIce(sp, water, step);
            }
        } finally {
            command(sp, "weather temperature reset");
            sp.getServer().runOnServer(server -> {
                WeatherConfigME.ICE_TICK_BUDGET = budget;
                server.getOverworld().getGameRules().setValue(GameRules.RANDOM_TICK_SPEED, tickSpeed, server);
            });
        }
        ctx.waitTicks(400);
        shot(ctx, "04c_river_ice_after_reset");
        logIce(sp, water, "after reset");
    }

    // ice and open water among the surface columns around a point, for the log
    private static void logIce(TestSingleplayerContext sp, BlockPos at, String step) {
        int[] n = sp.getServer().computeOnServer(server -> {
            ServerWorld w = me(server);
            int ice = 0, open = 0;
            for (int dx = -64; dx <= 64; dx += 2) {
                for (int dz = -64; dz <= 64; dz += 2) {
                    int x = at.getX() + dx, z = at.getZ() + dz;
                    BlockPos p = new BlockPos(x, top(w, x, z, Heightmap.Type.MOTION_BLOCKING) - 1, z);
                    if (w.getBlockState(p).isIn(BlockTags.ICE)) ice++;
                    else if (w.getFluidState(p).isIn(FluidTags.WATER)) open++;
                }
            }
            return new int[]{ice, open};
        });
        String temp = sp.getServer().computeOnServer(server -> String.format(Locale.ROOT, "%.1f",
                net.sevenstars.middleearth.features.water.ice.RiverIce.waterTemp(at.getX(), at.getY(), at.getZ(),
                        net.sevenstars.middleearth.features.water.ice.RiverIce.Water.RIVER, me(server).getTime(), me(server).getTimeOfDay(), true)));
        LOG.info("Ice {}: {} ice, {} open water columns (every 2nd within 64), river water {} C", step, n[0], n[1], temp);
    }

    private static void fallsAndPools(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        int[][] spots = {{110500, 110800}, {129744, 46800}, {110672, 61232}};
        String[] names = {"white_mountains_stream", "erebor_fall", "anduin_falls"};
        for (int i = 0; i < spots.length; i++) {
            BlockPos water = waterNear(sp, spots[i][0], spots[i][1], 96);
            float[] dir = riverDirection(sp, water);
            go(ctx, sp, View.along(water, dir, 22, 7, 15), 160);
            shot(ctx, "05_" + names[i]);
        }
    }

    private static void mountDoom(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        int mx = Math.round(MiddleEarthChunkGenerator.mountDoom.x), mz = Math.round(MiddleEarthChunkGenerator.mountDoom.y);
        int[] rim = sp.getServer().computeOnServer(server -> {
            ServerWorld w = me(server);
            int bestY = Integer.MIN_VALUE, bx = mx, bz = mz;
            for (int r = 24; r <= 120; r += 6) {
                for (int a = 0; a < 16; a++) {
                    double t = a * Math.PI / 8;
                    int x = mx + (int) Math.round(Math.cos(t) * r), z = mz + (int) Math.round(Math.sin(t) * r);
                    int y = top(w, x, z, Heightmap.Type.MOTION_BLOCKING);
                    if (y > bestY) {
                        bestY = y;
                        bx = x;
                        bz = z;
                    }
                }
            }
            return new int[]{bx, bestY, bz, top(w, mx, mz, Heightmap.Type.MOTION_BLOCKING)};
        });
        LOG.info("Mount Doom at {} {}, rim {} {} {}, crater floor {}", mx, mz, rim[0], rim[1], rim[2], rim[3]);
        // from the west, far enough for the whole plume
        int fx = mx - 700, fz = mz + 120;
        int fy = sp.getServer().computeOnServer(server -> top(me(server), fx, fz, Heightmap.Type.MOTION_BLOCKING)) + 40;
        float yaw = yaw(mx - fx, mz - fz);
        float pitch = (float) -Math.toDegrees(Math.atan2(rim[1] + 120 - fy, Math.hypot(mx - fx, mz - fz)));
        go(ctx, sp, new View(fx + 0.5, fy, fz + 0.5, yaw, pitch), 300);
        shot(ctx, "06a_mount_doom_plume_far");
        // on the rim, looking across the crater
        go(ctx, sp, new View(rim[0] + 0.5, rim[1] + 3, rim[2] + 0.5, yaw(mx - rim[0], mz - rim[2]), 25), 200);
        shot(ctx, "06b_mount_doom_crater_rim");
        go(ctx, sp, new View(rim[0] + 0.5, rim[1] + 3, rim[2] + 0.5, yaw(mx - rim[0], mz - rim[2]), -30), 60);
        shot(ctx, "06c_mount_doom_rim_plume_above");
    }

    private static void fog(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        int mx = Math.round(MiddleEarthChunkGenerator.mountDoom.x), mz = Math.round(MiddleEarthChunkGenerator.mountDoom.y);
        fogAt(ctx, sp, BiomeKeyRegistryME.DEAD_MARSHES, mx, mz, "07a_fog_dead_marshes");
        fogAt(ctx, sp, BiomeKeyRegistryME.MIRKWOOD, 118000, 55000, "07b_fog_mirkwood");
    }

    private static void fogAt(ClientGameTestContext ctx, TestSingleplayerContext sp, RegistryKey<Biome> biome, int ox, int oz, String name) {
        Optional<BlockPos> found = sp.getServer().computeOnServer(server -> {
            ServerWorld w = me(server);
            BiomeSource source = w.getChunkManager().getChunkGenerator().getBiomeSource();
            MultiNoiseUtil.MultiNoiseSampler sampler = w.getChunkManager().getNoiseConfig().getMultiNoiseSampler();
            int surfaceY = BiomeCoords.fromBlock(w.getTopYInclusive() - 16);
            return MapBiomeLocator.locate(biome, ox, oz, (x, z) -> source.getBiome(BiomeCoords.fromBlock(x), surfaceY,
                    BiomeCoords.fromBlock(z), sampler).getKey().orElse(null));
        });
        if (found.isEmpty()) {
            LOG.warn("No {} found from {} {}", biome.getValue(), ox, oz);
            return;
        }
        BlockPos p = found.get();
        int y = sp.getServer().computeOnServer(server -> top(me(server), p.getX(), p.getZ(), Heightmap.Type.MOTION_BLOCKING_NO_LEAVES));
        LOG.info("{} at {} {} {}", biome.getValue(), p.getX(), y, p.getZ());
        go(ctx, sp, new View(p.getX() + 0.5, y + 2, p.getZ() + 0.5, 0, 5), 200);
        shot(ctx, name);
    }

    private static void vanillaVisuals(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        // south of Erebor, high over the plain, looking north at the mountain
        int x = 129744, z = 48300;
        int y = sp.getServer().computeOnServer(server -> top(me(server), x, z, Heightmap.Type.MOTION_BLOCKING)) + 80;
        View day = new View(x + 0.5, y, z + 0.5, 180, 8);
        View night = new View(x + 0.5, y, z + 0.5, 180, -40);
        command(sp, "time set noon");
        setVanilla(ctx, false);
        go(ctx, sp, day, 600);
        shot(ctx, "08a_vanilla_visuals_off_noon");
        setVanilla(ctx, true);
        ctx.waitTicks(200);
        shot(ctx, "08b_vanilla_visuals_on_noon");
        command(sp, "time set midnight");
        go(ctx, sp, night, 100);
        shot(ctx, "08d_vanilla_visuals_on_night");
        setVanilla(ctx, false);
        ctx.waitTicks(300);
        shot(ctx, "08c_vanilla_visuals_off_night");
    }

    private static void setVanilla(ClientGameTestContext ctx, boolean on) {
        ctx.runOnClient(client -> MeOptions.VANILLA_VISUALS.setValue(on));
        ctx.waitTicks(20);
    }

    private record View(double x, double y, double z, float yaw, float pitch) {
        // stands back from a point along a direction, raised, looking along it
        static View along(BlockPos at, float[] dir, double back, double up, float pitch) {
            return new View(at.getX() + 0.5 - dir[0] * back, at.getY() + up, at.getZ() + 0.5 - dir[1] * back, InGameShotsClientTest.yaw(dir[0], dir[1]), pitch);
        }
    }

    private static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static void go(ClientGameTestContext ctx, TestSingleplayerContext sp, View v, int settleTicks) {
        LOG.info("View {}", v);
        // the test holds the server thread between ticks, which starves chunk loading; generate the view first
        long start = System.nanoTime();
        int cx = (int) Math.floor(v.x) >> 4, cz = (int) Math.floor(v.z) >> 4;
        sp.getServer().runOnServer(server -> {
            ServerWorld w = me(server);
            for (int dx = -PREGEN; dx <= PREGEN; dx++) for (int dz = -PREGEN; dz <= PREGEN; dz++) w.getChunk(cx + dx, cz + dz);
        });
        LOG.info("Generated around the view in {} s", (System.nanoTime() - start) / 1_000_000_000L);
        command(sp,String.format(Locale.ROOT, "execute in %s run tp @a %.2f %.2f %.2f %.1f %.1f", DIM, v.x, v.y, v.z, v.yaw, v.pitch));
        ctx.waitTicks(10);
        ctx.waitFor(client -> client.world != null && client.currentScreen == null
                && client.world.getRegistryKey().equals(DimensionRegistryME.ME_WORLD_KEY), 20 * 120);
        try {
            sp.getClientWorld().waitForChunksRender(20 * 90);
        } catch (AssertionError e) {
            LOG.warn("Chunks still rendering at {}", v);
        }
        ctx.waitTicks(settleTicks);
        int loaded = ctx.computeOnClient(client -> (Integer) client.world.getChunkManager().getLoadedChunkCount());
        LOG.info("Client chunks loaded: {}", loaded);
    }

    // the water surface nearest to x, z within a radius
    private static BlockPos waterNear(TestSingleplayerContext sp, int x, int z, int radius) {
        return sp.getServer().computeOnServer(server -> {
            ServerWorld w = me(server);
            for (int r = 0; r <= radius; r += 2) {
                for (int dx = -r; dx <= r; dx += 2) {
                    for (int dz = -r; dz <= r; dz += 2) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        int y = top(w, x + dx, z + dz, Heightmap.Type.MOTION_BLOCKING) - 1;
                        BlockPos p = new BlockPos(x + dx, y, z + dz);
                        if (w.getFluidState(p).isIn(FluidTags.WATER)) {
                            LOG.info("Water near {} {} at {}", x, z, p);
                            return p;
                        }
                    }
                }
            }
            int y = top(w, x, z, Heightmap.Type.MOTION_BLOCKING);
            LOG.warn("No water near {} {}, ground at {}", x, z, y);
            return new BlockPos(x, y, z);
        });
    }

    // the unit direction from a water column that runs furthest over water or ice, both ways counted
    private static float[] riverDirection(TestSingleplayerContext sp, BlockPos at) {
        return sp.getServer().computeOnServer(server -> {
            ServerWorld w = me(server);
            int[] count = new int[16];
            for (int a = 0; a < 16; a++) {
                double t = a * Math.PI / 8;
                for (int d = 3; d <= 48; d += 3) {
                    int x = at.getX() + (int) Math.round(Math.cos(t) * d), z = at.getZ() + (int) Math.round(Math.sin(t) * d);
                    BlockPos p = new BlockPos(x, top(w, x, z, Heightmap.Type.MOTION_BLOCKING) - 1, z);
                    BlockState s = w.getBlockState(p);
                    if (w.getFluidState(p).isIn(FluidTags.WATER) || s.isIn(BlockTags.ICE)) count[a]++;
                }
            }
            int best = 0, bestScore = -1;
            for (int a = 0; a < 16; a++) {
                int score = count[a] * 2 + count[(a + 8) % 16];
                if (score > bestScore) {
                    bestScore = score;
                    best = a;
                }
            }
            double t = best * Math.PI / 8;
            return new float[]{(float) Math.cos(t), (float) Math.sin(t)};
        });
    }

    private static ServerWorld me(net.minecraft.server.MinecraftServer server) {
        return server.getWorld(DimensionRegistryME.ME_WORLD_KEY);
    }

    private static int top(ServerWorld w, int x, int z, Heightmap.Type type) {
        w.getChunk(x >> 4, z >> 4);
        return w.getTopY(type, x, z);
    }

    private static void command(TestSingleplayerContext sp, String command) {
        LOG.info("/{}", command);
        sp.getServer().runCommand(command);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        LOG.info("Screenshot {}", ctx.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix()));
    }

    // leaves meant to look pale, whose falling leaves may be pale too
    private static final java.util.Set<String> PALE_LEAVES = java.util.Set.of("mallorn_leaves", "silver_mallorn_leaves", "lebethron_leaves",
            "white_lebethron_leaves", "frosted_leaves", "snowy_leaves", "pale_oak_leaves");

    // every leaves block's falling-leaf colour: its tint, or for untinted leaves the texture's own colour, never plain grey
    private static void leafParticleColours(ClientGameTestContext ctx) {
        java.util.List<String> grey = ctx.computeOnClient(client -> {
            java.util.List<String> out = new java.util.ArrayList<>();
            for (net.minecraft.block.Block b : net.minecraft.registry.Registries.BLOCK) {
                if (!(b instanceof net.minecraft.block.TintedParticleLeavesBlock)) continue;
                net.minecraft.util.Identifier id = net.minecraft.registry.Registries.BLOCK.getId(b);
                int tint = client.getBlockColors().getColor(b.getDefaultState(), null, null, 0);
                int rgb = tint != -1 ? tint : net.sevenstars.middleearth.client.lod.LeafParticleColours.of(b);
                int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, bl = rgb & 0xFF;
                int max = Math.max(r, Math.max(g, bl)), min = Math.min(r, Math.min(g, bl));
                float saturation = max == 0 ? 0 : (max - min) / (float) max;
                LOG.info("Falling leaf colour {}: #{} ({})", id, String.format("%06X", rgb & 0xFFFFFF), tint != -1 ? "tint" : "texture");
                if (saturation < 0.12f && !PALE_LEAVES.contains(id.getPath())) out.add(id.toString());
            }
            return out;
        });
        if (!grey.isEmpty()) throw new AssertionError("grey falling leaves: " + grey);
        LOG.info("Falling leaf colours: none grey");
    }

    private static void section(String name, Runnable body) {
        if (!ONLY.isBlank() && !java.util.Arrays.asList(ONLY.split(",")).contains(name)) return;
        try {
            body.run();
        } catch (RuntimeException | AssertionError e) {
            LOG.error("Shots '{}' failed", name, e);
        }
    }
}
