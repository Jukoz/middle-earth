package net.sevenstars.middleearth.test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.Identifier;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.RandomBooleanFeatureConfig;
import net.minecraft.world.gen.feature.RandomFeatureConfig;
import net.minecraft.world.gen.feature.RandomFeatureEntry;
import net.minecraft.world.gen.feature.SimpleRandomFeatureConfig;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.placementmodifier.AbstractConditionalPlacementModifier;
import net.minecraft.world.gen.placementmodifier.AbstractCountPlacementModifier;
import net.minecraft.world.gen.placementmodifier.PlacementModifier;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Grows every tree the Middle-earth biomes place and saves, for the far view, each one's front and side
 * silhouette (the nearest block per pixel, one pixel per block) and each biome's expected trees per chunk by species.
 * Writes tree_silhouettes.json in the run directory. Run alone with -Dfabric-api.gametest.filter=*silhouette*.
 * Only new or changed trees are grown again: each tree keeps a fingerprint of its config and of the code that draws it
 * (its trunk, foliage and decorator classes, plus the shared procedural package), and an unchanged one is carried over
 * from the last file. -Dmiddleearth.silhouettes.full=true bakes everything.
 */
public class TreeSilhouetteTests {
    private static final int REACH = 50, HEIGHT = 140, SPACING = 112;
    private static final float[] AGES = {0.4f, 0.55f, 0.7f, 0.85f, 1f, 0.7f};
    private static final int SAMPLES = 4000;
    private static final int CLEAR = 14, CLEAR_HEIGHT = 110;
    // bump when the bake itself changes (ages, scan size, output format): every tree is grown again
    private static final int BAKE_FORMAT = 1;

    private record Tree(String id, ConfiguredFeature<?, ?> feature) {
    }

    @GameTest(maxTicks = 20)
    public void treeSilhouettes(TestContext context) throws IOException {
        ServerWorld world = context.getWorld();
        Registry<Biome> biomes = world.getRegistryManager().getOrThrow(RegistryKeys.BIOME);
        Map<String, Tree> trees = new LinkedHashMap<>();
        JsonObject biomeOut = new JsonObject();
        Random random = Random.create(42);
        for (Map.Entry<RegistryKey<Biome>, Biome> e : biomes.getEntrySet()) {
            if (!e.getKey().getValue().getNamespace().equals("middle-earth")) continue;
            Map<String, Double> mix = new LinkedHashMap<>();
            for (RegistryEntryList<PlacedFeature> step : e.getValue().getGenerationSettings().getFeatures()) {
                for (RegistryEntry<PlacedFeature> placed : step) {
                    String name = placed.getKey().map(k -> k.getValue().toString()).orElse("inline");
                    collect(placed.value(), expected(placed.value().placementModifiers(), random), name, mix, trees, random);
                }
            }
            if (mix.isEmpty()) continue;
            JsonObject m = new JsonObject();
            double total = 0;
            for (Map.Entry<String, Double> t : mix.entrySet()) {
                m.addProperty(t.getKey(), Math.round(t.getValue() * 1000) / 1000.0);
                total += t.getValue();
            }
            JsonObject b = new JsonObject();
            b.addProperty("perChunk", Math.round(total * 1000) / 1000.0);
            b.add("mix", m);
            biomeOut.add(e.getKey().getValue().toString(), b);
        }

        List<String> palette = new ArrayList<>();
        Map<Block, Integer> paletteIndex = new LinkedHashMap<>();
        JsonObject treeOut = new JsonObject();
        StringBuilder clipped = new StringBuilder(), failed = new StringBuilder();
        Path file = Path.of("tree_silhouettes.json").toAbsolutePath();
        Previous previous = Boolean.getBoolean("middleearth.silhouettes.full") ? null : Previous.read(file);
        var ops = world.getRegistryManager().getOps(JsonOps.INSTANCE);
        JsonObject printsOut = new JsonObject();
        int n = 0, kept = 0;
        try {
            for (Tree tree : trees.values()) {
                String print = fingerprint(tree.feature(), ops);
                printsOut.addProperty(tree.id(), print);
                if (previous != null && print.equals(previous.prints.get(tree.id())) && previous.trees.has(tree.id())) {
                    treeOut.add(tree.id(), previous.remap(previous.trees.getAsJsonArray(tree.id()), palette, paletteIndex));
                    kept++;
                    n += AGES.length;   // keeps the plots of the trees after it where they were
                    continue;
                }
                JsonArray variants = new JsonArray();
                for (int v = 0; v < AGES.length; v++, n++) {
                    Growth.forceAge(AGES[v]);
                    BlockPos origin = lowGround(world, n);   // under the altitude cap, so trees grow full size
                    Map<BlockPos, BlockState> grown = grow(world, tree.feature(), origin, 5_000L + n * 31L);
                    if (grown.isEmpty()) continue;
                    JsonObject s = silhouette(grown, origin, palette, paletteIndex, clipped, tree.id());
                    s.addProperty("age", AGES[v]);
                    variants.add(s);
                }
                if (!variants.isEmpty()) treeOut.add(tree.id(), variants);
                else failed.append(tree.id()).append(' ');
            }
        } finally {
            Growth.forceAge(null);
        }

        JsonObject out = new JsonObject();
        JsonArray pal = new JsonArray();
        palette.forEach(pal::add);
        out.add("palette", pal);
        out.add("trees", treeOut);
        out.add("biomes", biomeOut);
        out.add("fingerprints", printsOut);
        Gson gson = new GsonBuilder().create();
        Files.writeString(file, gson.toJson(out));
        System.out.println("TREE SILHOUETTES " + treeOut.size() + " trees (" + (treeOut.size() - kept) + " baked, " + kept + " carried over), " + biomeOut.size() + " biomes -> " + file
                + (clipped.isEmpty() ? "" : "\nclipped at the scan edge: " + clipped)
                + (failed.isEmpty() ? "" : "\nnever grew: " + failed));
        context.complete();
    }

