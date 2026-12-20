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

// The wand's dialogs: the selected bed's, and a picker for its place, nest and job. Vanilla's, sent by the server; a button
// comes back as a custom action naming a WandAction, with no command or confirmation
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
            buttons.add(button(Text.translatable(key("button_place"), "-"), WandAction.PICK_PLACE));
        } else {
            BedTag value = tag.get();
            Optional<String> unusable = BedTags.unusable(world.getRegistryManager(), value);
            List<String> links = BedTags.links(bed, value).stream().map(BlockPos::toShortString).toList();
            body.add(Text.literal(BedTags.summary(value)).formatted(unusable.isEmpty() ? Formatting.GREEN : Formatting.RED));
            body.add(nestHint(value.nest()).copy().formatted(Formatting.GRAY));
            body.add(Text.translatable(key("body_links"), links.isEmpty() ? Text.translatable(key("none")) : Text.literal(String.join("  |  ", links))));
            if(unusable.isPresent())
                body.add(Text.translatable(key("body_unusable"), unusable.get()).formatted(Formatting.RED));
            else if(BedTags.needsLinks(world.getRegistryManager(), value))
                body.add(Text.translatable(key("body_no_links"), BedTags.pretty(value.job().get())).formatted(Formatting.GOLD));
            value.npcClass().ifPresent(npcClass -> body.add(Text.translatable(key("body_class"), BedTags.pretty(npcClass)).formatted(Formatting.GRAY)));
            buttons.add(button(Text.translatable(key("button_place"), BedTags.pretty(value.place())), WandAction.PICK_PLACE));
            buttons.add(button(Text.translatable(key("button_nest"), value.nest().asString()), Optional.of(nestHint(value.nest())), WandAction.PICK_NEST, "", DialogButtonData.DEFAULT_WIDTH));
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

    // Back returns to the bed
    private static void picker(ServerPlayerEntity player, String title, List<DialogActionButtonData> choices) {
        player.openDialog(RegistryEntry.of(dialog(Text.translatable(key(title)), List.of(), choices, 3, button(Text.translatable(key("back")), WandAction.MENU))));
    }

    private static DialogActionButtonData choice(WandAction action, String value, Text label, boolean current) {
        return choice(action, value, label, Optional.empty(), current);
    }

    // The current choice is marked
    private static DialogActionButtonData choice(WandAction action, String value, Text label, Optional<Text> tooltip, boolean current) {
        return button(current ? Text.literal("> ").append(label).formatted(Formatting.GOLD) : label, tooltip, action, value, PICKER_WIDTH);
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

    private static Text nestHint(Nest nest) {
        return Text.translatable(BedTags.key("nest." + nest.asString()));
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
        BlockEntity bed = TagWand.selectedBed(player);
        Optional<BedTag> tag = BedTags.tag(bed);
        Registry<Place> places = world.getRegistryManager().getOrThrow(DynamicRegistriesME.PLACE);
        switch(action) {
            case MENU -> { }
            case PICK_PLACE -> {
                pickPlace(player, places, tag);
                return;
            }
            case PICK_NEST -> {
                if(tag.isEmpty())
                    pickPlace(player, places, tag);
                else
                    pickNest(player, places, tag.get().place(), tag);
                return;
            }
            case PICK_JOB -> {
                if(tag.isEmpty())
                    pickPlace(player, places, tag);
                else
                    pickJob(player, world, tag.get());
                return;
            }
            case PLACE -> {
                RegistryKey<Place> picked = RegistryKey.of(DynamicRegistriesME.PLACE, Identifier.of(value));
                // A tagged bed whose nest the new place also has moves straight over; otherwise its nest is picked next
                Optional<Nest> nest = tag.map(BedTag::nest).filter(kept -> places.getOptionalValue(picked).filter(found -> found.nests().containsKey(kept)).isPresent());
                if(nest.isEmpty()) {
                    pickNest(player, places, picked, tag);
                    return;
                }
                place(player, world, bed, picked, nest.get());
            }
            case NEST -> {
                String[] picked = value.split(" ", 2);
                if(picked.length < 2)
                    throw BedTags.UNKNOWN.create(value);
                place(player, world, bed, RegistryKey.of(DynamicRegistriesME.PLACE, Identifier.of(picked[0])), BedTags.parseNest(picked[1]));
            }
            case JOB -> {
                Optional<RegistryKey<NpcJob>> job = value.equals(NONE) ? Optional.empty() : Optional.of(RegistryKey.of(DynamicRegistriesME.NPC_JOB, Identifier.of(value)));
                TagWand.session(player).stamp = TagWand.stampOf(world, BedTags.edit(bed, old -> old.withJob(job)));
            }
            case WATCH -> BedTags.edit(bed, old -> old.withWatch(next(old.watch())));
            case CLEAR -> BedTags.clear(bed);
            case FORGET -> TagWand.session(player).stamp = Optional.empty();
        }
        open(player, world);
    }

    private static void pickPlace(ServerPlayerEntity player, Registry<Place> places, Optional<BedTag> tag) {
        Optional<RegistryKey<Place>> current = tag.map(BedTag::place);
        picker(player, "pick_place", sorted(places).stream().map(key -> choice(WandAction.PLACE, key.getValue().toString(), Text.literal(BedTags.pretty(key)), current.filter(key::equals).isPresent())).toList());
    }

    // The nests of the picked place. Each choice names the place too, so nothing is kept between the two clicks
    private static void pickNest(ServerPlayerEntity player, Registry<Place> places, RegistryKey<Place> place, Optional<BedTag> tag) {
        Optional<Place> found = places.getOptionalValue(place);
        if(found.isEmpty()) {
            pickPlace(player, places, tag);
            return;
        }
        Optional<Nest> current = tag.filter(value -> value.place().equals(place)).map(BedTag::nest);
        List<Nest> nests = found.get().nests().keySet().stream().sorted(Comparator.comparing(Nest::asString)).toList();
        picker(player, "pick_nest", nests.stream().map(nest -> choice(WandAction.NEST, place.getValue() + " " + nest.asString(), Text.literal(nest.asString()), Optional.of(nestHint(nest)), current.filter(nest::equals).isPresent())).toList());
    }

    private static void pickJob(ServerPlayerEntity player, ServerWorld world, BedTag tag) {
        List<RegistryKey<NpcJob>> jobs = sorted(world.getRegistryManager().getOrThrow(DynamicRegistriesME.NPC_JOB));
        List<DialogActionButtonData> choices = new ArrayList<>(List.of(choice(WandAction.JOB, NONE, Text.literal(NONE), tag.job().isEmpty())));
        jobs.forEach(job -> choices.add(choice(WandAction.JOB, job.getValue().toString(), Text.literal(BedTags.pretty(job)), tag.job().filter(job::equals).isPresent())));
        picker(player, "pick_job", choices);
    }

    // The tag set from the dialog becomes the stamp, and the builder is told of a class override the new place never rolls
    private static void place(ServerPlayerEntity player, ServerWorld world, BlockEntity bed, RegistryKey<Place> place, Nest nest) throws CommandSyntaxException {
        Optional<BedTag> before = BedTags.tag(bed);
        BedTag tag = BedTags.place(world, bed, place, nest);
        TagWand.session(player).stamp = TagWand.stampOf(world, tag);
        BedTags.dropped(before, tag).ifPresent(text -> TagWand.say(player, text));
    }

    // None, then the first watch, then the second
    private static Optional<BedTag.Watch> next(Optional<BedTag.Watch> watch) {
        return watch.isEmpty() ? Optional.of(BedTag.Watch.FIRST) : watch.get() == BedTag.Watch.FIRST ? Optional.of(BedTag.Watch.SECOND) : Optional.empty();
    }
}
