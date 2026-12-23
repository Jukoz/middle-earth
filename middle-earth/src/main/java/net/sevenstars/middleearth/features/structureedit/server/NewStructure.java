package net.sevenstars.middleearth.features.structureedit.server;

import com.google.gson.JsonObject;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

// With the settings of another structure. In no structure set, so only `test` or a set that lists it generates it
public class NewStructure {
    private static final String STRUCTURES = "worldgen/structure";
    private static final String START_JIGSAW_NAME_KEY = "start_jigsaw_name";

    // Gives the files written. The structure goes last: with its start pool missing the world would not open
    public static List<Path> write(ServerWorld world, Identifier name, Identifier template, Identifier like) throws CommandSyntaxException, IOException {
        ModSources sources = ModSources.find();
        if(sources == null)
            throw StructureEditing.refuse(Text.literal("Structure files are written to the mod's own sources, which this game does not run from. Start it with -D%s=<folder> to have them written there".formatted(ModSources.PROPERTY)));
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
        // Names a plug of the other structure's start piece
        settings.remove(START_JIGSAW_NAME_KEY);

        List<Path> written = new ArrayList<>(PiecePools.add(world, Map.of(template, Set.of(template))).written());
        ModSources.write(file, settings);
        written.add(file);
        return written;
    }
}
