package net.sevenstars.middleearth.features.structureedit.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.path.PathUtil;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// The mod's own resource folder, which edits are written back to when the game runs from sources
public record ModSources(Path root) {
    public static final String PROPERTY = "middleearth.structedit.sources";
    private static final String SOURCE_RESOURCES = "src/main/resources";
    private static final String TEMPLATES = "structure";
    private static final String STRUCTURES = "worldgen/structure";
    private static final String NBT = ".nbt";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    // -Dmiddleearth.structedit.sources if set (e.g. a datapack), else the mod's sources. Null if neither
    public static @Nullable ModSources find() {
        String named = System.getProperty(PROPERTY);
        if(named != null && !named.isBlank())
            return new ModSources(Path.of(named));
        Path resources = FabricLoader.getInstance().getGameDir().resolve("..").resolve(SOURCE_RESOURCES).normalize();
        return FabricLoader.getInstance().isDevelopmentEnvironment() && isOwnSources(resources) ? new ModSources(resources) : null;
    }

    // A project running the mod from its jar has sources that aren't the mod's
    private static boolean isOwnSources(Path resources) {
        return Files.isDirectory(resources.resolve("data").resolve(MiddleEarth.MOD_ID).resolve(TEMPLATES));
    }

    public static String shown(Path file) {
        Path game = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
        Path project = game.resolve("..").resolve("..").normalize();
        Path whole = file.toAbsolutePath().normalize();
        return (whole.startsWith(project) ? project.relativize(whole) : whole).toString();
    }

    // An id may hold "..", which must not lead out of its folder
    Path file(String folder, Identifier id, String extension) throws IOException {
        Path inside = Path.of("data", id.getNamespace(), folder, id.getPath() + extension);
        if(!PathUtil.isNormal(inside))
            throw new IOException(id + " is no name for a file");
        return root.resolve(inside);
    }

    static void write(Path file, JsonObject json) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(json));
    }

    // Replaces the mod's copy of a template with the saved one, and gives its path
    public Path copyTemplate(Identifier id, Path saved) throws IOException {
        Path target = file(TEMPLATES, id, NBT);
        Files.createDirectories(target.getParent());
        Files.copy(saved, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    // The game reads a world's own copy first, and an old one would be saved over newer sources
    public static void refresh(ServerWorld world, Identifier id) throws CommandSyntaxException {
        StructureTemplateManager manager = world.getStructureTemplateManager();
        ModSources sources = find();
        try {
            Path source = sources == null ? null : sources.file(TEMPLATES, id, NBT);
            if(source != null && Files.isRegularFile(source))
                refresh(source, manager.getTemplatePath(id, NBT));
        } catch (IOException e) {
            throw StructureEditing.refuse(Text.literal("Could not bring %s up to date with the mod's sources: %s".formatted(id, e.getMessage())));
        }
        manager.unloadTemplate(id);
    }

    private static void refresh(Path source, Path own) throws IOException {
        if(Files.exists(own)) {
            if(Files.mismatch(source, own) == -1)
                return;
            // Left by a save that never reached the sources
            if(Files.getLastModifiedTime(own).compareTo(Files.getLastModifiedTime(source)) > 0) {
                StructureEditing.log("kept %s, newer than %s and not the same".formatted(shown(own), shown(source)));
                return;
            }
            StructureEditing.log("replaced %s with the newer %s".formatted(shown(own), shown(source)));
        }
        Files.createDirectories(own.getParent());
        Files.copy(source, own, StandardCopyOption.REPLACE_EXISTING);
    }

    // With the settings of another structure. In no structure set, so only `test` or a set that lists it generates it.
    // Gives the files written. The structure goes last: with its start pool missing the world would not open
    public static List<Path> newStructure(ServerWorld world, Identifier name, Identifier template, Identifier like) throws CommandSyntaxException, IOException {
        ModSources sources = find();
        if(sources == null)
            throw StructureEditing.refuse(Text.literal("Structure files are written to the mod's own sources, which this game does not run from. Start it with -D%s=<folder> to have them written there".formatted(PROPERTY)));
        Registry<Structure> structures = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        Path file = sources.file(STRUCTURES, name, ".json");
        if(Files.exists(file) || structures.containsId(name))
            throw StructureEditing.refuse(Text.literal("There is a structure %s already".formatted(name)));
        if(world.getStructureTemplateManager().getTemplate(template).isEmpty())
            throw StructureEditing.refuse(Text.literal("No template " + template));
        Structure copied = structures.get(like);
        JsonObject settings = copied == null ? null : StructureAssembly.encoded(world, copied);
        if(settings == null || !settings.has(StructureAssembly.START_POOL_KEY))
            throw StructureEditing.refuse(Text.literal("No loaded structure %s made of pools to copy the settings from".formatted(like)));
        settings.addProperty(StructureAssembly.START_POOL_KEY, template.toString());

        List<Path> written = new ArrayList<>(PiecePools.publishStart(world, template).written());
        write(file, settings);
        written.add(file);
        return written;
    }
}