    // walks a placed feature down to its trees; weight is the expected number placed per chunk
    private static void collect(PlacedFeature placed, double weight, String name, Map<String, Double> mix, Map<String, Tree> trees, Random random) {
        if (weight <= 0) return;
        RegistryEntry<ConfiguredFeature<?, ?>> entry = placed.feature();
        ConfiguredFeature<?, ?> feature = entry.value();
        String id = entry.getKey().map(k -> k.getValue().toString()).orElse(name + "#inline");
        if (feature.config() instanceof RandomFeatureConfig r) {
            double left = 1;
            for (RandomFeatureEntry f : r.features) {
                double p = left * f.chance;
                collect(f.feature.value(), weight * p * expected(f.feature.value().placementModifiers(), random), id, mix, trees, random);
                left -= p;
            }
            collect(r.defaultFeature.value(), weight * left * expected(r.defaultFeature.value().placementModifiers(), random), id, mix, trees, random);
        } else if (feature.config() instanceof SimpleRandomFeatureConfig r) {
            int size = r.features.size();
            for (RegistryEntry<PlacedFeature> f : r.features) collect(f.value(), weight / size * expected(f.value().placementModifiers(), random), id, mix, trees, random);
        } else if (feature.config() instanceof RandomBooleanFeatureConfig r) {
            collect(r.featureTrue.value(), weight * 0.5 * expected(r.featureTrue.value().placementModifiers(), random), id, mix, trees, random);
            collect(r.featureFalse.value(), weight * 0.5 * expected(r.featureFalse.value().placementModifiers(), random), id, mix, trees, random);
        } else if (feature.config() instanceof net.minecraft.world.gen.feature.RandomPatchFeatureConfig p) {
            // a grove: about half its tries find ground a sapling could grow on
            collect(p.feature().value(), weight * p.tries() * 0.5, id, mix, trees, random);
        } else if (feature.config() instanceof TreeFeatureConfig || id.contains("tree")) {
            mix.merge(id, weight, Double::sum);
            trees.putIfAbsent(id, new Tree(id, feature));
        }
    }

    // count and rarity modifiers need no world; every other filter is taken as passing
    private static double expected(List<PlacementModifier> modifiers, Random random) {
        long total = 0;
        for (int s = 0; s < SAMPLES; s++) {
            BlockPos start = new BlockPos(random.nextInt(200_000), 64, random.nextInt(200_000));
            List<BlockPos> positions = List.of(start);
            for (PlacementModifier m : modifiers) {
                if (!(m instanceof AbstractCountPlacementModifier) && !(m instanceof AbstractConditionalPlacementModifier && m.getClass().getSimpleName().contains("Rarity"))) continue;
                List<BlockPos> next = new ArrayList<>();
                for (BlockPos p : positions) {
                    try (Stream<BlockPos> st = m.getPositions(null, random, p)) {
                        st.forEach(next::add);
                    }
                }
                positions = next;
            }
            total += positions.size();
        }
        return (double) total / SAMPLES;
    }

