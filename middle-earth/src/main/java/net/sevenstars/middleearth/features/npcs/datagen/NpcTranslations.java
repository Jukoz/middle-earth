package net.sevenstars.middleearth.features.npcs.datagen;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.sevenstars.middleearth.features.npcs.settlement.BedTags;
import net.sevenstars.middleearth.features.npcs.settlement.Nest;

// The npc feature's own text: the bed tag commands, the tagging wand and its dialogs
public class NpcTranslations {
    public static void generate(FabricLanguageProvider.TranslationBuilder builder) {
        builder.add(BedTags.key("not_bed"), "There is no bed at %s");
        builder.add(BedTags.key("untagged"), "The bed at %s has no tag. Give it a place and nest with set first");
        builder.add(BedTags.key("not_marker"), "There is no structure marker at %s");
        builder.add(BedTags.key("unknown"), "Nothing is registered as %s");
        builder.add(BedTags.key("no_nest"), "%s has no nest %s");
        builder.add(BedTags.key("no_link"), "The bed has no link to %s");
        builder.add(BedTags.key("show"), "Bed %s: %s, links %s");
        builder.add(BedTags.key("show_watch"), ", watch %s");
        builder.add(BedTags.key("show_class"), ", class %s");
        builder.add(BedTags.key("cleared"), "Removed the tag from the bed at %s");
        builder.add(BedTags.key("marker"), "The marker at %s is now %s");
        builder.add(BedTags.key("check"), "%s of %s beds within %s blocks need attention. Click one to teleport there");
        builder.add(BedTags.key("check_none"), "All %s beds within %s blocks are tagged and linked");
        builder.add(BedTags.key("check_untagged"), "untagged: nobody will live here");
        builder.add(BedTags.key("check_unusable"), "%s: nobody will live here, %s");
        builder.add(BedTags.key("check_no_links"), "%s has no links: nowhere to work");
        builder.add(BedTags.key("check_more"), "...and %s more");
        builder.add(BedTags.key("too_far"), "Too far from the bed: a link must be within %s blocks");
        builder.add(BedTags.key("already_linked"), "The bed already has a link to %s");
        builder.add(BedTags.key("foreign_class"), "Note: none of %2$s's nests roll %1$s. It will still spawn here as an override");
        builder.add(BedTags.key("wand.not_allowed"), "The wand needs creative mode and operator rights");
        builder.add(BedTags.key("wand.cleared"), "Cleared bed %s. Its resident leaves");
        builder.add(BedTags.key("wand.stamped"), "Stamped bed %s: %s");
        builder.add(BedTags.key("wand.selected"), "Selected %s: %s. Click again to edit");
                builder.add(BedTags.key("wand.body_no_links"), "No links: this %s has nowhere to work. Close this and click its workstation with the wand");
        builder.add(BedTags.key("wand.body_class"), "Class override: %s");
        builder.add(BedTags.key("class_dropped"), "Dropped the class override %s: the new place never rolls it");
        builder.add(BedTags.key("wand.reset"), "Wand reset: no bed selected, no stamp");
        builder.add(BedTags.key("wand.select_first"), "Click a bed with the wand first");
        builder.add(BedTags.key("wand.link_untagged"), "Bed %s has no tag yet. Tag it before linking");
        builder.add(BedTags.key("wand.linked"), "Linked %s at %s to bed %s");
        builder.add(BedTags.key("wand.unlinked"), "Unlinked %s at %s from bed %s");
        builder.add(BedTags.key("wand.status_bed"), "Bed %s: %s");
        builder.add(BedTags.key("wand.status_no_bed"), "No bed selected");
        builder.add(BedTags.key("wand.status_stamp"), "Stamp: %s");
        builder.add(BedTags.key("wand.status_no_stamp"), "No stamp");
        builder.add(BedTags.key("wand.untagged_short"), "untagged");
        builder.add(BedTags.key("wand.selection_far"), "The selected bed is too far away to edit. Go back to it, or click another");
        builder.add(BedTags.key("wand.title"), "Bed %s");
        builder.add(BedTags.key("wand.body_untagged"), "Untagged. Pick a place, then a nest");
        builder.add(BedTags.key("wand.body_links"), "Links: %s");
        builder.add(BedTags.key("wand.body_unusable"), "Nobody will live here: %s");
        builder.add(BedTags.key("wand.none"), "none");
        builder.add(BedTags.key("wand.button_place"), "Place: %s");
        builder.add(BedTags.key("wand.button_nest"), "Nest: %s");
                builder.add(BedTags.key("wand.button_job"), "Job: %s");
        builder.add(BedTags.key("wand.button_watch"), "Watch: %s");
        builder.add(BedTags.key("wand.watch_hint"), "Which of the two shifts a guard keeps. Click to change");
        builder.add(BedTags.key("wand.button_clear"), "Clear tag");
        builder.add(BedTags.key("wand.button_forget"), "Forget stamp");
        builder.add(BedTags.key("wand.forget_hint"), "Untagged beds you click will open this window instead of taking the stamp");
        builder.add(BedTags.key("wand.done"), "Done");
        builder.add(BedTags.key("wand.back"), "Back");
        builder.add(BedTags.key("wand.pick_place"), "Pick a place");
        builder.add(BedTags.key("wand.pick_nest"), "Pick a nest: who lives in this bed");
        builder.add(BedTags.key("wand.pick_job"), "Pick a job: what they do");
        for(Nest nest : Nest.values())
            builder.add(BedTags.key("nest." + nest.asString()), nest.hint());
    }
}
