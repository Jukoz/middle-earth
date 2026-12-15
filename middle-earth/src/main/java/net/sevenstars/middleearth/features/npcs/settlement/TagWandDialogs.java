package net.sevenstars.middleearth.features.npcs.settlement;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.dialog.AfterAction;
import net.minecraft.dialog.DialogActionButtonData;
import net.minecraft.dialog.DialogButtonData;
import net.minecraft.dialog.DialogCommonData;
import net.minecraft.dialog.action.SimpleDialogAction;
import net.minecraft.dialog.body.DialogBody;
import net.minecraft.dialog.body.PlainMessageDialogBody;
import net.minecraft.dialog.type.Dialog;
import net.minecraft.dialog.type.MultiActionDialog;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// The wand's dialogs: the selected bed's, and a picker for its place, nest and job. They are vanilla's, sent by the server; each button
// comes back as a custom action naming a WandAction, which needs no command and no confirmation
public class TagWandDialogs {
    public static final Identifier ACTION = MiddleEarth.id("bed_tag_wand");
    private static final String NONE = "none";
    private static final int PICKER_WIDTH = 100;

    enum WandAction implements StringIdentifiable {
        MENU, PICK_PLACE, PICK_NEST, PICK_JOB, PLACE, NEST, JOB, WATCH, CLEAR, FORGET;

        static final Codec<WandAction> CODEC = StringIdentifiable.createCodec(WandAction::values);

        @Override
        public String asString() {
            return name().toLowerCase();
        }
    }

    private static String key(String name) {
        return TagWand.key(name);
    }

    static void open(ServerPlayerEntity player, ServerWorld world) {
        dialogFor(player, world).ifPresent(dialog -> player.openDialog(RegistryEntry.of(dialog)));
    }

    // The selected bed: what it is, and a button for each thing to change
    public static Optional<Dialog> dialogFor(ServerPlayerEntity player, ServerWorld world) {
        BlockEntity bed = TagWand.selected(player).map(world::getBlockEntity).orElse(null);
        if(bed == null)
            return Optional.empty();
        TagWand.Session session = TagWand.session(player);
        Optional<BedTag> tag = BedTags.tag(bed);
        List<Text> body = new ArrayList<>();
        List<DialogActionButtonData> buttons = new ArrayList<>();
        if(tag.isEmpty()) {
            body.add(Text.translatable(key("body_untagged")));
            buttons.add(button(Text.translatable(key("button_place"), session.placing.map(BedTags::pretty).orElse("-")), WandAction.PICK_PLACE));
            buttons.add(session.placing.isEmpty() ? button(Text.translatable(key("button_nest_first")), WandAction.PICK_PLACE)
                    : button(Text.translatable(key("button_nest"), "-"), WandAction.PICK_NEST));
        } else {
            BedTag value = tag.get();
            List<String> links = BedTags.links(bed, value).stream().map(BlockPos::toShortString).toList();
            if(BedTags.placeExists(world.getRegistryManager(), value)) {
                body.add(Text.literal(BedTags.summary(value)).formatted(Formatting.GREEN));
                body.add(nestHint(value.word()).copy().formatted(Formatting.GRAY));
            } else
                body.add(Text.translatable(key("body_unknown_place"), value.place().getValue().toString()).formatted(Formatting.RED));
            body.add(Text.translatable(key("body_links"), links.isEmpty() ? Text.translatable(key("none")) : Text.literal(String.join("  |  ", links))));
            if(BedTags.needsLinks(world.getRegistryManager(), value))
                body.add(Text.translatable(key("body_no_links"), BedTags.pretty(value.job().get())).formatted(Formatting.GOLD));
            value.npcClass().ifPresent(npcClass -> body.add(Text.translatable(key("body_class"), BedTags.pretty(npcClass)).formatted(Formatting.GRAY)));
            buttons.add(button(Text.translatable(key("button_place"), BedTags.pretty(session.placing.orElse(value.place()))), WandAction.PICK_PLACE));
            buttons.add(button(Text.translatable(key("button_nest"), value.word()), Optional.of(nestHint(value.word())), WandAction.PICK_NEST, "", DialogButtonData.DEFAULT_WIDTH));
            buttons.add(button(Text.translatable(key("button_job"), value.job().map(BedTags::pretty).orElse(NONE)), WandAction.PICK_JOB));
            buttons.add(button(Text.translatable(key("button_watch"), value.watch().map(BedTag.Watch::asString).orElse(NONE)), Optional.of(Text.translatable(key("watch_hint"))),
                    WandAction.WATCH, "", DialogButtonData.DEFAULT_WIDTH));
            buttons.add(button(Text.translatable(key("button_clear")).formatted(Formatting.RED), WandAction.CLEAR));
        }
        if(session.stamp.isPresent())
            buttons.add(button(Text.translatable(key("button_forget")), Optional.of(Text.translatable(key("forget_hint"))), WandAction.FORGET, "", DialogButtonData.DEFAULT_WIDTH));
        DialogActionButtonData done = new DialogActionButtonData(new DialogButtonData(Text.translatable(key("done")), DialogButtonData.DEFAULT_WIDTH), Optional.empty());
        return Optional.of(dialog(Text.translatable(key("title"), bed.getPos().toShortString()), body, buttons, 2, done));
    }

