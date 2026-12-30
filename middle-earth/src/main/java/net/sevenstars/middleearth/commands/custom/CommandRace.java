package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.sevenstars.middleearth.commands.CommandTarget;
import net.sevenstars.middleearth.commands.suggestions.AllRaceSuggestionProvider;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.message;
import static net.sevenstars.middleearth.commands.CommandUtils.playerCommand;
import static net.sevenstars.middleearth.commands.CommandUtils.sendChanged;
import static net.sevenstars.middleearth.commands.CommandUtils.sendWarning;

public class CommandRace {
    public static String RACE_BASE_COMMAND = "race";
    private static final String SET = "set";
    private static final String GET = "get";
    private static final String RESET = "reset";
    private static final String RACE_ID = "race_id";
    private static final int RACE_COLOR = ColorsME.WARNING.color;
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [GET]
        playerCommand(dispatcher, RACE_BASE_COMMAND, literal(GET).executes(forPlayer(CommandRace::getRace)));

        // [SET]
        playerCommand(dispatcher, RACE_BASE_COMMAND, literal(SET)
                .then(argument(RACE_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllRaceSuggestionProvider())
                        .executes(forPlayer(CommandRace::setRace))));

        // [RESET]
        playerCommand(dispatcher, RACE_BASE_COMMAND, literal(RESET).executes(forPlayer(CommandRace::resetRace)));
    }

    private static int getRace(CommandContext<ServerCommandSource> context, CommandTarget target) {
        Race race = PlayerDataService.getPlayerRace(target.player(), target.player().getEntityWorld());
        if(race == null)
            return sendWarning(context.getSource(), target, "race.get.fail");
        context.getSource().sendMessage(message(ColorsME.SUCCESS, target, "race.get.success", coloredName(race)));
        return 1;
    }

    private static int setRace(CommandContext<ServerCommandSource> context, CommandTarget target) {
        Identifier raceId = IdentifierArgumentType.getIdentifier(context, RACE_ID);
        ServerPlayerEntity player = target.player();
        Race race = RaceLookup.getRace(player.getEntityWorld(), raceId);
        if(race == null)
            return sendWarning(context.getSource(), new CommandTarget(player, false), "race.set.fail", raceId.toString());
        RaceUtil.updateRace(player, race);
        return sendChanged(context.getSource(), target, "race.set.success", coloredName(race));
    }

    private static int resetRace(CommandContext<ServerCommandSource> context, CommandTarget target) {
        RaceUtil.updateRace(target.player(), null);
        return sendChanged(context.getSource(), target, "race.reset.success");
    }

    private static Text coloredName(Race race) {
        return race.getFullName().copyContentOnly().withColor(RACE_COLOR);
    }
}
