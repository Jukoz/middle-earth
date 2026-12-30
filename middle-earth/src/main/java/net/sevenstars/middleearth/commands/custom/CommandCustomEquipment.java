package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.component.type.DyedColorComponent;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.suggestions.AllBackAttachmentsSuggestionProvider;
import net.sevenstars.middleearth.commands.suggestions.AllHelmetAttachmentsSuggestionProvider;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.dataComponents.BackAttachmentDataComponent;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.items.armor.BackAttachmentItem;
import net.sevenstars.middleearth.item.items.armor.CustomChestplateItem;
import net.sevenstars.middleearth.item.items.armor.CustomHelmetItem;
import net.sevenstars.middleearth.item.items.armor.HelmetAttachmentItem;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsStatesME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.utils.ColorsME;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.Locale;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.commandGroup;

public class CommandCustomEquipment {
    private static final String EQUIPMENT = "equipment";
    private static final String BACK_ATTACHMENT = "back_attachment";
    private static final String HELMET_ATTACHMENT = "helmet_attachment";
    private static final String BACK_ATTACHMENT_VALUE = "back_attachment_value";
    private static final String HELMENT_ATTACHMENT_VALUE = "helmet_attachment_value";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {

        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, EQUIPMENT)
                    .then(literal(BACK_ATTACHMENT).requires(PermissionsME.command(EQUIPMENT, BACK_ATTACHMENT))
                        .then(argument(BACK_ATTACHMENT_VALUE, StringArgumentType.string())
                                .suggests(new AllBackAttachmentsSuggestionProvider())
                                .executes(CommandCustomEquipment::setBackAttachment)))));

        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, EQUIPMENT)
                    .then(literal(HELMET_ATTACHMENT).requires(PermissionsME.command(EQUIPMENT, HELMET_ATTACHMENT))
                        .then(argument(HELMENT_ATTACHMENT_VALUE, StringArgumentType.string())
                                .suggests(new AllHelmetAttachmentsSuggestionProvider())
                                .executes(CommandCustomEquipment::setHelmetAttachment)))));
    }

    private static int setBackAttachment(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        BackAttachmentsME backAttachment = BackAttachmentsME.CODEC.byId(StringArgumentType.getString(context, BACK_ATTACHMENT_VALUE).toLowerCase(Locale.ROOT));
        if (backAttachment == null) {
            MutableText sourceText = Text.translatable("command.%s.back_attachment.fail".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.ALERT.color));
            return 0;
        }

        ItemStack handStack = context.getSource().getPlayerOrThrow().getInventory().getSelectedStack();

        if (handStack.isEmpty()){
            MutableText sourceText = Text.translatable("command.%s.back_attachment.hand_empty".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.WARNING.color));
            return 0;
        }

        if ((handStack.getItem() instanceof CustomChestplateItem || handStack.getItem() instanceof BackAttachmentItem)){
            handStack.set(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(backAttachment));
            MutableText sourceText = Text.translatable("command.%s.back_attachment.success".formatted(MiddleEarth.MOD_ID)).append(Text.translatable("tooltip." + MiddleEarth.MOD_ID + "." + backAttachment.getName()));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
            return 0;
        } else {
            MutableText sourceText = Text.translatable("command.%s.back_attachment.wrong_item".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.WARNING.color));
            return 0;
        }
    }

    private static int setHelmetAttachment(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        HelmetAttachmentsME helmetAttachment = HelmetAttachmentsME.CODEC.byId(StringArgumentType.getString(context, HELMENT_ATTACHMENT_VALUE).toLowerCase(Locale.ROOT));
        if (helmetAttachment == null) {
            MutableText sourceText = Text.translatable("command.%s.helmet_attachment.fail".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.ALERT.color));
            return 0;
        }

        ItemStack handStack = context.getSource().getPlayerOrThrow().getInventory().getSelectedStack();

        if (handStack.isEmpty()){
            MutableText sourceText = Text.translatable("command.%s.helmet_attachment.hand_empty".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.WARNING.color));
            return 0;
        }

        if ((handStack.getItem() instanceof CustomHelmetItem || handStack.getItem() instanceof HelmetAttachmentItem)){
            if (helmetAttachment.getConstantState() == HelmetAttachmentsStatesME.DOWN){
                handStack.set(DataComponentTypesME.HELMET_ATTACHMENT_DATA, new HelmetAttachmentDataComponent(true, helmetAttachment, DyedColorComponent.DEFAULT_COLOR));
            } else if (helmetAttachment.getConstantState() == HelmetAttachmentsStatesME.UP || helmetAttachment.getConstantState() == null){
                handStack.set(DataComponentTypesME.HELMET_ATTACHMENT_DATA, new HelmetAttachmentDataComponent(false, helmetAttachment, DyedColorComponent.DEFAULT_COLOR));
            }
            MutableText sourceText = Text.translatable("command.%s.helmet_attachment.success".formatted(MiddleEarth.MOD_ID)).append(Text.translatable("tooltip." + MiddleEarth.MOD_ID + "." + helmetAttachment.getName()));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
            return 0;
        } else {
            MutableText sourceText = Text.translatable("command.%s.helmet_attachment.wrong_item".formatted(MiddleEarth.MOD_ID));
            context.getSource().sendMessage(sourceText.withColor(ColorsME.WARNING.color));
            return 0;
        }
    }
}
