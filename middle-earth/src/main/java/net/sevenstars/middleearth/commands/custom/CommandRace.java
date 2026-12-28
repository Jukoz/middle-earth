package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.suggestions.AllRaceSuggestionProvider;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.opLiteral;

public class CommandRace {
    public static String RACE_BASE_COMMAND = "race";
    private static final String SET = "set";
    private static final String GET = "get";
    private static final String RESET = "reset";
    private static final String PLAYER = "player";
    private static final String RACE_ID = "race_id";
    private static final int RACE_COLOR = ColorsME.WARNING.color;
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [GET]
        CommandUtils.simpleCommand(dispatcher, RACE_BASE_COMMAND, literal(GET)
            .executes(CommandRace::getRace), PLAYER, literal(GET)
            .executes(CommandRace::getTargetRace));

        // [SET]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(opLiteral(RACE_BASE_COMMAND)
                .then(argument(PLAYER, EntityArgumentType.player())
                    .then(literal(SET) // With Player Target
                    .then(argument(RACE_ID, IdentifierArgumentType.identifier())
                    .suggests(new AllRaceSuggestionProvider())
                    .executes(CommandRace::setTargetRace))))
                .then(literal(SET) // Without Target
                .then(argument(RACE_ID, IdentifierArgumentType.identifier())
                .suggests(new AllRaceSuggestionProvider())
                .executes(CommandRace::setRace)))));

        // [RESET]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(opLiteral(RACE_BASE_COMMAND)
                .then(argument(PLAYER, EntityArgumentType.player())
                    .then(literal(RESET) // With Player Target
                    .executes(CommandRace::resetTargetRace)))
                .then(literal(RESET) // Without Target
                .executes(CommandRace::resetRace))));
    }

    private static int getRace(CommandContext<ServerCommandSource> context) {
        if(context.getSource().isExecutedByPlayer()) {
            ServerPlayerEntity playerSource = context.getSource().getPlayer();
            if(playerSource != null){
                Race playerRace = PlayerDataService.getPlayerRace(playerSource, playerSource.getEntityWorld());
                if(playerRace != null){
                    MutableText sourceText = Text.translatable("command.%s.race.get.success".formatted(MiddleEarth.MOD_ID),
                            playerRace.getFullName().copyContentOnly().withColor(RACE_COLOR));
                    playerSource.sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
                    return 0;
                }
                MutableText sourceText = Text.translatable("command.%s.race.get.fail".formatted(MiddleEarth.MOD_ID));
                playerSource.sendMessage(sourceText.withColor(ColorsME.WARNING.color));
            }
        }
        return 0;
    }

    private static int getTargetRace(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity targetPlayer = EntityArgumentType.getPlayer(context, PLAYER);
        PlayerData playerData = StateSaverAndLoader.getPlayerState(targetPlayer);
        if(playerData != null){
            Identifier id = playerData.getRace();
            if(id != null){
                Race race = RaceLookup.getRace(context.getSource().getWorld(), id);
                if(race != null){
                    MutableText sourceText = Text.translatable("command.%s.race.get.target.success".formatted(MiddleEarth.MOD_ID), targetPlayer.getName(),
                            race.getFullName().copyContentOnly().withColor(RACE_COLOR));
                    context.getSource().sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
                    return 0;
                }
            }
        }
        MutableText sourceText = Text.translatable("command.%s.race.get.target.fail".formatted(MiddleEarth.MOD_ID), targetPlayer.getName());
        context.getSource().sendMessage(sourceText.withColor(ColorsME.WARNING.color));
        return 0;
    }

    private static int setRace(CommandContext<ServerCommandSource> context) {
        if(context.getSource().isExecutedByPlayer()) {
            Identifier raceId = IdentifierArgumentType.getIdentifier(context, RACE_ID);
            ServerPlayerEntity source = context.getSource().getPlayer();

            Race race = RaceLookup.getRace(source.getEntityWorld(), raceId);
            if(race != null){
                RaceUtil.updateRace(source, race);
                MutableText sourceText = Text.translatable("command.%s.race.set.success".formatted(MiddleEarth.MOD_ID),
                        race.getFullName().copyContentOnly().withColor(RACE_COLOR));
                source.sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
                return 0;
            }
            MutableText sourceText = Text.translatable("command.%s.race.set.fail".formatted(MiddleEarth.MOD_ID), raceId.toString());
            source.sendMessage(sourceText.withColor(ColorsME.WARNING.color));
        }
        return 0;
    }

    private static int setTargetRace(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        Identifier raceId = IdentifierArgumentType.getIdentifier(context, RACE_ID);
        ServerPlayerEntity targetPlayer = EntityArgumentType.getPlayer(context, PLAYER);

        Race race = RaceLookup.getRace(targetPlayer.getEntityWorld(), raceId);
        if(race != null){
            RaceUtil.updateRace(targetPlayer, race);
            MutableText targetText = Text.translatable("command.%s.race.set.success".formatted(MiddleEarth.MOD_ID),
                    race.getFullName().copyContentOnly().withColor(RACE_COLOR));
            targetPlayer.sendMessage(targetText.withColor(ColorsME.SUCCESS.color));

            MutableText sourceText = Text.translatable("command.%s.race.set.target.success".formatted(MiddleEarth.MOD_ID), targetPlayer.getName(),
                    race.getFullName().copyContentOnly().withColor(RACE_COLOR));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));

            return 0;
        }
        MutableText sourceText = Text.translatable("command.%s.race.set.target.fail".formatted(MiddleEarth.MOD_ID), raceId.toString());
        context.getSource().sendMessage(sourceText.withColor(ColorsME.WARNING.color));
        return 0;
    }


    private static int resetRace(CommandContext<ServerCommandSource> context) {
        if(context.getSource().isExecutedByPlayer()) {
            ServerPlayerEntity source = context.getSource().getPlayer();

            RaceUtil.updateRace(source, null);
            MutableText sourceText = Text.translatable("command.%s.race.reset.success".formatted(MiddleEarth.MOD_ID));
            source.sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
        }
        return 0;
    }

    private static int resetTargetRace(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity targetPlayer = EntityArgumentType.getPlayer(context, PLAYER);

        RaceUtil.updateRace(targetPlayer, null);

        MutableText sourceText = Text.translatable("command.%s.race.reset.target.success".formatted(MiddleEarth.MOD_ID), targetPlayer.getName());
        context.getSource().sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
        MutableText targetText = Text.translatable("command.%s.race.reset.success".formatted(MiddleEarth.MOD_ID));
        targetPlayer.sendMessage(targetText.withColor(ColorsME.SUCCESS.color));
        return 0;
    }
}
