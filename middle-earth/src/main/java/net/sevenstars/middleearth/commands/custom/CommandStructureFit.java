package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.features.generation.gen.structure.StructureGround;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntBinaryOperator;

/**
 * Dev check for how surface buildings sit: /middle_earth structure_fit survey [radius in chunks]. Plans the structure
 * starts around the player (no blocks are placed) and, for every building, measures the median height of the natural
 * ground over the building's ground row. 0 means it sits on its ground; positive means sunk into it. Writes a report to
 * logs/structure_fit_survey.txt in the game folder.
 */
public class CommandStructureFit {
    private static final int DEFAULT_RADIUS = 16, MAX_RADIUS = 64;
    private static final int FLAG = 1;

    private record Seen(Identifier structure, int x, int y, int z, int offset, boolean onStreet) {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(CommandManager.literal("structure_fit")
                .then(CommandManager.literal("survey")
                .executes(context -> survey(context, DEFAULT_RADIUS))
                .then(CommandManager.argument("radius", IntegerArgumentType.integer(1, MAX_RADIUS))
                .executes(context -> survey(context, IntegerArgumentType.getInteger(context, "radius")))))));
    }

    private static int survey(CommandContext<ServerCommandSource> context, int radius) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        ChunkGenerator generator = world.getChunkManager().getChunkGenerator();
        NoiseConfig noise = world.getChunkManager().getNoiseConfig();
        IntBinaryOperator ground = (x, z) -> generator.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, world, noise) - 1;
        ChunkPos centre = new ChunkPos(net.minecraft.util.math.BlockPos.ofFloored(source.getPosition()));

        List<Seen> seen = new ArrayList<>();
        for (int cx = centre.x - radius; cx <= centre.x + radius; cx++) {
            for (int cz = centre.z - radius; cz <= centre.z + radius; cz++) {
                Chunk chunk = world.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, true);
                if (chunk == null) continue;
                for (Map.Entry<Structure, StructureStart> entry : chunk.getStructureStarts().entrySet()) {
                    StructureTerrainAdaptation adaptation = entry.getKey().getTerrainAdaptation();
                    if (adaptation != StructureTerrainAdaptation.BEARD_BOX && adaptation != StructureTerrainAdaptation.BEARD_THIN) continue;
                    StructureStart start = entry.getValue();
                    if (!start.hasChildren()) continue;
                    Identifier id = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getId(entry.getKey());
                    for (StructureGround.Building building : StructureGround.buildings(start.getChildren())) {
                        int offset = StructureGround.medianOffset(ground, building);
                        if (offset == Integer.MIN_VALUE) continue;
                        PoolStructurePiece first = building.pieces().getFirst();
                        BlockBox box = first.getBoundingBox();
                        seen.add(new Seen(id, box.getCenter().getX(), StructureGround.groundY(first), box.getCenter().getZ(), offset, building.onStreet()));
                    }
                }
            }
        }

        StringBuilder report = new StringBuilder();
        report.append("Structure fit survey, radius %d chunks around %d %d. Offset = median natural ground over the building's ground row (+ sunk, - raised).%n%n"
                .formatted(radius, centre.getCenterX(), centre.getCenterZ()));
        Map<Identifier, List<Seen>> byStructure = new TreeMap<>();
        for (Seen s : seen) byStructure.computeIfAbsent(s.structure(), id -> new ArrayList<>()).add(s);
        int flagged = 0;
        for (Map.Entry<Identifier, List<Seen>> entry : byStructure.entrySet()) {
            List<Seen> list = entry.getValue();
            double mean = list.stream().mapToInt(s -> Math.abs(s.offset())).average().orElse(0);
            Seen worst = list.stream().max(Comparator.comparingInt(s -> Math.abs(s.offset()))).orElseThrow();
            long off = list.stream().filter(s -> Math.abs(s.offset()) > FLAG).count();
            flagged += (int) off;
            report.append("%s: %d buildings, mean |offset| %.2f, %d more than %d off, worst %+d at %d %d %d%n"
                    .formatted(entry.getKey(), list.size(), mean, off, FLAG, worst.offset(), worst.x(), worst.y(), worst.z()));
        }
        report.append("%nBuildings more than %d off (worst first):%n".formatted(FLAG));
        seen.stream().filter(s -> Math.abs(s.offset()) > FLAG)
                .sorted(Comparator.comparingInt((Seen s) -> -Math.abs(s.offset())))
                .limit(40)
                .forEach(s -> report.append("  %+d  %s  /tp %d %d %d%s%n".formatted(s.offset(), s.structure(), s.x(), s.y() + 2, s.z(), s.onStreet() ? "  (on a street)" : "")));

        Path file = FabricLoader.getInstance().getGameDir().resolve("logs").resolve("structure_fit_survey.txt");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, report);
        } catch (IOException exception) {
            source.sendError(Text.literal("Couldn't write " + file + ": " + exception.getMessage()));
        }
        int total = seen.size();
        int finalFlagged = flagged;
        source.sendFeedback(() -> Text.literal("Structure fit: %d buildings in %d structures, %d more than %d block off. Report: logs/structure_fit_survey.txt"
                .formatted(total, byStructure.size(), finalFlagged, FLAG)), false);
        return total;
    }
}
