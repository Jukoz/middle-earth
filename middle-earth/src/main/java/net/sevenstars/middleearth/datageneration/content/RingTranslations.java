package net.sevenstars.middleearth.datageneration.content;

import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.rings.RingPolarity;

import java.util.LinkedHashMap;
import java.util.Map;

/** English text for ring forging. */
public class RingTranslations {
    private static final String ID = MiddleEarth.MOD_ID;

    public static final Map<String, String> ENTRIES = new LinkedHashMap<>();

    private static void put(String key, String value) {
        ENTRIES.put(key, value);
    }

    static {
        put("ring_metal." + ID + ".copper", "Copper");
        put("ring_metal." + ID + ".iron", "Iron");
        put("ring_metal." + ID + ".silver", "Silver");
        put("ring_metal." + ID + ".gold", "Gold");
        put("ring_metal." + ID + ".mithril", "Mithril");

        put(RingPolarity.HALLOWED.translationKey(), "Hallowed");
        put(RingPolarity.EXALTED.translationKey(), "Exalted");
        put(RingPolarity.STEADFAST.translationKey(), "Steadfast");
        put(RingPolarity.FAIR.translationKey(), "Fair");
        put(RingPolarity.NEUTRAL.translationKey(), "Neutral");
        put(RingPolarity.WAYWARD.translationKey(), "Wayward");
        put(RingPolarity.TAINTED.translationKey(), "Tainted");
        put(RingPolarity.SHADOWED.translationKey(), "Shadowed");
        put(RingPolarity.CORRUPTED.translationKey(), "Corrupted");

        put("item." + ID + ".ring.metal", "%s Ring");
        put("tooltip." + ID + ".ring.quality", "Quality: %s");
        put("tooltip." + ID + ".ring.purity", "Purity: %s");
        put("tooltip." + ID + ".ring.polarity", "Polarity: %s %s");
        put("tooltip." + ID + ".ring.slots", "Slots: %s");
        put("tooltip." + ID + ".ring.gem", "Gem: %s");
        put("tooltip." + ID + ".ring.fea", "Fëa: %s");
        put("tooltip." + ID + ".ring.unfinished", "Unfinished: fill every slot to wear it");
        put("tooltip." + ID + ".ring.theme", "Theme: %s");
        put("tooltip." + ID + ".ring.word", "Inscribed: %s (%s Fëa)");
        put("tooltip." + ID + ".ring.curse", "Curse: %s");
        put("message." + ID + ".ring.bound", "The ring will not come off.");

        put("ring_theme." + ID + ".sindarin", "Sindarin");
        put("ring_theme." + ID + ".khuzdul", "Khuzdul");
        put("ring_theme." + ID + ".adunaic", "Adûnaic");
        put("ring_theme." + ID + ".black_speech", "Black Speech");

        put("ring_word." + ID + ".nourishment", "Nourishment");
        put("ring_word." + ID + ".mortality", "Mortality");
        put("ring_word." + ID + ".spirit", "Spirit");
        put("ring_word." + ID + ".sight", "Sight");
        put("ring_word." + ID + ".command", "Command");
        put("ring_word." + ID + ".courage", "Courage");
        put("ring_word." + ID + ".presence", "Presence");
        put("ring_word." + ID + ".might", "Might");
        put("ring_word." + ID + ".wisdom", "Wisdom");
        put("ring_word." + ID + ".luck", "Luck");
        put("ring_word." + ID + ".flame", "Flame");
        put("ring_word." + ID + ".water", "Water");
        put("ring_word." + ID + ".sky", "Sky");
        put("ring_word." + ID + ".succor", "Succor");
        put("ring_word." + ID + ".earth", "Earth");
        put("ring_word." + ID + ".endurance", "Endurance");
        put("ring_word." + ID + ".swiftness", "Swiftness");
        put("ring_word." + ID + ".kinship", "Kinship");
        put("ring_word." + ID + ".preservation", "Preservation");
        put("ring_word." + ID + ".nature", "Nature");

        put("ring_curse." + ID + ".sleepless", "Sleepless");
        put("ring_curse." + ID + ".gnawing_hunger", "Gnawing Hunger");
        put("ring_curse." + ID + ".heavy_tread", "Heavy Tread");
        put("ring_curse." + ID + ".tarnished_luck", "Tarnished Luck");
        put("ring_curse." + ID + ".brittle_touch", "Brittle Touch");
        put("ring_curse." + ID + ".murmuring", "Murmuring");
        put("ring_curse." + ID + ".cold_blood", "Cold Blood");
        put("ring_curse." + ID + ".beast_shunned", "Beast-Shunned");
        put("ring_curse." + ID + ".unsteady_hand", "Unsteady Hand");
        put("ring_curse." + ID + ".marked", "Marked");
        put("ring_curse." + ID + ".binding", "Binding");
        put("ring_curse." + ID + ".withering", "Withering");
        put("ring_curse." + ID + ".fading", "Fading");
        put("ring_curse." + ID + ".sunbane", "Sunbane");
        put("ring_curse." + ID + ".fea_leak", "Fëa Leak");
        put("ring_curse." + ID + ".beacon", "Beacon");
        put("ring_curse." + ID + ".faithless", "Faithless");
        put("ring_curse." + ID + ".treacherous", "Treacherous");
        put("ring_curse." + ID + ".grasping_shadow", "Grasping Shadow");
        put("ring_curse." + ID + ".stretched_thin", "Stretched Thin");

        put("item." + ID + ".inscription_scroll", "Inscription Scroll");
        put("item." + ID + ".inscription_scroll.tiered", "%s Inscription Scroll");
        put("item." + ID + ".lost_lore_page", "Lost Lore Page");
        put("item." + ID + ".ring_lore_tome", "Ring Lore Tome");
        put("block." + ID + ".ring_lore_ground_tome", "Ring Lore Tome");
        put("message." + ID + ".refinery.next", "Next: %s at the %s (%s left)");
        put("message." + ID + ".refinery.base", "Lay the base at the %s: ashenstone, izheraban or andesite brickwork, or galonn tiles");
        put("message." + ID + ".refinery.clear", "Keep the %s clear");
        put("message." + ID + ".refinery.keep_clear", "Keep this space clear");
        put("container." + ID + ".refinery_fuelbox", "Refinery Kiln");
        put("wheel." + ID + ".refinery.ring", "Forge a Ring");
        put("wheel." + ID + ".refinery.alloy", "Alloy");
        put("wheel." + ID + ".refinery.smelt", "Smelt");
        put("wheel." + ID + ".refinery.empty", "Empty Crucible");
        put("wheel." + ID + ".refinery.ingots", "Ingots");
        put("wheel." + ID + ".refinery.catalysts", "Catalysts");
        put("wheel." + ID + ".refinery.select_metal", "Choose a metal...");
        put("wheel." + ID + ".refinery.select_alloy", "Choose an alloy...");
        put("wheel." + ID + ".refinery.select_catalysts", "Choose catalysts...");
        put("hud." + ID + ".refinery.melting", "Melting");
        put("hud." + ID + ".refinery.stoke", "Stoke the fire");
        put("hud." + ID + ".refinery.kiln_empty", "Empty: Add fuel");
        put("hud." + ID + ".refinery.cost", "Costs %s levels");
        put("hud." + ID + ".refinery.no_cost", "Costs no levels");
        put("hud." + ID + ".refinery.empty", "Empty");
        put("hud." + ID + ".refinery.check", "Check the crucible");
        put("hud." + ID + ".refinery.start", "Start refining");
        put("hud." + ID + ".refinery.start_cost", "%s %s");
        put("hud." + ID + ".refinery.levels", "(%s levels)");
        put("hud." + ID + ".refinery.tongs", "Too Hot: Take it with tongs");
        put("hud." + ID + ".refinery.take", "Cooled: Take it from the mould");
        put("hud." + ID + ".refinery.unlearned", "Unlearned: Of Metals Refined");
        put("hud." + ID + ".refinery.pull", "Refined: Pull the chain to pour");
        put("hud." + ID + ".refinery.coal", "Fire Out: Add coal");
        put("hud." + ID + ".refinery.pouring", "Pouring: Wait for the mould");
        put("hud." + ID + ".refinery.clear_mould", "Mould Full: Clear the mould");
        put("hud." + ID + ".refinery.pour", "Refined: Pull to pour");
        put("hud." + ID + ".refinery.still_refining", "Refining: Not ready to pour");
        put("hud." + ID + ".refinery.pull_start", "Loaded: Pull to start refining");
        put("hud." + ID + ".refinery.nothing_to_pour", "Empty: Nothing to pour");
        put("wheel." + ID + ".refinery.locked_dross", "Unlearned: Of Purging the Dross");
        put("wheel." + ID + ".refinery.pair", "%s + %s");
        put("message." + ID + ".refinery.unknown", "The refinery is built, but finishing it needs the knowledge of Of Metals Refined");
        put("message." + ID + ".refinery.formed", "The Metallurgic Refinery is complete");
        put("message." + ID + ".refinery.broken", "The Metallurgic Refinery has come apart");
        put("message." + ID + ".smithing.steel_tongs", "Too Heavy: Use steel tongs");
        put("message." + ID + ".refinery.too_hot", "The pot is too hot to touch while the melt runs");
        put("message." + ID + ".refinery.use_tongs", "Too Hot: Take the ring with tongs");
        put("message." + ID + ".refinery.need_levels", "This melt needs %s levels of experience");
        put("message." + ID + ".refinery.begun", "The melt has begun: keep the heat in the band");
        put("message." + ID + ".refinery.melt_lost", "The Metallurgic Refinery has come apart and the melt is lost");
        put("message." + ID + ".refinery.pot_heating", "The metal is still warming up on the fire");
        put("message." + ID + ".refinery.pot_unfit", "The refinery's pot can't take that load");
        put("message." + ID + ".refinery.pot_ring", "A ring melt stays in the pot until it is poured");
        put("message." + ID + ".refinery.pot_refining", "The metal is still refining: finish clearing it first");
        put("message." + ID + ".refinery.where.base_back_left", "back left of the base");
        put("message." + ID + ".refinery.where.base_back", "back of the base");
        put("message." + ID + ".refinery.where.base_back_right", "back right of the base");
        put("message." + ID + ".refinery.where.base_left", "left of the Hearth");
        put("message." + ID + ".refinery.where.base_right", "right of the Hearth");
        put("message." + ID + ".refinery.where.base_front_left", "front left of the base");
        put("message." + ID + ".refinery.where.base_front_right", "front right of the base");
        put("message." + ID + ".refinery.where.bars", "front of the Hearth (the Refinery Kiln)");
        put("message." + ID + ".refinery.where.pot", "top of the Hearth");
        put("message." + ID + ".refinery.where.wall_back_left", "back left, second layer");
        put("message." + ID + ".refinery.where.wall_back", "back of the pot");
        put("message." + ID + ".refinery.where.wall_left", "left of the pot");
        put("message." + ID + ".refinery.where.wall_front_left", "front left, second layer");
        put("message." + ID + ".refinery.where.wall_front", "front of the pot, above the bars");
        put("message." + ID + ".refinery.where.mouth", "pot's mouth, right of the pot");
        put("message." + ID + ".refinery.where.corner_front", "right of the block above the bars (a vertical slab)");
        put("message." + ID + ".refinery.where.corner_back", "right of the block behind the pot (a vertical slab)");
        put("message." + ID + ".refinery.where.roof", "top of the pot (upper half slab)");
        put("message." + ID + ".refinery.where.roof_back_left", "back left, third layer");
        put("message." + ID + ".refinery.where.roof_back", "back, third layer");
        put("message." + ID + ".refinery.where.roof_left", "left, third layer");
        put("message." + ID + ".refinery.where.roof_front_left", "front left, third layer");
        put("message." + ID + ".refinery.where.roof_front", "front, third layer");
        put("message." + ID + ".refinery.where.chimney", "top of the roof slab");
        put("message." + ID + ".refinery.where.basin", "back, behind the base (filled with water)");
        put("message." + ID + ".refinery.where.pedestal", "right of the base, beside the pot's mouth");
        put("message." + ID + ".refinery.where.mould", "top of the table");
        put("message." + ID + ".refinery.where.bellows", "front of the base's front right block");
        put("ring_lore_tome." + ID + ".craft_of_the_mirdain", "Craft of the Mírdain");
        put("ring_lore_tome." + ID + ".craft_of_the_mirdain.author", "Celebrimbor");
        put("ring_lore_tome." + ID + ".forbidden_arts_and_knowledge", "Forbidden Arts and Knowledge");
        put("ring_lore_tome." + ID + ".forbidden_arts_and_knowledge.author", "Annatar");

        put("ring_scroll_tier." + ID + ".tattered", "Tattered");
        put("ring_scroll_tier." + ID + ".scribed", "Scribed");
        put("ring_scroll_tier." + ID + ".sealed", "Sealed");
        put("ring_scroll_tier." + ID + ".ancient", "Ancient");
        put("ring_word_rarity." + ID + ".common", "Common");
        put("ring_word_rarity." + ID + ".uncommon", "Uncommon");
        put("ring_word_rarity." + ID + ".rare", "Rare");
        put("ring_word_rarity." + ID + ".mythic", "Mythic");

        put("tooltip." + ID + ".inscription_scroll.unread", "Unread - hold it to unroll");
        put("tooltip." + ID + ".lore_page.belongs", "Torn from %s");
        put("tooltip." + ID + ".lore_page.bind", "Click onto its tome to bind it in");
        put("advancement." + ID + ".ring_lore.root.title", "Ring Lore");
        put("advancement." + ID + ".ring_lore.root.description", "Find one of the lost grimoires of ring-craft");
        put("advancement." + ID + ".ring_lore.found.description", "A ruined grimoire, its pages torn out and scattered");
        put("advancement." + ID + ".ring_lore.page.description", "Bound a lost page back into %s");
        put("advancement." + ID + ".ring_lore.restored.title", "%s Restored");
        put("advancement." + ID + ".ring_lore.restored.description", "Bind every lost page back into %s");
        put("tooltip." + ID + ".ring_lore_tome.author", "by %s");
        put("tooltip." + ID + ".ring_lore_tome.wear.0", "Ruined");
        put("tooltip." + ID + ".ring_lore_tome.wear.1", "Mending");
        put("tooltip." + ID + ".ring_lore_tome.wear.2", "Restored");
        put("tooltip." + ID + ".ring_lore_tome.pages", "%s of %s pages bound");
        put("tooltip." + ID + ".ring_lore_tome.bind", "Click lost pages onto it to bind them in");
        put("tooltip." + ID + ".ring_lore_tome.scrolls", "%s of %s scrolls kept");
        put("screen." + ID + ".ring_lore.lost_title", "A Lost Page");
        put("screen." + ID + ".ring_lore_tome.contents", "Contents");
        put("screen." + ID + ".ring_lore_tome.ribbon", "Pull the ribbon to turn to the scroll pages.");
        put("screen." + ID + ".ring_lore_tome.missing", "Pages are missing. Bind the lost pages back in to restore it.");
        put("screen." + ID + ".ring_lore_tome.scrolls", "Scrolls Kept");
        put("screen." + ID + ".ring_lore_tome.scrolls_empty", "No scrolls are kept here yet.");
        put("screen." + ID + ".ring_lore_tome.scrolls_help", "Click a scroll to read it. Shift-click a scroll in your pack to file it, or an entry here to take it out.");
        put("screen." + ID + ".ring_lore_tome.scroll_entry", "%s Scroll");
        put("screen." + ID + ".ring_lore_tome.scroll_entry_word", "%2$s (%1$s)");
        put("screen." + ID + ".ring_lore_tome.unread", "Its word has not yet been unrolled.");
        put("screen." + ID + ".ring_lore_tome.word_meta", "%s · %s · %s+ slots");
        put("screen." + ID + ".ring_lore_tome.no_word", "no word");
        put("screen." + ID + ".ring_lore_tome.no_word.tooltip", "%s has no word for this");
        put("screen." + ID + ".ring_lore_tome.form", "%s, in %s");
        put("screen." + ID + ".ring_lore_tome.hallowed", "Hallowed");
        put("screen." + ID + ".ring_lore_tome.neutral", "Neutral");
        put("screen." + ID + ".ring_lore_tome.corrupted", "Corrupted");
        put("ring_scroll_tier." + ID + ".tattered.lore", "Torn from a smith's daybook; damp and mice have had most of it.");
        put("ring_scroll_tier." + ID + ".scribed.lore", "Copied fair by an apprentice's hand, every stroke still plain.");
        put("ring_scroll_tier." + ID + ".sealed.lore", "Folded under a master's seal, meant for one pair of eyes and one forge.");
        put("ring_scroll_tier." + ID + ".ancient.lore", "Older than Eregion. Its ink has outlasted the hand that set it down.");
        hints("nourishment", "A full belly mends, and the hale share it.",
                "Hunger comes slowly, and food goes far.",
                "It feeds on the slain, not on bread.");
        hints("mortality", "Death is cheated once, and the dead fear you.",
                "Poison fades, and great blows bleed out slowly.",
                "The dead pass you by, and even death may wait.");
        hints("spirit", "The unseen are made plain, and the dark flees its light.",
                "Lore comes quicker, and the wraith-world shows.",
                "Wraith-sight, and the Black Breath on the weak.");
        hints("sight", "The night is clear, and buried gems glint.",
                "Dark halls are clear, and blows are foreseen.",
                "A gaze through stone that marks its prey.");
        hints("command", "Allies rally, and a king's banner shields them.",
                "Beasts and mounts heed you, and folk trust your word.",
                "The weak cower, and some fight at your bidding.");
        hints("courage", "No fear takes hold, and the great fall harder.",
                "Outnumbered you stand; struck, you rally.",
                "Strength grows as your blood runs low.");
        hints("presence", "A light step, unseen in the green; evil keeps away.",
                "Silent feet, and foes are slow to mark you.",
                "Swift in shadow, slow in sunlight; lights grow dim.");
        hints("might", "Evil things break beneath your blows.",
                "Plain strength, and heavy mail weighs less.",
                "Crushing, bleeding blows, and a ravenous hunger.");
        hints("wisdom", "Learning comes quickly, and pages offer more.",
                "Craft costs less, and patience is rewarded.",
                "A silver tongue, so long as pride is fed.");
        hints("luck", "Richer ore, finer finds, and the odd blow missed.",
                "Little is wasted, and stone gives up its nuggets.",
                "Gold and gems spill forth, and the hoard grips you.");
        hints("flame", "Holy fire for the dead, and no cold bites.",
                "Fire answers your hand and spares your skin.",
                "A burn no water quenches, but rain is your bane.");
        hints("water", "Long breath, and the rain heals you.",
                "Swift in water, and stronger while wet.",
                "Your blows drown, and the marsh-dead let you be.");
        hints("sky", "Feather-light falls and leaps upon the wind.",
                "Arrows fly true, and the wind is at your back.",
                "Fall like a hawk; the crows are your eyes.");
        hints("succor", "Healing hands that cleanse, and herbs made strong.",
                "Wounds close quickly, and rest restores all.",
                "Blood for blood: heal others at your own cost.");
        hints("earth", "Stone-sense below, and the mountain holds you.",
                "Stone gives way, and the deep paths are known.",
                "Greedy delving, and the forests hate you for it.");
        hints("endurance", "A stout heart behind a ward that mends.",
                "Long marches, and weariness shrugged off.",
                "Pain comes late, and the sun does not burn.");
        hints("swiftness", "Fleet feet that leave no track in the snow.",
                "Quick hands, a quick draw and a dodging step.",
                "Hunt the fleeing, and step through shadow.");
        hints("kinship", "Strong among friends, and a shield for them.",
                "Allies fight beside you, and favour grows.",
                "A pack's fury, and a knife in the back.");
        hints("preservation", "Gear that does not fade, and fields that flourish.",
                "Spent lore mends your gear; some things outlast death.",
                "Life drained from the green to keep you whole.");
        hints("nature", "Beasts are friends, and green places restore.",
                "Tracks are read, and the leaves hide you.",
                "Spiders are kin, and venom is in your blows.");
        put("screen." + ID + ".ring_lore.lost_text", "Only a torn stub remains here. Somewhere in the ruins of the West, the rest may yet lie.");

        page("of_metals_refined", "Of Metals Refined",
                "Ore is not metal, and metal is not yet worthy. Heat it past its first glow, and draw off what will not hold. Silver and gold must be made clean before they are made fair.");
        page("the_shaping_song", "The Shaping Song",
                "The hammer keeps time as a singer keeps time. Strike with the song, and the band grows true; strike against it, and the flaw is beaten in.");
        page("the_sindarin_mode", "The Sindarin Mode",
                "In Eregion we wrote our words in the mode of Beleriand, each vowel given its own letter, that the speech of the Elves be set down whole and fair.");
        page("the_runes_of_narvi", "The Runes of Narvi",
                "From the Gate-wright of Moria we learned the long runes of the Dwarves. Cut, not drawn, they suit a hard metal and a patient hand.");
        page("of_stones_set_in_rings", "Of Stones Set in Rings",
                "A stone well cut gathers light as a well gathers rain. Set it close to the band, so that what it gathers passes into the ring.");
        page("fate_of_the_three", "Fate of the Three",
                "Three we made alone, untouched by his hand: Narya, Nenya and Vilya. These we hid, and of them we do not write further.");
        page("fate_of_the_seven", "Fate of the Seven",
                "Seven were given to the Dwarf-lords. They kindled greed for gold, but would not make wraiths of so stubborn a people.");
        page("of_fea_bound", "Of Fëa Bound",
                "A ring is a vessel. Pour something of yourself into the words, and it will hold them. Pour too much, and it will hold you.");
        page("the_adunaic_mode", "The Adûnaic Mode",
                "Among the Kings of Men the letters of the Elves were bent to a harder tongue. Their words are proud and long, and they write them so.");
        page("the_black_tongue", "The Black Tongue",
                "There is a speech made for binding. Its words do not ask; they command. Write them with care, for they are heard.");
        page("of_purging_the_dross", "Of Purging the Dross",
                "Some salts and ashes draw the impurity out of molten metal. They do not hasten the work; they leave the ring cleaner than fire alone could.");
        page("of_flaws_and_fetters", "Of Flaws and Fetters",
                "Every craft leaves its mark. A careless inscription leaves a fetter beside the gift, and the wearer bears both.");
        page("fate_of_the_nine", "Fate of the Nine",
                "Nine were given to Men, who desired life above all things. They had it, and it became unending twilight.");
        page("the_one", "The One",
                "In the Mountain of Fire, one more was made, to rule the rest. Here the page is scorched, and nothing further can be read.");

        // torn stubs left in the tome for pages not yet found: word scraps of the page, and where the rest went
        fragment("of_metals_refined", "...is not met... ...past its first gl... ...silver and go... made clean bef...",
                "...taken down to the forge beneath the white arch, in Eregi...");
        fragment("the_shaping_song", "...mer keeps ti... ...as a singer ke... ...strike against it, and the fl...",
                "...sung still under a pale stone arch, in Enedwai...");
        fragment("the_sindarin_mode", "...the mode of Belerian... ...each vowel given its o... ...set down who...",
                "...left in a scribe's house of white stone, by the Anduin va...");
        fragment("of_stones_set_in_rings", "...one well cut gath... ...as a well gathers ra... ...close to the ba...",
                "...kept in a jeweller's house of pale stone, in Eregi...");
        fragment("the_runes_of_narvi", "...Gate-wright of Mor... ...long runes of the Dw... ...cut, not dra...",
                "...carried north to the limestone halls of Arthedai...");
        fragment("fate_of_the_three", "...ree we made alo... ...touched by his ha... ...Nen...",
                "...hidden where grey limestone kings once ruled, Arthed...");
        fragment("fate_of_the_seven", "...ven were given to the Dw... ...greed for go... ...stubborn a peo...",
                "...among limestone ruins, in Eregion or the north of Arn...");
        fragment("of_fea_bound", "...ring is a vess... ...pour too mu... ...it will hold y...",
                "...buried beneath the ash of Gorgoro...");
        fragment("the_adunaic_mode", "...Kings of Men the lett... ...a harder tong... ...proud and lo...",
                "...a ruin on the plain of Gorgoroth kee...");
        fragment("the_black_tongue", "...speech made for bind... ...do not ask; they comm... ...are hea...",
                "...within sight of the Mountain of Fi...");
        fragment("the_one", "...ain of Fire, one mo... ...to rule the re...",
                "...where the Mountain burns, under ash and cind...");
        fragment("of_purging_the_dross", "...me salts and ash... ...impurity out of molt... ...cleaner than fi...",
                "...in a grey stone tower of the north, Angma...");
        fragment("of_flaws_and_fetters", "...very craft leaves its ma... ...a fetter beside the gi...",
                "...a grey tower above the plains of Gundab...");
        fragment("fate_of_the_nine", "...ine were given to M... ...life above all thi... ...unending twili...",
                "...in the towers of the Witch-realm, Angm...");
    }

    private static void hints(String word, String hallowed, String unbound, String corrupted) {
        put("ring_word." + ID + "." + word + ".hallowed", hallowed);
        put("ring_word." + ID + "." + word + ".neutral", unbound);
        put("ring_word." + ID + "." + word + ".corrupted", corrupted);
    }

    private static void fragment(String id, String text, String where) {
        put("ring_lore_page." + ID + "." + id + ".fragment", text);
        put("ring_lore_page." + ID + "." + id + ".where", where);
    }

    private static void page(String id, String title, String text) {
        put("ring_lore_page." + ID + "." + id, title);
        put("ring_lore_page." + ID + "." + id + ".text", text);
    }
}
