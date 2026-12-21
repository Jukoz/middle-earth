package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.ItemStackArgumentType;
import net.minecraft.item.Item;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.features.world.economy.Coins;
import net.sevenstars.middleearth.features.world.economy.ItemValues;
import net.sevenstars.middleearth.features.world.economy.Prices;
import net.sevenstars.middleearth.features.world.economy.ValueRollup;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Operator commands: /middle_earth price [item] shows the nearest settlement's buy and sell price for an item (the held
 * one if none is given) with every factor; /middle_earth values build runs the recipe roll-up and writes its file.
 */
public final class CommandPrices {
    private CommandPrices() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(literal("price")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(CommandPrices::held)
                        .then(argument("item", ItemStackArgumentType.itemStack(access))
                                .executes(context -> price(context, ItemStackArgumentType.getItemStackArgument(context, "item").getItem()))))
                .then(literal("values")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(literal("build").executes(CommandPrices::build))));
    }

    private static int held(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity player = context.getSource().getPlayer();
        if (player == null || player.getMainHandStack().isEmpty()) {
            context.getSource().sendError(Text.literal("Name an item or hold one."));
            return 0;
        }
        return price(context, player.getMainHandStack().getItem());
    }

    private static int price(CommandContext<ServerCommandSource> context, Item item) {
        ServerCommandSource source = context.getSource();
        String name = item.getName().getString();
        ItemValues values = ItemValues.get();
        if (!values.tradable(item)) {
            String why = ItemValues.coinValue(item) > 0 ? "is money, not goods" : values.unsellable(item) ? "can't be traded" : "has no base value";
            source.sendFeedback(() -> Text.literal(name + " " + why + "."), false);
            return 0;
        }
        List<SettlementRecord> around = CommandSettlement.sorted(source.getWorld(), BlockPos.ofFloored(source.getPosition()));
        if (around.isEmpty()) {
            source.sendFeedback(() -> Text.literal("%s: base value %.2f copper; no settlement records within about 512 blocks.".formatted(
                    name, values.value(item).getAsDouble())), false);
            return 1;
        }
        SettlementRecord record = around.getFirst();
        Prices.Inputs inputs = Prices.Inputs.of(source.getServer());
        Optional<Prices.Quote> buy = Prices.quote(inputs, record, item, Prices.Side.BUY);
        Optional<Prices.Quote> sell = Prices.quote(inputs, record, item, Prices.Side.SELL);
        if (buy.isEmpty() || sell.isEmpty())
            return 0;
        Prices.Parts parts = buy.get().parts();
        source.sendFeedback(() -> Text.literal("%s at %s: buy %d for %s (tax %s), sell %d for %s".formatted(name, CommandSettlement.label(record),
                buy.get().lot(), Coins.format(buy.get().copper()), Coins.format(buy.get().tax()), sell.get().lot(), Coins.format(sell.get().copper()))), false);
        source.sendFeedback(() -> Text.literal("  base %.2f x faction %.2f x supply %.2f x trade %.3f x standing %.2f x war %.2f = %.2f copper each".formatted(
                parts.base(), parts.faction(), parts.supply(), parts.nudge(), parts.standing(), parts.war(), parts.unit())), false);
        Settlements.markChanged(source.getWorld(), record);
        return 1;
    }

    private static int build(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        try {
            var written = ValueRollup.build(source.getServer());
            source.sendFeedback(() -> Text.literal("Computed %d item values into %s".formatted(written.getValue(), written.getKey())), true);
            return written.getValue();
        } catch (IOException e) {
            source.sendError(Text.literal("Couldn't write the values: " + e.getMessage()));
            return 0;
        }
    }
}
