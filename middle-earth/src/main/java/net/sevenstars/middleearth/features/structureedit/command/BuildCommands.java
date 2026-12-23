package net.sevenstars.middleearth.features.structureedit.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.BuildSectionEditing;
import net.sevenstars.middleearth.features.structureedit.server.PlugJoins;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.identifier;
import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.say;

class BuildCommands {
    static int create(CommandContext<ServerCommandSource> context, Vec3i size, boolean plug) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Identifier id = identifier(context, CommandStructureEdit.TEMPLATE);
        BuildSections.Section made = BuildSectionEditing.createInFront(player, id, size);
        BlockPos entrance = plug ? PlugJoins.entrance(player.getEntityWorld(), made, player.getHorizontalFacing().getOpposite()) : null;
        say(context, "New build %s: a box of %dx%dx%d from %d, %d, %d, its structure block at %s%s. /structedit save writes it", id, size.getX(), size.getY(), size.getZ(),
                made.box().getMinX(), made.box().getMinY(), made.box().getMinZ(), made.block().toShortString(),
                entrance == null ? "" : ", and a plug named %s at %s".formatted(id, entrance.toShortString()));
        return 1;
    }

    static int remove(CommandContext<ServerCommandSource> context, @Nullable Identifier name) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ServerWorld world = player.getEntityWorld();
        List<BuildSections.Section> near = BuildSections.near(world, player.getBlockPos());
        BuildSections.Section section = name == null ? EditTarget.at(near.stream(), player.getBlockPos())
                : near.stream().filter(found -> found.template().equals(name)).findFirst().orElse(null);
        if(section == null)
            throw StructureEditing.refuse(Text.literal(name == null ? "You stand in no section. /structedit remove <name> takes one away by its name" : "No section %s is near".formatted(name)));
        BuildSectionEditing.remove(world, section);
        say(context, "%s is no section any more. What was built in it stands, and a file it was saved to is kept", section.template());
        return 1;
    }

    static int noClip(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if(!player.isCreative())
            throw StructureEditing.refuse(Text.literal("Passing through blocks is for creative mode"));
        boolean on = StructureEditing.toggleNoClip(player);
        if(on) {
            player.getAbilities().flying = true;
            player.sendAbilitiesUpdate();
        }
        say(context, on ? "You pass through blocks now, flying. /structedit noclip again to stop" : "Blocks are solid to you again");
        return 1;
    }
}
