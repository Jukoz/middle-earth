package net.sevenstars.middleearth.features.structureedit.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;
import net.sevenstars.middleearth.features.structureedit.server.ModSources;
import net.sevenstars.middleearth.features.structureedit.server.PiecePools;
import net.sevenstars.middleearth.features.structureedit.server.PieceProjections;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.identifier;
import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.say;

// These need no player, so the console can run them
class PoolCommands {
    static int projection(CommandContext<ServerCommandSource> context, StructurePool.Projection projection, @Nullable Identifier pool) throws CommandSyntaxException {
        Identifier template = identifier(context, CommandStructureEdit.TEMPLATE);
        String how = projection == StructurePool.Projection.TERRAIN_MATCHING ? "follows the ground" : "is set as it was built";
        PieceProjections.Changed changed;
        try {
            changed = PieceProjections.set(context.getSource().getWorld(), template, projection, pool);
        } catch(IOException e) {
            throw unwritten(e);
        }
        if(changed.live().isEmpty() && changed.written().isEmpty()) {
            say(context, "%s already %s in %s", template, how, pool == null ? "every pool that offers it" : pool);
            return 1;
        }
        StructureEditing.log("%s now %s in the loaded pools %s, wrote %s".formatted(template, how, changed.live(), changed.written()));
        BuilderSync.refreshAll(context.getSource().getServer());
        if(!changed.live().isEmpty())
            say(context, "%s now %s in %s, for what is generated from now on", template, how, changed.live());
        if(!changed.written().isEmpty())
            say(context, "%s %s in %d pool file%s of the mod now", template, how, changed.written().size(), changed.written().size() == 1 ? "" : "s");
        else if(ModSources.find() == null)
            say(context, "Not written to any file: it lasts until this world is closed");
        return 1;
    }

    static int pools(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        Identifier template = identifier(context, CommandStructureEdit.TEMPLATE);
        if(context.getSource().getServer().getStructureTemplateManager().getTemplate(template).isEmpty())
            throw StructureEditing.refuse(Text.literal("No template " + template));
        PiecePools.Result result;
        try {
            result = PiecePools.publish(context.getSource().getWorld(), template);
        } catch(IOException e) {
            throw unwritten(e);
        }
        StructureEditing.log("pools of %s: put in %s of the open world, wrote %s, new %s".formatted(template, result.live(), result.written(), result.created()));
        if(result.live().isEmpty() && result.written().isEmpty())
            say(context, "%s is already in every pool its plugs fit, or no plug asks for it by name", template);
        else
            report(context, template.toString(), result);
        return 1;
    }

    static void report(CommandContext<ServerCommandSource> context, String what, PiecePools.Result result) {
        if(!result.live().isEmpty())
            say(context, "%s is now offered by %s in the open world", what, result.live());
        if(!result.written().isEmpty())
            say(context, "Wrote %d pool file%s", result.written().size(), result.written().size() == 1 ? "" : "s");
        else if(ModSources.find() == null)
            say(context, "Not written to any file: it lasts until this world is closed");
        if(!result.created().isEmpty())
            say(context, "New pools %s are only seen once the world is opened again", result.created());
    }

    // With the settings of a similar structure
    static int newStructure(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        Identifier name = identifier(context, CommandStructureEdit.NAME);
        Identifier template = identifier(context, CommandStructureEdit.TEMPLATE);
        Identifier like = identifier(context, CommandStructureEdit.STRUCTURE);
        List<Path> written;
        try {
            written = ModSources.newStructure(context.getSource().getWorld(), name, template, like);
        } catch(IOException e) {
            throw unwritten(e);
        }
        StructureEditing.log("new structure %s starting from %s, settings of %s, wrote %s".formatted(name, template, like, written));
        say(context, "Wrote the structure %s, starting from %s with the settings of %s, in %d files. Leave the world and open it again, then /structedit test %s. It is in no structure set, so the world does not generate it by itself",
                name, template, like, written.size(), name);
        return 1;
    }

    private static CommandSyntaxException unwritten(IOException e) {
        StructureEditing.log("could not write: " + e);
        return StructureEditing.refuse(Text.literal("Could not write the files: " + e));
    }
}