    // One button per choice, the current one marked; Back returns to the bed
    private static void picker(ServerPlayerEntity player, String title, List<String> values, Optional<String> current, WandAction action, List<Text> labels, List<Optional<Text>> tooltips) {
        List<DialogActionButtonData> buttons = new ArrayList<>();
        for(int i = 0; i < values.size(); i++) {
            Text label = current.filter(values.get(i)::equals).isPresent() ? Text.literal("> ").append(labels.get(i)).formatted(Formatting.GOLD) : labels.get(i);
            buttons.add(button(label, tooltips.get(i), action, values.get(i), PICKER_WIDTH));
        }
        player.openDialog(RegistryEntry.of(dialog(Text.translatable(key(title)), List.of(), buttons, 3, button(Text.translatable(key("back")), WandAction.MENU))));
    }

    // Vanilla disconnects the player over a dialog with no buttons, so an empty one gets an exit button
    private static Dialog dialog(Text title, List<Text> body, List<DialogActionButtonData> buttons, int columns, DialogActionButtonData exit) {
        List<DialogBody> lines = body.stream().<DialogBody>map(line -> new PlainMessageDialogBody(line, PlainMessageDialogBody.DEFAULT_WIDTH)).toList();
        DialogCommonData common = new DialogCommonData(title, Optional.empty(), true, false, AfterAction.CLOSE, lines, List.of());
        return buttons.isEmpty() ? new MultiActionDialog(common, List.of(exit), Optional.empty(), 1) : new MultiActionDialog(common, buttons, Optional.of(exit), columns);
    }

    private static DialogActionButtonData button(Text label, WandAction action) {
        return button(label, Optional.empty(), action, "", DialogButtonData.DEFAULT_WIDTH);
    }

    private static DialogActionButtonData button(Text label, Optional<Text> tooltip, WandAction action, String value, int width) {
        NbtCompound payload = new NbtCompound();
        payload.putString("action", action.asString());
        payload.putString("value", value);
        return new DialogActionButtonData(new DialogButtonData(label, tooltip, width), Optional.of(new SimpleDialogAction(new ClickEvent.Custom(ACTION, Optional.of(payload)))));
    }

    private static Text nestHint(String nest) {
        return Text.translatableWithFallback(BedTags.key("nest." + nest), "");
    }

    private static <T> List<RegistryKey<T>> sorted(Registry<T> registry) {
        return registry.streamKeys().sorted(Comparator.comparing(RegistryKey::getValue)).toList();
    }

    // A wand dialog's button came back. False when the action is not the wand's
    public static boolean action(ServerPlayerEntity player, Identifier id, Optional<NbtElement> payload) {
        if(!id.equals(ACTION))
            return false;
        if(!player.isCreativeLevelTwoOp() || !(payload.orElse(null) instanceof NbtCompound compound))
            return true;
        Optional<WandAction> action = compound.get("action") == null ? Optional.empty() : WandAction.CODEC.parse(NbtOps.INSTANCE, compound.get("action")).result();
        try {
            if(action.isPresent())
                act(player, player.getEntityWorld(), action.get(), compound.getString("value", ""));
        } catch(CommandSyntaxException e) {
            TagWand.say(player, Text.literal(e.getMessage()).formatted(Formatting.RED));
        }
        return true;
    }

