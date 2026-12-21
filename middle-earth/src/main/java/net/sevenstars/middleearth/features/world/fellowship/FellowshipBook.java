package net.sevenstars.middleearth.features.world.fellowship;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The fellowship rules, apart from players and packets so tests can drive them with plain ids and a clock in
 * milliseconds. Fellowships live only in memory: invites last a minute, a member who logs out keeps their place for
 * five minutes, leadership passes to the earliest joiner, and a fellowship with one member left disbands.
 * Every change returns what happened; the server layer turns that into messages and syncs.
 */
public final class FellowshipBook {
    public static final int MAX_MEMBERS = 8;
    public static final long INVITE_MILLIS = 60_000;
    public static final long GRACE_MILLIS = 5 * 60_000;

    public enum Result {
        OK, FULL, NOT_LEADER, NOT_MEMBER, ALREADY_MEMBER, IN_ANOTHER, NO_INVITE, SELF, INVITED_ALREADY
    }

    /** One member, in join order; offlineSince is the logout time while they keep their place, or -1 online. */
    public static final class Member {
        public final UUID id;
        public String name;
        long offlineSince = -1;

        Member(UUID id, String name) {
            this.id = id;
            this.name = name;
        }

        public boolean online() {
            return offlineSince < 0;
        }

        public long offlineSince() {
            return offlineSince;
        }
    }

    public static final class Fellowship {
        public final UUID id = UUID.randomUUID();
        UUID leader;
        final LinkedHashMap<UUID, Member> members = new LinkedHashMap<>();
        // set on every membership change, cleared by the server layer once synced
        public boolean changed = true;

        public UUID leader() {
            return leader;
        }

        public List<Member> members() {
            return List.copyOf(members.values());
        }

        public boolean has(UUID player) {
            return members.containsKey(player);
        }

        public int size() {
            return members.size();
        }
    }

    private record Invite(String inviterName, long expires) {}

    private final Map<UUID, Fellowship> byPlayer = new HashMap<>();
    // invitee -> inviter -> invite
    private final Map<UUID, Map<UUID, Invite>> invites = new HashMap<>();
    // players who just lost their fellowship, for the server layer to clear their screens
    private final List<UUID> released = new ArrayList<>();

    public @Nullable Fellowship of(UUID player) {
        return byPlayer.get(player);
    }

    public List<Fellowship> all() {
        return byPlayer.values().stream().distinct().toList();
    }

    public Result invite(UUID inviter, String inviterName, UUID invitee, long now) {
        if (inviter.equals(invitee))
            return Result.SELF;
        Fellowship fellowship = byPlayer.get(inviter);
        if (fellowship != null) {
            if (!fellowship.leader.equals(inviter))
                return Result.NOT_LEADER;
            if (fellowship.has(invitee))
                return Result.ALREADY_MEMBER;
            if (fellowship.size() >= MAX_MEMBERS)
                return Result.FULL;
        }
        if (byPlayer.containsKey(invitee))
            return Result.IN_ANOTHER;
        Map<UUID, Invite> mine = invites.computeIfAbsent(invitee, id -> new HashMap<>());
        Invite old = mine.get(inviter);
        if (old != null && old.expires > now)
            return Result.INVITED_ALREADY;
        mine.put(inviter, new Invite(inviterName, now + INVITE_MILLIS));
        return Result.OK;
    }

    public boolean hasInvite(UUID invitee, UUID inviter, long now) {
        Invite invite = invites.getOrDefault(invitee, Map.of()).get(inviter);
        return invite != null && invite.expires > now;
    }

    /** Joins the inviter's fellowship, or forms one with the inviter as leader. */
    public Result accept(UUID invitee, String inviteeName, UUID inviter, long now) {
        if (!hasInvite(invitee, inviter, now))
            return Result.NO_INVITE;
        if (byPlayer.containsKey(invitee))
            return Result.IN_ANOTHER;
        Fellowship fellowship = byPlayer.get(inviter);
        if (fellowship == null) {
            fellowship = new Fellowship();
            fellowship.leader = inviter;
            fellowship.members.put(inviter, new Member(inviter, invites.get(invitee).get(inviter).inviterName()));
            byPlayer.put(inviter, fellowship);
        } else if (!fellowship.leader.equals(inviter)) {
            return Result.NOT_LEADER;
        } else if (fellowship.size() >= MAX_MEMBERS) {
            return Result.FULL;
        }
        fellowship.members.put(invitee, new Member(invitee, inviteeName));
        fellowship.changed = true;
        byPlayer.put(invitee, fellowship);
        invites.remove(invitee);
        return Result.OK;
    }

