package net.sevenstars.middleearth.features.world.fellowship;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Fellowship;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Member;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Result;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The server side of fellowships: the one FellowshipBook, the events that feed it (logins, chat, damage, sneak +
 * right-click on a player), the action wheel hooks, messages, and syncing each member's view (health at most twice a
 * second when it changes, positions for map dots every 2 seconds). Quests, loot and raids later call membersWithin and
 * splitEvenly.
 */
public final class Fellowships {
    public static final String KEY = "fellowship." + MiddleEarth.MOD_ID + ".";
    public static final double SHARE_RANGE = 64;
    private static final int HEALTH_TICKS = 10;
    private static final int POSITION_TICKS = 40;
    private static final FellowshipBook BOOK = new FellowshipBook();
    private static final Set<UUID> CHAT_ON = new HashSet<>();
    private static final Map<UUID, Integer> LAST_HEALTH = new HashMap<>();

    private Fellowships() {}

    public static FellowshipBook book() {
        return BOOK;
    }

    public static long now() {
        return System.currentTimeMillis();
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(FellowshipSyncPayload.ID, FellowshipSyncPayload.CODEC);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            BOOK.clear();
            CHAT_ON.clear();
            LAST_HEALTH.clear();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            BOOK.loggedIn(player.getUuid(), player.getNameForScoreboard());
            Fellowship fellowship = BOOK.of(player.getUuid());
            if (fellowship != null)
                sync(server, fellowship);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BOOK.loggedOut(handler.getPlayer().getUuid(), now()));
        ServerTickEvents.END_SERVER_TICK.register(Fellowships::tick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !FellowshipFriendlyFire.blocks(entity, source.getAttacker()));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (!CHAT_ON.contains(sender.getUuid()) || BOOK.of(sender.getUuid()) == null)
                return true;
            chat(sender, message.getContent().getString());
            return false;
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (hand == Hand.MAIN_HAND && player.isSneaking() && entity instanceof PlayerEntity && world instanceof ServerWorld
                    && player instanceof ServerPlayerEntity serverPlayer && ActionWheels.allowRequest(serverPlayer, false)
                    && ActionWheels.open(serverPlayer, WheelTarget.entity(entity.getId())))
                return ActionResult.SUCCESS;
            return ActionResult.PASS;
        });
        FellowshipWheel.register();
    }

    // ---- actions shared by commands, the screen and the wheel

    public static void invite(ServerPlayerEntity inviter, ServerPlayerEntity invitee) {
        Result result = BOOK.invite(inviter.getUuid(), inviter.getNameForScoreboard(), invitee.getUuid(), now());
        if (result != Result.OK) {
            report(inviter, result, invitee.getNameForScoreboard());
            return;
        }
        inviter.sendMessage(Text.translatable(KEY + "invited", invitee.getNameForScoreboard()), false);
        String name = inviter.getNameForScoreboard();
        invitee.sendMessage(Text.translatable(KEY + "invite", name).append(" ")
                .append(Text.translatable(KEY + "accept").formatted(Formatting.GREEN)
                        .styled(s -> s.withClickEvent(new ClickEvent.RunCommand("/fellowship accept " + name))))
                .append(" ")
                .append(Text.translatable(KEY + "decline").formatted(Formatting.RED)
                        .styled(s -> s.withClickEvent(new ClickEvent.RunCommand("/fellowship decline " + name)))), false);
    }

    public static void accept(ServerPlayerEntity invitee, ServerPlayerEntity inviter) {
        Result result = BOOK.accept(invitee.getUuid(), invitee.getNameForScoreboard(), inviter.getUuid(), now());
        if (result == Result.IN_ANOTHER) {
            invitee.sendMessage(Text.translatable(KEY + "leave_first").formatted(Formatting.RED), false);
            return;
        }
        if (result != Result.OK) {
            report(invitee, result, inviter.getNameForScoreboard());
            return;
        }
        Fellowship fellowship = BOOK.of(invitee.getUuid());
        tell(invitee.getEntityWorld().getServer(), fellowship, Text.translatable(KEY + "joined", invitee.getNameForScoreboard()));
        sync(invitee.getEntityWorld().getServer(), fellowship);
    }

    public static void decline(ServerPlayerEntity invitee, ServerPlayerEntity inviter) {
        if (BOOK.decline(invitee.getUuid(), inviter.getUuid()) != Result.OK) {
            report(invitee, Result.NO_INVITE, inviter.getNameForScoreboard());
            return;
        }
        invitee.sendMessage(Text.translatable(KEY + "you_declined", inviter.getNameForScoreboard()), false);
        inviter.sendMessage(Text.translatable(KEY + "declined", invitee.getNameForScoreboard()), false);
    }

    public static void leave(ServerPlayerEntity player) {
        Fellowship fellowship = BOOK.of(player.getUuid());
        List<Member> before = fellowship == null ? List.of() : fellowship.members();
        Result result = BOOK.leave(player.getUuid());
        if (result != Result.OK) {
            report(player, result, "");
            return;
        }
        player.sendMessage(Text.translatable(KEY + "you_left"), false);
        afterDeparture(player.getEntityWorld().getServer(), fellowship, before, player.getUuid(),
                Text.translatable(KEY + "left", player.getNameForScoreboard()));
    }

    public static void remove(ServerPlayerEntity leader, String name) {
        Member member = member(leader, name);
        if (member == null)
            return;
        Fellowship fellowship = BOOK.of(leader.getUuid());
        List<Member> before = fellowship.members();
        Result result = BOOK.remove(leader.getUuid(), member.id);
        if (result != Result.OK) {
            report(leader, result, member.name);
            return;
        }
        MinecraftServer server = leader.getEntityWorld().getServer();
        ServerPlayerEntity removed = server.getPlayerManager().getPlayer(member.id);
        if (removed != null)
            removed.sendMessage(Text.translatable(KEY + "you_removed"), false);
        afterDeparture(server, fellowship, before, member.id, Text.translatable(KEY + "removed", member.name));
    }

    public static void makeLeader(ServerPlayerEntity leader, String name) {
        Member member = member(leader, name);
        if (member == null)
            return;
        Result result = BOOK.makeLeader(leader.getUuid(), member.id);
        if (result != Result.OK) {
            report(leader, result, member.name);
            return;
        }
        Fellowship fellowship = BOOK.of(leader.getUuid());
        tell(leader.getEntityWorld().getServer(), fellowship, Text.translatable(KEY + "leader", member.name));
        sync(leader.getEntityWorld().getServer(), fellowship);
    }

    public static void disband(ServerPlayerEntity leader) {
        Fellowship fellowship = BOOK.of(leader.getUuid());
        List<Member> members = fellowship == null ? List.of() : fellowship.members();
        Result result = BOOK.disband(leader.getUuid());
        if (result != Result.OK) {
            report(leader, result, "");
            return;
        }
        MinecraftServer server = leader.getEntityWorld().getServer();
        for (Member member : members) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(member.id);
            if (player != null)
                player.sendMessage(Text.translatable(KEY + "disbanded"), false);
        }
        sendReleased(server);
    }

    public static void toggleChat(ServerPlayerEntity player) {
        Fellowship fellowship = BOOK.of(player.getUuid());
        if (fellowship == null) {
            report(player, Result.NOT_MEMBER, "");
            return;
        }
        boolean on = CHAT_ON.add(player.getUuid());
        if (!on)
            CHAT_ON.remove(player.getUuid());
        player.sendMessage(Text.translatable(KEY + (on ? "chat_on" : "chat_off")), false);
        sync(player.getEntityWorld().getServer(), fellowship);
    }

    public static void chat(ServerPlayerEntity sender, String message) {
        Fellowship fellowship = BOOK.of(sender.getUuid());
        if (fellowship == null) {
            report(sender, Result.NOT_MEMBER, "");
            return;
        }
        tell(sender.getEntityWorld().getServer(), fellowship, Text.translatable(KEY + "chat_format", sender.getNameForScoreboard(), message)
                .formatted(Formatting.AQUA));
    }

    // ---- hooks for later stages

    /** Online members in the player's world within range of them, the player included; just the player when solo. */
    public static List<ServerPlayerEntity> membersWithin(ServerPlayerEntity player, double range) {
        Fellowship fellowship = BOOK.of(player.getUuid());
        if (fellowship == null)
            return List.of(player);
        List<ServerPlayerEntity> near = new ArrayList<>();
        for (Member member : fellowship.members()) {
            ServerPlayerEntity other = player.getEntityWorld().getServer().getPlayerManager().getPlayer(member.id);
            if (other != null && other.getEntityWorld() == player.getEntityWorld() && other.squaredDistanceTo(player) <= range * range)
                near.add(other);
        }
        return near;
    }

    /** An even split of a coin amount (in copper); the first shares take the remainder, one copper each. */
    public static long[] splitEvenly(long copper, int shares) {
        long[] split = new long[Math.max(shares, 0)];
        for (int i = 0; i < split.length; i++)
            split[i] = copper / shares + (i < copper % shares ? 1 : 0);
        return split;
    }

    public static boolean sameFellowship(UUID a, UUID b) {
        Fellowship fellowship = BOOK.of(a);
        return fellowship != null && fellowship.has(b);
    }

    // ---- syncing

    private static void tick(MinecraftServer server) {
        int ticks = server.getTicks();
        if (ticks % 20 == 0)
            BOOK.expire(now());
        sendReleased(server);
        if (ticks % HEALTH_TICKS != 0)
            return;
        List<Fellowship> all = BOOK.all();
        for (Fellowship fellowship : all) {
            int health = healthHash(server, fellowship);
            Integer last = LAST_HEALTH.put(fellowship.id, health);
            if (fellowship.changed || last == null || last != health || ticks % POSITION_TICKS == 0)
                sync(server, fellowship);
        }
        if (ticks % 200 == 0)
            LAST_HEALTH.keySet().retainAll(all.stream().map(f -> f.id).toList());
    }

    private static int healthHash(MinecraftServer server, Fellowship fellowship) {
        int hash = 1;
        for (Member member : fellowship.members()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(member.id);
            hash = hash * 31 + (player == null ? -1 : Math.round(player.getHealth() * 2) * 64 + Math.round(player.getMaxHealth()));
        }
        return hash;
    }

    public static void sync(MinecraftServer server, Fellowship fellowship) {
        fellowship.changed = false;
        long now = now();
        List<FellowshipSyncPayload.Entry> entries = new ArrayList<>();
        for (Member member : fellowship.members()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(member.id);
            int secondsLeft = member.online() ? 0 : (int) Math.max(0, (FellowshipBook.GRACE_MILLIS - (now - member.offlineSince())) / 1000);
            if (player == null)
                entries.add(new FellowshipSyncPayload.Entry(member.id, member.name, false, secondsLeft, 0, 0, NO_WORLD, 0, 0));
            else
                entries.add(new FellowshipSyncPayload.Entry(member.id, member.name, member.online(), secondsLeft, player.getHealth(),
                        player.getMaxHealth(), player.getEntityWorld().getRegistryKey().getValue(), player.getBlockX(), player.getBlockZ()));
        }
        for (Member member : fellowship.members()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(member.id);
            if (player != null)
                ServerPlayNetworking.send(player, new FellowshipSyncPayload(fellowship.leader(), CHAT_ON.contains(member.id), entries));
        }
    }

    private static final Identifier NO_WORLD = MiddleEarth.id("none");

    private static void sendReleased(MinecraftServer server) {
        for (UUID id : BOOK.takeReleased()) {
            CHAT_ON.remove(id);
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
            if (player != null)
                ServerPlayNetworking.send(player, FellowshipSyncPayload.none());
        }
    }

    // ---- messages

    private static void afterDeparture(MinecraftServer server, @Nullable Fellowship fellowship, List<Member> before, UUID departed, Text news) {
        if (fellowship == null)
            return;
        if (fellowship.size() == 0) {
            // it ended: the one left behind hears it disbanded
            for (Member member : before) {
                ServerPlayerEntity player = member.id.equals(departed) ? null : server.getPlayerManager().getPlayer(member.id);
                if (player != null)
                    player.sendMessage(Text.translatable(KEY + "disbanded"), false);
            }
        } else {
            tell(server, fellowship, news);
            sync(server, fellowship);
        }
        sendReleased(server);
    }

    private static void tell(MinecraftServer server, Fellowship fellowship, Text text) {
        for (Member member : fellowship.members()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(member.id);
            if (player != null)
                player.sendMessage(text, false);
        }
    }

    private static @Nullable Member member(ServerPlayerEntity leader, String name) {
        Fellowship fellowship = BOOK.of(leader.getUuid());
        if (fellowship == null) {
            report(leader, Result.NOT_MEMBER, "");
            return null;
        }
        for (Member member : fellowship.members())
            if (member.name.equalsIgnoreCase(name))
                return member;
        report(leader, Result.NOT_MEMBER, name);
        return null;
    }

    public static void report(ServerPlayerEntity player, Result result, String name) {
        String key = switch (result) {
            case OK -> null;
            case FULL -> "full";
            case NOT_LEADER -> "not_leader";
            case NOT_MEMBER -> name.isEmpty() ? "no_fellowship" : "not_member";
            case ALREADY_MEMBER -> "already_member";
            case IN_ANOTHER -> "in_another";
            case NO_INVITE -> "no_invite";
            case SELF -> "self";
            case INVITED_ALREADY -> "invited_already";
        };
        if (key != null)
            player.sendMessage(Text.translatable(KEY + key, name).formatted(Formatting.RED), false);
    }
}
