package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.PosArgument;
import net.minecraft.command.argument.Vec3ArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.utils.ColorsME;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

public class CommandDimensionTeleport {
    private static final String TP = "tp";
    private static final String PLAYER = "player";
    private static final String LOCATION = "location";
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        dispatcher.register(CommandManager.literal(CommandRegistryME.BASE_COMMAND)
                .then(CommandUtils.commandGroup(dispatcher, TP)
                .then(CommandUtils.playerGroup(dispatcher, TP)
                .then(CommandManager.argument(LOCATION, Vec3ArgumentType.vec3()).requires(PermissionsME.command(TP, LOCATION))
                .executes(CommandDimensionTeleport::run)))));
    }

    public static int run(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        PosArgument posArgument = Vec3ArgumentType.getPosArgument(context, LOCATION);
        BlockPos coordinates = posArgument.toAbsoluteBlockPos(context.getSource());

        ServerPlayerEntity targettedPlayer = EntityArgumentType.getPlayer(context, PLAYER);

        DimensionRegistryME.teleportPlayerToMe(targettedPlayer, coordinates.toCenterPos());
        DimensionRegistryME.setRespawnPoint(targettedPlayer, coordinates);
        MutableText sourceText = Text.translatable("commands.teleport.success.location.single", targettedPlayer.getName(), coordinates.getX(), coordinates.getY(), coordinates.getZ());
        context.getSource().sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
        return 1;
    }
}
