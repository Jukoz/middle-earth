package net.sevenstars.middleearth.features.world.fellowship;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Fellowship;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Member;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Result;

import java.util.function.BiConsumer;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * /fellowship (shows yours), invite, accept, decline, leave, remove, leader, disband and chat, plus /f message for
 * fellowship chat. Open to every player; the fellowship screen and invite messages run these too.
 */
public final class FellowshipCommands {
    private FellowshipCommands() {}

    private static final SuggestionProvider<ServerCommandSource> MEMBERS = (context, builder) -> {
        ServerPlayerEntity player = context.getSource().getPlayer();
        Fellowship fellowship = player == null ? null : Fellowships.book().of(player.getUuid());
        return CommandSource.suggestMatching(fellowship == null ? java.util.List.of()
                : fellowship.members().stream().map(m -> m.name).toList(), builder);
    };

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(literal("fellowship")
                .executes(FellowshipCommands::show)
                .then(literal("invite").then(argument("player", EntityArgumentType.player())
                        .executes(c -> {
                            Fellowships.invite(c.getSource().getPlayerOrThrow(), EntityArgumentType.getPlayer(c, "player"));
                            return 1;
                        })))
                .then(literal("accept").then(argument("name", StringArgumentType.word()).executes(c -> answer(c, Fellowships::accept))))
                .then(literal("decline").then(argument("name", StringArgumentType.word()).executes(c -> answer(c, Fellowships::decline))))
                .then(literal("leave").executes(c -> {
                    Fellowships.leave(c.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(literal("remove").then(argument("name", StringArgumentType.word()).suggests(MEMBERS).executes(c -> {
                    Fellowships.remove(c.getSource().getPlayerOrThrow(), StringArgumentType.getString(c, "name"));
                    return 1;
                })))
                .then(literal("leader").then(argument("name", StringArgumentType.word()).suggests(MEMBERS).executes(c -> {
                    Fellowships.makeLeader(c.getSource().getPlayerOrThrow(), StringArgumentType.getString(c, "name"));
                    return 1;
                })))
                .then(literal("disband").executes(c -> {
                    Fellowships.disband(c.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(literal("chat").executes(c -> {
                    Fellowships.toggleChat(c.getSource().getPlayerOrThrow());
                    return 1;
                })));
        dispatcher.register(literal("f").then(argument("message", StringArgumentType.greedyString()).executes(c -> {
            Fellowships.chat(c.getSource().getPlayerOrThrow(), StringArgumentType.getString(c, "message"));
            return 1;
        })));
    }

    // accept and decline name the inviter, who must still be online
    private static int answer(CommandContext<ServerCommandSource> context, BiConsumer<ServerPlayerEntity, ServerPlayerEntity> action) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        String name = StringArgumentType.getString(context, "name");
        ServerPlayerEntity inviter = context.getSource().getServer().getPlayerManager().getPlayer(name);
        if (inviter == null) {
            Fellowships.report(player, Result.NO_INVITE, name);
            return 0;
        }
        action.accept(player, inviter);
        return 1;
    }

    private static int show(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Fellowship fellowship = Fellowships.book().of(player.getUuid());
        if (fellowship == null) {
            Fellowships.report(player, Result.NOT_MEMBER, "");
            return 0;
        }
        player.sendMessage(Text.translatable(Fellowships.KEY + "list", fellowship.size(), FellowshipBook.MAX_MEMBERS), false);
        for (Member member : fellowship.members())
            player.sendMessage(Text.literal("  " + member.name)
                    .append(member.id.equals(fellowship.leader()) ? Text.literal(" ").append(Text.translatable(Fellowships.KEY + "leader_tag")) : Text.empty())
                    .append(member.online() ? Text.empty() : Text.literal(" ").append(Text.translatable(Fellowships.KEY + "offline_tag"))), false);
        return 1;
    }
}