    // a dry spot whose ground lies below the altitude cap (y 95), searched along a line of test plots
    private static BlockPos lowGround(ServerWorld world, int n) {
        for (int t = 0; t < 40; t++) {
            int x = 60_000 + n * SPACING, z = 60_000 + t * SPACING;
            world.getChunk(x >> 4, z >> 4);
            int y = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y > 40 && y < 90 && world.getFluidState(new BlockPos(x, y, z)).isEmpty() && world.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) {
                return new BlockPos(x, y, z);
            }
        }
        return new BlockPos(60_000 + n * SPACING, 64, 60_000);
    }

    private static Map<BlockPos, BlockState> grow(ServerWorld world, ConfiguredFeature<?, ?> feature, BlockPos origin, long seed) {
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) world.getChunk((origin.getX() >> 4) + cx, (origin.getZ() >> 4) + cz);
        }
        for (BlockPos pos : BlockPos.iterate(origin.add(-3, -3, -3), origin.add(3, -1, 3))) {
            world.setBlockState(pos, pos.getY() == origin.getY() - 1 ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        // clear a shaft over the pad: wild terrain (a slope, a neighbouring tree) blocks big procedural trees outright
        for (BlockPos pos : BlockPos.iterate(origin.add(-CLEAR, 0, -CLEAR), origin.add(CLEAR, CLEAR_HEIGHT, CLEAR))) {
            if (!world.getBlockState(pos).isAir()) world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        // only what the tree itself placed counts: the ground around it is real terrain
        int span = 2 * REACH + 1, tall = HEIGHT + 4;
        BlockState[] before = new BlockState[span * span * tall];
        int i = 0;
        for (BlockPos pos : BlockPos.iterate(origin.add(-REACH, -3, -REACH), origin.add(REACH, HEIGHT, REACH))) before[i++] = world.getBlockState(pos);
        if (!feature.generate(world, world.getChunkManager().getChunkGenerator(), Random.create(seed), origin)) return Map.of();
        Map<BlockPos, BlockState> tree = new LinkedHashMap<>();
        i = 0;
        for (BlockPos pos : BlockPos.iterate(origin.add(-REACH, -3, -REACH), origin.add(REACH, HEIGHT, REACH))) {
            BlockState state = world.getBlockState(pos);
            if (state == before[i++] || state.isAir()) continue;
            Block b = state.getBlock();
            if (pos.getY() < origin.getY() && (b == Blocks.DIRT || b == Blocks.GRASS_BLOCK)) continue;
            tree.put(pos.toImmutable(), state);
        }
        return tree;
    }

    // front looks along +z, side along +x, top down (with each column's top y); each pixel keeps the nearest block
    // (palette index + 1, 0 empty), rows bottom up for the cards and north to south for the top
    private static JsonObject silhouette(Map<BlockPos, BlockState> tree, BlockPos origin, List<String> palette, Map<Block, Integer> index, StringBuilder clipped, String id) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : tree.keySet()) {
            int x = p.getX() - origin.getX(), y = p.getY() - origin.getY(), z = p.getZ() - origin.getZ();
            minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
        }
        if (minX <= -REACH || maxX >= REACH || minZ <= -REACH || maxZ >= REACH || maxY >= HEIGHT) clipped.append(id).append(' ');
        int w = maxX - minX + 1, d = maxZ - minZ + 1, h = maxY - minY + 1;
        int[] front = new int[w * h], frontDepth = new int[w * h], side = new int[d * h], sideDepth = new int[d * h];
        int[] top = new int[w * d], topY = new int[w * d];
        java.util.Arrays.fill(topY, -1);
        java.util.Arrays.fill(frontDepth, Integer.MAX_VALUE);
        java.util.Arrays.fill(sideDepth, Integer.MAX_VALUE);
        for (Map.Entry<BlockPos, BlockState> e : tree.entrySet()) {
            BlockPos p = e.getKey();
            int x = p.getX() - origin.getX() - minX, y = p.getY() - origin.getY() - minY, z = p.getZ() - origin.getZ() - minZ;
            Block b = e.getValue().getBlock();
            int c = index.computeIfAbsent(b, k -> {
                palette.add(Registries.BLOCK.getId(k).toString());
                return palette.size() - 1;
            }) + 1;
            if (z < frontDepth[y * w + x]) {
                frontDepth[y * w + x] = z;
                front[y * w + x] = c;
            }
            if (y > topY[z * w + x]) {
                topY[z * w + x] = y;
                top[z * w + x] = c;
            }
            if (x < sideDepth[y * d + z]) {
                sideDepth[y * d + z] = x;
                side[y * d + z] = c;
            }
        }
        JsonObject s = new JsonObject();
        s.addProperty("x0", minX);
        s.addProperty("z0", minZ);
        s.addProperty("y0", minY);
        s.addProperty("w", w);
        s.addProperty("d", d);
        s.addProperty("h", h);
        s.add("front", array(front));
        s.add("side", array(side));
        s.add("top", array(top));
        s.add("topY", array(topY));
        return s;
    }

    // The last bake's trees, fingerprints and palette, so unchanged trees can be carried over
    private record Previous(JsonObject trees, Map<String, String> prints, List<String> palette) {
        static Previous read(Path file) {
            try {
                if (!Files.exists(file)) return null;
                JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (!root.has("fingerprints")) return null;
                Map<String, String> prints = new HashMap<>();
                root.getAsJsonObject("fingerprints").entrySet().forEach(e -> prints.put(e.getKey(), e.getValue().getAsString()));
                List<String> palette = new ArrayList<>();
                root.getAsJsonArray("palette").forEach(e -> palette.add(e.getAsString()));
                return new Previous(root.getAsJsonObject("trees"), prints, palette);
            } catch (Exception e) {
                System.out.println("TREE SILHOUETTES: last file unreadable, baking everything (" + e + ")");
                return null;
            }
        }

        // pixel values are palette index + 1 in the old palette: rewrite them into the new one
        JsonArray remap(JsonArray variants, List<String> newPalette, Map<Block, Integer> index) {
            JsonArray out = new JsonArray();
            for (JsonElement v : variants) {
                JsonObject s = v.getAsJsonObject().deepCopy();
                for (String key : new String[]{"front", "side", "top"}) {
                    JsonArray pixels = new JsonArray();
                    for (JsonElement px : s.getAsJsonArray(key)) {
                        int c = px.getAsInt();
                        if (c == 0) {
                            pixels.add(0);
                            continue;
                        }
                        Block block = Registries.BLOCK.get(Identifier.of(palette.get(c - 1)));
                        pixels.add(index.computeIfAbsent(block, k -> {
                            newPalette.add(Registries.BLOCK.getId(k).toString());
                            return newPalette.size() - 1;
                        }) + 1);
                    }
                    s.add(key, pixels);
                }
                out.add(s);
            }
            return out;
        }
    }

    // A tree's config (as data) plus the bytes of every class that draws it; a change to either grows it again
    private static String fingerprint(ConfiguredFeature<?, ?> feature, com.mojang.serialization.DynamicOps<JsonElement> ops) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(("format " + BAKE_FORMAT + " " + java.util.Arrays.toString(AGES) + " " + REACH + " " + HEIGHT).getBytes(StandardCharsets.UTF_8));
            digest.update(ConfiguredFeature.CODEC.encodeStart(ops, feature).result().map(JsonElement::toString).orElse("?").getBytes(StandardCharsets.UTF_8));
            Set<Class<?>> classes = new LinkedHashSet<>();
            classes.add(feature.feature().getClass());
            if (feature.config() instanceof TreeFeatureConfig tree) {
                classes.add(tree.trunkPlacer.getClass());
                classes.add(tree.foliagePlacer.getClass());
                tree.decorators.forEach(d -> classes.add(d.getClass()));
            }
            for (Class<?> c : classes) {
                for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) hashClass(digest, k);
            }
            for (Path shared : SHARED_CODE) digest.update(Files.readAllBytes(shared));
            return HexFormat.of().formatHex(digest.digest(), 0, 12);
        } catch (Exception e) {
            return "unhashable " + e;
        }
    }

    // the class and its inner classes (lambdas and records live there too), straight from the compiled files
    private static void hashClass(MessageDigest digest, Class<?> c) throws IOException {
        String name = c.getName().replace('.', '/');
        try (var in = c.getResourceAsStream("/" + name + ".class")) {
            if (in != null) digest.update(in.readAllBytes());
        }
        Path dir = classDir(c);
        if (dir == null) return;
        String inner = c.getSimpleName() + "$";
        try (Stream<Path> files = Files.list(dir)) {
            for (Path p : files.filter(p -> p.getFileName().toString().startsWith(inner)).sorted().toList()) digest.update(Files.readAllBytes(p));
        }
    }

    private static Path classDir(Class<?> c) {
        try {
            var url = c.getResource(c.getSimpleName() + ".class");
            if (url == null || !url.getProtocol().equals("file")) return null;
            return Path.of(url.toURI()).getParent();
        } catch (Exception e) {
            return null;
        }
    }

    // every compiled file of the shared tree code (growth, skeleton, voxelizer, parts): a change there touches every tree
    private static final List<Path> SHARED_CODE = sharedCode();

    private static List<Path> sharedCode() {
        List<Path> out = new ArrayList<>();
        for (Class<?> anchor : new Class<?>[]{Growth.class, net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts.TreeParts.class}) {
            Path dir = classDir(anchor);
            if (dir == null) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                files.filter(p -> p.toString().endsWith(".class")).sorted().forEach(out::add);
            } catch (IOException ignored) {
            }
        }
        return out;
    }

    private static JsonArray array(int[] values) {
        JsonArray a = new JsonArray();
        for (int v : values) a.add(v);
        return a;
    }
}
