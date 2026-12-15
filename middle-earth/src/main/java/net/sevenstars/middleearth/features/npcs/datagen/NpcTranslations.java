package net.sevenstars.middleearth.features.npcs.datagen;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.sevenstars.api.enums.LangCategory;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;

// The npc feature's own text: the bed tag commands, the tagging wand and its dialogs
public class NpcTranslations {
    public static void generate(FabricLanguageProvider.TranslationBuilder builder) {
        builder.add(of("npc_tag.not_bed"), "There is no bed at %s");
        builder.add(of("npc_tag.untagged"), "The bed at %s has no tag. Give it a place and nest with set first");
        builder.add(of("npc_tag.not_marker"), "There is no structure marker at %s");
        builder.add(of("npc_tag.unknown"), "Nothing is registered as %s");
        builder.add(of("npc_tag.no_nest"), "%s has no nest %s");
        builder.add(of("npc_tag.no_link"), "The bed has no link to %s");
        builder.add(of("npc_tag.show"), "Bed %s: %s, links %s");
        builder.add(of("npc_tag.show_watch"), ", watch %s");
        builder.add(of("npc_tag.show_class"), ", class %s");
        builder.add(of("npc_tag.cleared"), "Removed the tag from the bed at %s");
        builder.add(of("npc_tag.marker"), "The marker at %s is now %s");
        builder.add(of("npc_tag.check"), "%s of %s beds within %s blocks need attention. Click one to teleport there");
        builder.add(of("npc_tag.check_none"), "All %s beds within %s blocks are tagged and linked");
        builder.add(of("npc_tag.check_untagged"), "untagged: nobody will live here");
        builder.add(of("npc_tag.check_no_links"), "%s has no links: nowhere to work");
        builder.add(of("npc_tag.check_more"), "...and %s more");
        builder.add(of("npc_tag.too_far"), "Too far from the bed: a link must be within %s blocks");
        builder.add(of("npc_tag.already_linked"), "The bed already has a link to %s");
        builder.add(of("npc_tag.foreign_class"), "Note: none of %2$s's nests roll %1$s. It will still spawn here as an override");
        builder.add(of("npc_tag.wand.not_allowed"), "The wand needs creative mode and operator rights");
        builder.add(of("npc_tag.wand.cleared"), "Cleared bed %s. Its resident leaves");
        builder.add(of("npc_tag.wand.stamped"), "Stamped bed %s: %s");
        builder.add(of("npc_tag.wand.selected"), "Selected %s: %s. Click again to edit");
        builder.add(of("npc_tag.wand.odd_link"), "Linked %s, but a %s works at a %s. Click it again to undo");
        builder.add(of("npc_tag.wand.body_no_links"), "No links: this %s has nowhere to work. Close this and click its workstation with the wand");
        builder.add(of("npc_tag.wand.body_class"), "Class override: %s");
        builder.add(of("npc_tag.wand.class_dropped"), "Dropped the class override %s: the new place never rolls it");
        builder.add(of("npc_tag.wand.reset"), "Wand reset: no bed selected, no stamp");
        builder.add(of("npc_tag.wand.select_first"), "Click a bed with the wand first");
        builder.add(of("npc_tag.wand.link_untagged"), "Bed %s has no tag yet. Tag it before linking");
        builder.add(of("npc_tag.wand.linked"), "Linked %s at %s to bed %s");
        builder.add(of("npc_tag.wand.unlinked"), "Unlinked %s at %s from bed %s");
        builder.add(of("npc_tag.wand.status_bed"), "Bed %s: %s");
        builder.add(of("npc_tag.wand.status_no_bed"), "No bed selected");
        builder.add(of("npc_tag.wand.status_stamp"), "Stamp: %s");
        builder.add(of("npc_tag.wand.status_no_stamp"), "No stamp");
        builder.add(of("npc_tag.wand.untagged_short"), "untagged");
        builder.add(of("npc_tag.wand.selection_far"), "The selected bed is too far away to edit. Go back to it, or click another");
        builder.add(of("npc_tag.wand.title"), "Bed %s");
        builder.add(of("npc_tag.wand.body_untagged"), "Untagged. Pick a place, then a nest");
        builder.add(of("npc_tag.wand.body_links"), "Links: %s");
        builder.add(of("npc_tag.wand.body_unknown_place"), "This bed names a place that no longer exists (%s). Pick its place again");
        builder.add(of("npc_tag.wand.none"), "none");
        builder.add(of("npc_tag.wand.button_place"), "Place: %s");
        builder.add(of("npc_tag.wand.button_nest"), "Nest: %s");
        builder.add(of("npc_tag.wand.button_nest_first"), "Nest: pick a place first");
        builder.add(of("npc_tag.wand.button_job"), "Job: %s");
        builder.add(of("npc_tag.wand.button_watch"), "Watch: %s");
        builder.add(of("npc_tag.wand.watch_hint"), "Which of the two shifts a guard keeps. Click to change");
        builder.add(of("npc_tag.wand.button_clear"), "Clear tag");
        builder.add(of("npc_tag.wand.button_forget"), "Forget stamp");
        builder.add(of("npc_tag.wand.forget_hint"), "Untagged beds you click will open this window instead of taking the stamp");
        builder.add(of("npc_tag.wand.done"), "Done");
        builder.add(of("npc_tag.wand.back"), "Back");
        builder.add(of("npc_tag.wand.pick_place"), "Pick a place");
        builder.add(of("npc_tag.wand.pick_nest"), "Pick a nest: who lives in this bed");
        builder.add(of("npc_tag.wand.pick_job"), "Pick a job: what they do");
        builder.add(of("npc_tag.nest.folk"), "Folk: ordinary residents, sometimes militia");
        builder.add(of("npc_tag.nest.worker"), "Worker: an ordinary resident who is never militia. Give them a job");
        builder.add(of("npc_tag.nest.soldier"), "Soldier: the garrison's rank and file");
        builder.add(of("npc_tag.nest.elite"), "Elite: the garrison's best");
        builder.add(of("npc_tag.nest.guard"), "Guard: keeps watch. Set the watch to split the shifts");
        builder.add(of("npc_tag.nest.leader"), "Leader: the one in charge. Usually the lord job");
        builder.add(of("npc_tag.nest.prisoner"), "Prisoner: a cell. Give it the prisoner job");
        builder.add(of("npc_tag.nest.bandit"), "Bandit: thieves, thugs and the odd mercenary");
        builder.add(of("npc_tag.nest.mercenary"), "Mercenary: hired swords");
        builder.add(of("npc_tag.nest.thug"), "Thug: brigand muscle");
        builder.add(of("npc_tag.nest.warrior"), "Warrior: a fighter living among the others");
        builder.add(of("npc_tag.nest.shirriff"), "Shirriff: the Shire's watchmen");
    }

    private static String of(String key) {
        return TranslationEntries.of(LangCategory.COMMAND, key);
    }
}