    private static void act(ServerPlayerEntity player, ServerWorld world, WandAction action, String value) throws CommandSyntaxException {
        TagWand.Session session = TagWand.session(player);
        BlockEntity bed = TagWand.selectedBed(player);
        Optional<BedTag> tag = BedTags.tag(bed);
        var places = world.getRegistryManager().getOrThrow(DynamicRegistriesME.PLACE);
        // The place just picked, or the bed's if it still exists
        Optional<RegistryKey<Place>> place = session.placing.or(() -> tag.map(BedTag::place)).filter(places::contains);
        switch(action) {
            case MENU -> open(player, world);
            case PICK_PLACE -> {
                List<RegistryKey<Place>> keys = sorted(places);
                picker(player, "pick_place", keys.stream().map(key -> key.getValue().toString()).toList(),
                        place.map(key -> key.getValue().toString()), WandAction.PLACE,
                        keys.stream().<Text>map(key -> Text.literal(BedTags.pretty(key))).toList(), keys.stream().<Optional<Text>>map(key -> Optional.empty()).toList());
            }
            case PICK_NEST -> {
                if(place.isEmpty()) {
                    act(player, world, WandAction.PICK_PLACE, "");
                    return;
                }
                List<String> nests = places.getValueOrThrow(place.get()).nests().keySet().stream().sorted().toList();
                Optional<String> current = session.placing.isEmpty() ? tag.map(BedTag::word) : Optional.empty();
                picker(player, "pick_nest", nests, current, WandAction.NEST, nests.stream().<Text>map(Text::literal).toList(), nests.stream().map(nest -> Optional.of(nestHint(nest))).toList());
            }
            case PICK_JOB -> {
                if(tag.isEmpty()) {
                    act(player, world, WandAction.PICK_PLACE, "");
                    return;
                }
                List<RegistryKey<NpcJob>> jobs = sorted(world.getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_JOB));
                List<String> values = new ArrayList<>(List.of(NONE));
                List<Text> labels = new ArrayList<>(List.of(Text.literal(NONE)));
                jobs.forEach(job -> {
                    values.add(job.getValue().toString());
                    labels.add(Text.literal(BedTags.pretty(job)));
                });
                picker(player, "pick_job", values, Optional.of(tag.get().job().map(job -> job.getValue().toString()).orElse(NONE)), WandAction.JOB,
                        labels, values.stream().<Optional<Text>>map(job -> Optional.empty()).toList());
            }
            case PLACE -> {
                RegistryKey<Place> picked = RegistryKey.of(DynamicRegistriesME.PLACE, Identifier.of(value));
                // A tagged bed whose nest the new place also has moves straight over; otherwise its nest is picked next, and it keeps its tag till then
                if(tag.isPresent() && places.getOptionalValue(picked).filter(found -> found.nests().containsKey(tag.get().word())).isPresent()) {
                    changed(player, world, bed, BedTags.place(world, bed, picked, tag.get().word()));
                    open(player, world);
                } else {
                    session.placing = Optional.of(picked);
                    act(player, world, WandAction.PICK_NEST, "");
                }
            }
            case NEST -> {
                if(place.isEmpty()) {
                    act(player, world, WandAction.PICK_PLACE, "");
                    return;
                }
                session.placing = Optional.empty();
                changed(player, world, bed, BedTags.place(world, bed, place.get(), value));
                open(player, world);
            }
            case JOB -> {
                Optional<RegistryKey<NpcJob>> job = value.equals(NONE) ? Optional.empty() : Optional.of(RegistryKey.of(DynamicRegistriesME.NPC_JOB, Identifier.of(value)));
                changed(player, world, bed, BedTags.edit(bed, old -> old.withJob(job)));
                open(player, world);
            }
            case WATCH -> {
                BedTags.edit(bed, old -> old.withWatch(next(old.watch())));
                open(player, world);
            }
            case CLEAR -> {
                BedTags.clear(bed);
                open(player, world);
            }
            case FORGET -> {
                session.stamp = Optional.empty();
                open(player, world);
            }
        }
    }

    // None, then the first watch, then the second
    private static Optional<BedTag.Watch> next(Optional<BedTag.Watch> watch) {
        return watch.isEmpty() ? Optional.of(BedTag.Watch.FIRST) : watch.get() == BedTag.Watch.FIRST ? Optional.of(BedTag.Watch.SECOND) : Optional.empty();
    }

    // The bed's tag was set from the dialog: it becomes the stamp, and a class override its new place never rolls goes, and the builder is told
    private static void changed(ServerPlayerEntity player, ServerWorld world, BlockEntity bed, BedTag tag) throws CommandSyntaxException {
        TagWand.session(player).stamp = TagWand.Stamp.of(world, tag);
        if(tag.npcClass().isPresent() && !BedTags.rolls(world.getRegistryManager(), tag.place(), tag.npcClass().get())) {
            BedTags.edit(bed, old -> old.withClass(Optional.empty()));
            TagWand.say(player, Text.translatable(key("class_dropped"), BedTags.pretty(tag.npcClass().get())).formatted(Formatting.GOLD));
        }
    }
}
