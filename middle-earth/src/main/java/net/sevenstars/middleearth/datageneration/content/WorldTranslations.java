package net.sevenstars.middleearth.datageneration.content;

import net.sevenstars.middleearth.MiddleEarth;

import java.util.LinkedHashMap;
import java.util.Map;

/** English text for the World Update. */
public class WorldTranslations {
    private static final String ID = MiddleEarth.MOD_ID;
    private static final String F = "fellowship." + ID + ".";

    public static final Map<String, String> ENTRIES = new LinkedHashMap<>();

    private static void put(String key, String value) {
        ENTRIES.put(key, value);
    }

    static {
        put("key." + ID + ".fellowship", "Fellowship");
        put("wheel." + ID + ".fellowship.title", "Fellowship");
        put("wheel." + ID + ".fellowship.invite", "Invite to fellowship");
        put("wheel." + ID + ".fellowship.remove", "Remove from fellowship");

        put(F + "invited", "You invited %s to your fellowship.");
        put(F + "invite", "%s invites you to their fellowship.");
        put(F + "accept", "[Accept]");
        put(F + "decline", "[Decline]");
        put(F + "declined", "%s declined your invite.");
        put(F + "you_declined", "You declined the invite from %s.");
        put(F + "joined", "%s joined the fellowship.");
        put(F + "left", "%s left the fellowship.");
        put(F + "you_left", "You left the fellowship.");
        put(F + "removed", "%s was removed from the fellowship.");
        put(F + "you_removed", "You were removed from the fellowship.");
        put(F + "leader", "%s now leads the fellowship.");
        put(F + "disbanded", "The fellowship has disbanded.");
        put(F + "chat_on", "Fellowship chat on: what you type now goes only to your fellowship.");
        put(F + "chat_off", "Fellowship chat off.");
        put(F + "chat_format", "[Fellowship] %s: %s");
        put(F + "list", "Your fellowship (%s of %s):");
        put(F + "leader_tag", "(leader)");
        put(F + "offline_tag", "(offline)");

        put(F + "full", "The fellowship is full.");
        put(F + "not_leader", "Only the fellowship's leader can do that.");
        put(F + "no_fellowship", "You are not in a fellowship.");
        put(F + "not_member", "%s is not in your fellowship.");
        put(F + "already_member", "%s is already in your fellowship.");
        put(F + "in_another", "%s is already in a fellowship.");
        put(F + "leave_first", "Leave your fellowship before joining another.");
        put(F + "no_invite", "There is no invite from %s, or it has run out.");
        put(F + "self", "You can't do that to yourself.");
        put(F + "invited_already", "You already invited %s.");

        put(F + "screen.title", "Fellowship");
        put(F + "screen.title_count", "Fellowship (%s of %s)");
        put(F + "screen.none", "You are not in a fellowship. Invite someone to form one.");
        put(F + "screen.invite_name", "Player name");
        put(F + "screen.invite", "Invite");
        put(F + "screen.make_leader", "Lead");
        put(F + "screen.remove", "Remove");
        put(F + "screen.leave", "Leave");
        put(F + "screen.disband", "Disband");
        put(F + "screen.chat_on", "Chat: Fellowship");
        put(F + "screen.chat_off", "Chat: Everyone");
        put(F + "screen.elsewhere", "another world");
        put(F + "screen.distance", "%s blocks");
    }
}
