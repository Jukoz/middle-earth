package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.resources.datas.common.AffinityLevel;

import java.util.Locale;
import java.util.Optional;

// What an npc says to a player, over the hotbar. To one who speaks to it: of its job while it works, else as its race speaks to a friend, a stranger or a foe
public class NpcSpeech {
    // Lines a race has for each tone
    public static final int LINES = 3;

    // WRONGED is to a friend who struck it
    public enum Tone { FRIEND, STRANGER, FOE, WRONGED }

    public static void answer(NpcEntity npc, PlayerEntity player) {
        say(npc, player, line(npc, player));
    }

    public static void tell(NpcEntity npc, PlayerEntity player, Tone tone) {
        say(npc, player, raceLine(npc, tone));
    }

    // The blow that kills comes here too
    private static void say(NpcEntity npc, PlayerEntity player, Text line) {
        if(npc.isAlive())
            player.sendMessage(Text.translatable("chat.type.text", npc.getDisplayName(), line), true);
    }

    public static Text line(NpcEntity npc, PlayerEntity player) {
        Optional<RegistryKey<NpcJob>> job = npc.identity().job().flatMap(entry -> entry.getKey());
        // A prisoner has no work hours
        if(job.isPresent() && (npc.isPrisoner() || NpcSchedule.activity(npc) == Activity.WORK))
            return Text.translatable(jobKey(job.get()));
        AffinityLevel regard = NpcRelations.regards(npc, player);
        return raceLine(npc, regard.isFriendly() ? Tone.FRIEND : regard == AffinityLevel.HOSTILE ? Tone.FOE : Tone.STRANGER);
    }

    private static Text raceLine(NpcEntity npc, Tone tone) {
        return Text.translatable(raceKey(npc.getRace().getId(), tone, npc.getRandom().nextInt(LINES)));
    }

    public static String jobKey(RegistryKey<NpcJob> job) {
        return job.getValue().toTranslationKey("speech.job");
    }

    public static String raceKey(Identifier race, Tone tone, int line) {
        return race.toTranslationKey("speech.race", tone.name().toLowerCase(Locale.ROOT) + "." + line);
    }
}
