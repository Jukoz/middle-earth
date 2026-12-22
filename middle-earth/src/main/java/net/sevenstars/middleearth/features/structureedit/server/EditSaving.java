package net.sevenstars.middleearth.features.structureedit.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.BuildSections.Section;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// From the world to the template files, the mod's sources and the pools
public class EditSaving {
    // Source is the mod's copy, if the game runs from sources
    public record Written(Identifier template, Path file, @Nullable Path source) {}

    // Uncopied and the pool problem hold what went wrong. Those templates are saved all the same
    public record Result(List<Written> written, List<Identifier> conflicts, List<Identifier> failed, Map<Identifier, String> uncopied, PiecePools.Result pools, @Nullable String poolProblem) {
        public boolean isComplete() {
            return conflicts.isEmpty() && failed.isEmpty() && uncopied.isEmpty() && poolProblem == null;
        }
    }

    // The changed pieces of the open session, and the build of sections around the player
    public static Result save(ServerPlayerEntity player) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        StructureEditSession session = StructureEditSession.ofIn(world, player.getUuid());
        // A box with the name of an open piece is left from when `load` made sections, and would be saved over that piece
        List<Section> sections = BuildSections.buildAround(world, player.getBlockPos()).stream()
                .filter(section -> session == null || session.getPieces().stream().noneMatch(piece -> piece.template().equals(section.template()))).toList();
        if(session == null && sections.isEmpty()) {
            StructureEditSession elsewhere = SessionStore.of(world.getServer()).get(player.getUuid());
            throw StructureEditing.refuse(Text.literal(elsewhere != null ? "%s is open in %s, not here".formatted(elsewhere.getId(), elsewhere.getDimension().getValue())
                    : "No build is near: /structedit new <name> starts one, /structedit piece <template> loads one"));
        }
        return save(world, session, sections);
    }

    // The section the player stands in, under the name from then on
    public static Result saveSection(ServerPlayerEntity player, Identifier name) throws CommandSyntaxException {
        ServerWorld world = player.getEntityWorld();
        List<Section> near = BuildSections.near(world, player.getBlockPos());
        Section own = BuildSections.at(near, player.getBlockPos());
        if(own == null)
            throw StructureEditing.refuse(Text.literal("You stand in no section to save as %s. /structedit save without a name saves what is open and near".formatted(name)));
        boolean renamed = !own.template().equals(name);
        if(renamed)
            BuildSectionEditing.requireFree(world, near, name);
        Result result = save(world, null, List.of(new Section(own.block(), name, own.box())));
        if(renamed && result.failed().isEmpty())
            BuildSectionEditing.rename(world, own, name);
        return result;
    }

    private static Result save(ServerWorld world, @Nullable StructureEditSession session, List<Section> sections) {
        PiecePools.Fits before = PiecePools.fits(world);
        List<Identifier> saved = new ArrayList<>();
        List<Identifier> conflicts = new ArrayList<>();
        List<Identifier> failed = new ArrayList<>();
        // Before the pieces, whose unchanged copies are set down again over the sections cut from them
        for(Section section : sections)
            (BuildSectionEditing.save(world, section) ? saved : failed).add(section.template());
        if(session != null) {
            StructureEditSession.Saved pieces = session.save(world);
            saved.addAll(pieces.written());
            conflicts.addAll(pieces.conflicts());
            failed.addAll(pieces.failed());
        }

        ModSources sources = ModSources.find();
        List<Written> written = new ArrayList<>();
        Map<Identifier, String> uncopied = new LinkedHashMap<>();
        for(Identifier id : saved) {
            Path file = world.getStructureTemplateManager().getTemplatePath(id, ".nbt");
            Path source = null;
            try {
                if(sources != null)
                    source = sources.copyTemplate(id, file);
            } catch(IOException e) {
                uncopied.put(id, e.toString());
            }
            written.add(new Written(id, file, source));
        }

        PiecePools.Result pools = new PiecePools.Result(List.of(), List.of(), List.of());
        String poolProblem = null;
        try {
            // A plug only finds its piece once both are saved
            if(!saved.isEmpty())
                pools = PiecePools.publish(world, before);
        } catch(IOException e) {
            poolProblem = e.toString();
        }
        StructureEditing.log("saved %s, differing copies %s, failed %s, not copied to the sources %s, pools %s%s".formatted(saved, conflicts, failed, uncopied, pools, poolProblem == null ? "" : ", " + poolProblem));
        return new Result(written, conflicts, failed, uncopied, pools, poolProblem);
    }
}
