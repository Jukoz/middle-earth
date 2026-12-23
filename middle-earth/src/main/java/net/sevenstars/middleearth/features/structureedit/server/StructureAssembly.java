package net.sevenstars.middleearth.features.structureedit.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.ListPoolElement;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolBasedGenerator;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.structure.pool.alias.StructurePoolAliasLookup;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.DebugChunkGenerator;
import net.minecraft.world.gen.structure.JigsawStructure;
import net.minecraft.world.gen.structure.Structure;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Has the game put a structure's pieces together, the way world generation does
class StructureAssembly {
    static final String START_POOL_KEY = "start_pool";
    private static final String START_HEIGHT_KEY = "start_height";
    private static final String PROJECT_TO_HEIGHTMAP_KEY = "project_start_to_heightmap";
    // Tallest possible world, or the game drops pieces that reach out of it
    private static final HeightLimitView ASSEMBLY_HEIGHT = HeightLimitView.create(-2032, 4064);
    // Where the debug generator puts the ground
    private static final int GROUND_Y = 0;

    record Assembled(StructureStart start, boolean freeStanding) {}

    private static StructureStart assemble(ServerWorld world, ChunkGenerator generator, Structure structure, long seed, HeightLimitView height, ChunkPos chunk) {
        return structure.getValidStructurePosition(context(world, generator, seed, height, chunk))
                .map(found -> new StructureStart(structure, chunk, 0, found.generate().toList()))
                .filter(StructureStart::hasChildren).orElse(StructureStart.DEFAULT);
    }

    private static Structure.Context context(ServerWorld world, ChunkGenerator generator, long seed, HeightLimitView height, ChunkPos chunk) {
        // The seed alone decides, the game would mix the chunk in
        ChunkRandom random = new ChunkRandom(new CheckedRandom(0));
        random.setCarverSeed(seed, 0, 0);
        return new Structure.Context(world.getRegistryManager(), generator, generator.getBiomeSource(), world.getChunkManager().getNoiseConfig(),
                world.getStructureTemplateManager(), random, seed, chunk, height, biome -> true);
    }

    // Underground parts get cut short where the ground is thin, so use whichever version has more pieces
    static Assembled fullest(ServerWorld world, Structure structure, long seed, ChunkPos chunk) {
        StructureStart start = assemble(world, world.getChunkManager().getChunkGenerator(), structure, seed, world, chunk);
        Structure free = freeStanding(world, structure);
        // Ground level with the start, so pieces joined by ground height line up
        StructureStart freeStart = free == null ? null
                : assemble(world, new DebugChunkGenerator(world.getRegistryManager().getOrThrow(RegistryKeys.BIOME).getOrThrow(BiomeKeys.PLAINS)), free, seed, ASSEMBLY_HEIGHT, chunk);
        if(freeStart != null && freeStart.getChildren().size() > start.getChildren().size())
            return new Assembled(freeStart, true);
        return new Assembled(start, false);
    }

    // The template first, then what its plugs ask for
    static List<StructurePiece> around(ServerWorld world, Identifier template, long seed, BlockPos at) {
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        StructurePool alone = new StructurePool(pools.getOrThrow(StructurePools.EMPTY), List.of(Pair.of(StructurePoolElement.ofSingle(template.toString()).apply(StructurePool.Projection.RIGID), 1)));
        Structure.Context context = context(world, world.getChunkManager().getChunkGenerator(), seed, world, new ChunkPos(at));
        return StructurePoolBasedGenerator.generate(context, RegistryEntry.of(alone), Optional.empty(), JigsawStructure.MAX_GENERATION_DEPTH, at, false, Optional.empty(),
                new JigsawStructure.MaxDistanceFromCenter(JigsawStructure.MAX_SIZE), StructurePoolAliasLookup.EMPTY, JigsawStructure.DEFAULT_DIMENSION_PADDING, StructureLiquidSettings.IGNORE_WATERLOGGING)
                .map(found -> found.generate().toList().pieces()).orElse(List.of());
    }

    // Starts at a fixed height mid-world with room above and below. Null for structures without a start height or that can't be written back
    private static @Nullable Structure freeStanding(ServerWorld world, Structure structure) {
        JsonObject data = encoded(world, structure);
        if(data == null || !data.has(START_HEIGHT_KEY))
            return null;
        JsonObject height = new JsonObject();
        height.addProperty("absolute", GROUND_Y);
        data.add(START_HEIGHT_KEY, height);
        data.remove(PROJECT_TO_HEIGHTMAP_KEY);
        RegistryOps<JsonElement> ops = world.getRegistryManager().getOps(JsonOps.INSTANCE);
        return Structure.STRUCTURE_CODEC.parse(ops, data).result().orElse(null);
    }

    // Null if it can't be written back
    static @Nullable JsonObject encoded(ServerWorld world, Structure structure) {
        RegistryOps<JsonElement> ops = world.getRegistryManager().getOps(JsonOps.INSTANCE);
        return Structure.STRUCTURE_CODEC.encodeStart(ops, structure).result().filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject).orElse(null);
    }

    static boolean offers(StructurePool pool, Identifier template) {
        return pool.getElementWeights().stream().anyMatch(weighted -> templatesOf(weighted.getFirst()).contains(template));
    }

    static List<Identifier> templatesOf(StructurePoolElement element) {
        List<Identifier> templates = new ArrayList<>();
        if(element instanceof SinglePoolElement single)
            templates.add(single.getIdOrThrow());
        else if(element instanceof ListPoolElement list)
            list.getElements().forEach(inner -> templates.addAll(templatesOf(inner)));
        return templates;
    }
}
