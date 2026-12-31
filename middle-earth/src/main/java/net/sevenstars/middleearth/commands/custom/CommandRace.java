package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.sevenstars.middleearth.MiddleEarth;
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
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.playerCommand;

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
        if(race == null) {
            MutableText error = target.named()
                    ? Text.translatable("command.%s.race.get.target.fail".formatted(MiddleEarth.MOD_ID), target.player().getName())
                    : Text.translatable("command.%s.race.get.fail".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(error.withColor(ColorsME.WARNING.color));
            return 0;
        }
        MutableText raceName = race.getFullName().copyContentOnly().withColor(RACE_COLOR);
        MutableText text = target.named()
                ? Text.translatable("command.%s.race.get.target.success".formatted(MiddleEarth.MOD_ID), target.player().getName(), raceName)
                : Text.translatable("command.%s.race.get.success".formatted(MiddleEarth.MOD_ID), raceName);
        context.getSource().sendMessage(text.withColor(ColorsME.SUCCESS.color));
        return 1;
    }

    private static int setRace(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = target.player();
        Identifier raceId = IdentifierArgumentType.getIdentifier(context, RACE_ID);

        Race race = RaceLookup.getRace(player.getEntityWorld(), raceId);
        if(race == null) {
            String key = target.named() ? "command.%s.race.set.target.fail" : "command.%s.race.set.fail";
            source.sendMessage(Text.translatable(key.formatted(MiddleEarth.MOD_ID), raceId.toString()).withColor(ColorsME.WARNING.color));
            return 0;
        }
        RaceUtil.updateRace(player, race);
        MutableText raceName = race.getFullName().copyContentOnly().withColor(RACE_COLOR);
        player.sendMessage(Text.translatable("command.%s.race.set.success".formatted(MiddleEarth.MOD_ID), raceName).withColor(ColorsME.SUCCESS.color));
        if(target.named())
            source.sendMessage(Text.translatable("command.%s.race.set.target.success".formatted(MiddleEarth.MOD_ID), player.getName(), raceName).withColor(ColorsME.SUCCESS.color));
        return 1;
    }

    private static int resetRace(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerPlayerEntity player = target.player();
        RaceUtil.updateRace(player, null);
        player.sendMessage(Text.translatable("command.%s.race.reset.success".formatted(MiddleEarth.MOD_ID)).withColor(ColorsME.SUCCESS.color));
        if(target.named())
            context.getSource().sendMessage(Text.translatable("command.%s.race.reset.target.success".formatted(MiddleEarth.MOD_ID), player.getName()).withColor(ColorsME.SUCCESS.color));
        return 1;
    }
}