    public Result decline(UUID invitee, UUID inviter) {
        Map<UUID, Invite> mine = invites.get(invitee);
        if (mine == null || mine.remove(inviter) == null)
            return Result.NO_INVITE;
        if (mine.isEmpty())
            invites.remove(invitee);
        return Result.OK;
    }

    public Result leave(UUID player) {
        Fellowship fellowship = byPlayer.get(player);
        if (fellowship == null)
            return Result.NOT_MEMBER;
        drop(fellowship, player);
        return Result.OK;
    }

    public Result remove(UUID leader, UUID member) {
        Fellowship fellowship = byPlayer.get(leader);
        if (fellowship == null)
            return Result.NOT_MEMBER;
        if (!fellowship.leader.equals(leader))
            return Result.NOT_LEADER;
        if (leader.equals(member))
            return Result.SELF;
        if (!fellowship.has(member))
            return Result.NOT_MEMBER;
        drop(fellowship, member);
        return Result.OK;
    }

    public Result makeLeader(UUID leader, UUID member) {
        Fellowship fellowship = byPlayer.get(leader);
        if (fellowship == null)
            return Result.NOT_MEMBER;
        if (!fellowship.leader.equals(leader))
            return Result.NOT_LEADER;
        if (!fellowship.has(member))
            return Result.NOT_MEMBER;
        fellowship.leader = member;
        fellowship.changed = true;
        return Result.OK;
    }

    public Result disband(UUID leader) {
        Fellowship fellowship = byPlayer.get(leader);
        if (fellowship == null)
            return Result.NOT_MEMBER;
        if (!fellowship.leader.equals(leader))
            return Result.NOT_LEADER;
        end(fellowship);
        return Result.OK;
    }

    public void loggedOut(UUID player, long now) {
        Fellowship fellowship = byPlayer.get(player);
        if (fellowship != null) {
            fellowship.members.get(player).offlineSince = now;
            fellowship.changed = true;
        }
        invites.remove(player);
    }

    public void loggedIn(UUID player, String name) {
        Fellowship fellowship = byPlayer.get(player);
        if (fellowship != null) {
            Member member = fellowship.members.get(player);
            member.offlineSince = -1;
            member.name = name;
            fellowship.changed = true;
        }
    }

    /** Drops members whose five minutes ran out and forgets old invites. */
    public void expire(long now) {
        for (Fellowship fellowship : all()) {
            List<UUID> gone = new ArrayList<>();
            for (Member member : fellowship.members.values())
                if (!member.online() && now - member.offlineSince >= GRACE_MILLIS)
                    gone.add(member.id);
            for (UUID id : gone)
                if (byPlayer.get(id) == fellowship)
                    drop(fellowship, id);
        }
        for (Iterator<Map<UUID, Invite>> it = invites.values().iterator(); it.hasNext(); ) {
            Map<UUID, Invite> mine = it.next();
            mine.values().removeIf(invite -> invite.expires <= now);
            if (mine.isEmpty())
                it.remove();
        }
    }

    /** Players who left, were removed or dropped, or whose fellowship ended, since the last call. */
    public List<UUID> takeReleased() {
        List<UUID> ended = List.copyOf(released);
        released.clear();
        return ended;
    }

    public void clear() {
        byPlayer.clear();
        invites.clear();
        released.clear();
    }

    private void drop(Fellowship fellowship, UUID player) {
        fellowship.members.remove(player);
        byPlayer.remove(player);
        released.add(player);
        fellowship.changed = true;
        if (fellowship.size() <= 1) {
            end(fellowship);
            return;
        }
        if (fellowship.leader.equals(player))
            fellowship.leader = fellowship.members.keySet().iterator().next();
    }

    private void end(Fellowship fellowship) {
        for (UUID member : fellowship.members.keySet()) {
            byPlayer.remove(member);
            released.add(member);
        }
        fellowship.members.clear();
    }
}
