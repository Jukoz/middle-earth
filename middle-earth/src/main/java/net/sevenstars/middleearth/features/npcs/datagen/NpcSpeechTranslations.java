package net.sevenstars.middleearth.features.npcs.datagen;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.NpcSpeech;
import net.sevenstars.middleearth.features.npcs.NpcSpeech.Tone;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.resources.datas.races.Race;

import java.util.List;

public class NpcSpeechTranslations {
    public static void generate(TranslationBuilder builder) {
        // [RACES]
        race(builder, RaceRegistry.HUMAN,
                List.of("Well met, friend. The road has been kind to you, I hope?",
                        "Good to see a face I can trust.",
                        "Sit a while if you are weary. There is always room by the fire."),
                List.of("You are not from around here, are you?",
                        "Mind your step, stranger, and keep your blade where it is.",
                        "Travellers are few these days. What brings you here?"),
                List.of("You have some nerve, showing your face here.",
                        "Leave. I will not ask again.",
                        "I have nothing to say to the likes of you."),
                List.of("Hey! Watch where you swing that!",
                        "What was that for? I thought we were on the same side!",
                        "Strike me again and I will strike back."));
        race(builder, RaceRegistry.ELF,
                List.of("The stars are glad of our meeting.",
                        "Be at peace here, friend. No shadow lies on this place.",
                        "You walk lightly, for one who has come so far."),
                List.of("We heard you long before we saw you.",
                        "Few strangers are let pass. Do not make us regret it.",
                        "Speak softly. The trees are listening."),
                List.of("Our arrows are never far from you.",
                        "You bring a darkness with you. Take it elsewhere.",
                        "I have watched better foes than you turn to dust."),
                List.of("Your hand slips, friend. See that it does not slip again.",
                        "I had thought better of you.",
                        "Is this how your people treat their allies?"));
        race(builder, RaceRegistry.DWARF,
                List.of("Ha! Well met! Is your beard well, and your axe sharp?",
                        "A friend of the halls is welcome at our table.",
                        "Good stone, good ale and good company. What more is there?"),
                List.of("State your business, and be quick about it.",
                        "Touch nothing. We know what we have, to the last coin.",
                        "Hmph. You look as if you have never held a hammer."),
                List.of("We do not forget a wrong. Not in a hundred years.",
                        "Come closer, and my axe will do the talking.",
                        "Off with you, before I lose my temper!"),
                List.of("Oi! Mind that arm of yours!",
                        "Have you had too much ale? I am on your side!",
                        "One more of those, and friend or not, you'll feel my boots!"));
        race(builder, RaceRegistry.HOBBIT,
                List.of("Good day to you! You will stay for a bite, won't you?",
                        "Lovely weather for the garden, wouldn't you say?",
                        "Have you eaten? You look as if you have missed at least one breakfast."),
                List.of("Oh! You gave me a start. We don't get many of your sort here.",
                        "We are quiet folk, and we like it that way.",
                        "If it is adventures you are after, you will not find any here."),
                List.of("Go away! I shall call the Shirriffs!",
                        "I don't want any trouble, and I don't want you either!",
                        "There is nothing here for you. Please, just go."),
                List.of("Ouch! What did I ever do to you?",
                        "That was most uncalled for!",
                        "Stop that at once, or I shall call the others!"));
        race(builder, RaceRegistry.ORC,
                List.of("What d'you want? Make it quick, the bosses have eyes.",
                        "One of ours, eh? Then stop gawping and look busy.",
                        "Got any meat on you? No? Then shove off."),
                List.of("Who let you in here?",
                        "You smell wrong.",
                        "Keep walking, or I'll have your boots."),
                List.of("Fresh meat!",
                        "I'll wear your teeth on a string.",
                        "You won't see another night."),
                List.of("Watch it! Save it for the enemy!",
                        "You want a fight? Try that again!",
                        "Keep your paws off, or lose them."));
        race(builder, RaceRegistry.URUK,
                List.of("Stand straight when you speak to me.",
                        "We march when the word comes. Be ready.",
                        "You fight well enough. For now, that will do."),
                List.of("Name your master, or lose your tongue.",
                        "You are no soldier. Out of my way.",
                        "Who sent you?"),
                List.of("Your bones will break like dry twigs.",
                        "Run. It is better sport.",
                        "No mercy for you, worm."),
                List.of("Careful. I bite back.",
                        "Strike your enemies, fool, not me!",
                        "Do that again and I will break your arm."));
        race(builder, RaceRegistry.GOBLIN,
                List.of("Psst! Found anything shiny?",
                        "Down here is ours, ours and yours. Nobody else's!",
                        "Quiet! Big things sleep below."),
                List.of("What is it? What does it want?",
                        "It walks in our tunnels, and it never asked!",
                        "Give us something nice, and maybe we never saw you."),
                List.of("Thief! Sneak! Stab it!",
                        "The dark has a lot of teeth, and they're all ours!",
                        "We'll gnaw your bones!"),
                List.of("Ow! We're friends, we are! Friends!",
                        "It hit us! Why did it hit us?",
                        "Do that again, and we'll all bite!"));
        race(builder, RaceRegistry.SNAGA,
                List.of("Don't hit me! I was working, I was!",
                        "It's always us who do the carrying.",
                        "You didn't hear it from me, but the big ones are in a foul mood."),
                List.of("Not my job to ask who you are. Not my job at all.",
                        "I've seen nothing. I never see anything.",
                        "Go bother somebody bigger."),
                List.of("The big ones will gut you for this!",
                        "Get away! Get away from me!",
                        "I bite, you know!"),
                List.of("Ow! I was working, I swear!",
                        "Not you as well! Everybody hits me!",
                        "Leave off! I'll tell the others, I will!"));

        // [JOBS]
        job(builder, NpcJobs.FARMER, "Keep off the rows, if you please. That is next winter's bread.");
        job(builder, NpcJobs.BAKER, "Careful, the oven is hot. The next loaves won't be long.");
        job(builder, NpcJobs.SMITH, "Talk while I hammer, if you must. Hot iron does not wait.");
        job(builder, NpcJobs.COOK, "Out of my kitchen, unless you mean to stir.");
        job(builder, NpcJobs.POTTER, "Good clay, a steady hand, and patience. That is all there is to it.");
        job(builder, NpcJobs.WOODCUTTER, "Cold nights are coming. This pile will not stack itself.");
        job(builder, NpcJobs.MINER, "Listen to the stone. It groans before it falls.");
        job(builder, NpcJobs.BEEKEEPER, "Move slowly, and they won't mind you at all.");
        job(builder, NpcJobs.INNKEEPER, "Wipe your boots and find a seat. Something is on the fire.");
        job(builder, NpcJobs.STABLES_MASTER, "Never stand behind a horse you don't know.");
        job(builder, NpcJobs.LORD, "Speak, and be brief. Others are waiting.");
        job(builder, NpcJobs.PRISONER, "Have they forgotten me? How long has it been?");
    }

    private static void race(TranslationBuilder builder, RegistryKey<Race> race, List<String> friend, List<String> stranger, List<String> foe, List<String> wronged) {
        tone(builder, race, Tone.FRIEND, friend);
        tone(builder, race, Tone.STRANGER, stranger);
        tone(builder, race, Tone.FOE, foe);
        tone(builder, race, Tone.WRONGED, wronged);
    }

    private static void tone(TranslationBuilder builder, RegistryKey<Race> race, Tone tone, List<String> lines) {
        if(lines.size() != NpcSpeech.LINES)
            throw new IllegalStateException(race.getValue() + " has " + lines.size() + " lines for " + tone);
        for(int i = 0; i < lines.size(); i++)
            builder.add(NpcSpeech.raceKey(race.getValue(), tone, i), lines.get(i));
    }

    private static void job(TranslationBuilder builder, RegistryKey<NpcJob> job, String line) {
        builder.add(NpcSpeech.jobKey(job), line);
    }
}
