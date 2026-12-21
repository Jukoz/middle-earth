package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Result;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipFriendlyFire;
import net.sevenstars.middleearth.features.world.fellowship.Fellowships;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** World Update stage 1f tests: fellowship membership rules and friendly fire. */
public class FellowshipTests {
    private static UUID join(FellowshipBook book, UUID leader, long now) {
        UUID member = UUID.randomUUID();
        book.invite(leader, "leader", member, now);
        book.accept(member, "member", leader, now);
        return member;
    }

    @GameTest
    public void invitesFormAndCapAtEight(TestContext context) {
        FellowshipBook book = new FellowshipBook();
        UUID leader = UUID.randomUUID();
        UUID first = join(book, leader, 0);
        context.assertTrue(book.of(leader) != null && book.of(leader) == book.of(first), "accepting forms one fellowship");
        context.assertEquals(leader, book.of(leader).leader(), "the inviter leads");
        context.assertEquals(Result.NOT_LEADER, book.invite(first, "member", UUID.randomUUID(), 0), "only the leader invites");
        for (int i = 2; i < FellowshipBook.MAX_MEMBERS; i++)
            join(book, leader, 0);
        context.assertEquals(FellowshipBook.MAX_MEMBERS, book.of(leader).size(), "eight members");
        context.assertEquals(Result.FULL, book.invite(leader, "leader", UUID.randomUUID(), 0), "a ninth is refused");
        context.complete();
    }

    @GameTest
    public void invitesRunOutAndOneFellowshipEach(TestContext context) {
        FellowshipBook book = new FellowshipBook();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        book.invite(a, "a", b, 0);
        context.assertEquals(Result.NO_INVITE, book.accept(b, "b", a, FellowshipBook.INVITE_MILLIS), "an invite lasts a minute");
        book.invite(a, "a", b, 0);
        book.invite(c, "c", b, 0);
        context.assertEquals(Result.OK, book.accept(b, "b", a, 1000), "accepted");
        context.assertEquals(Result.NO_INVITE, book.accept(b, "b", c, 1000), "joining drops your other invites");
        UUID d = UUID.randomUUID();
        join(book, d, 0);
        context.assertEquals(Result.IN_ANOTHER, book.invite(d, "d", b, 0), "a member can't be invited elsewhere");
        context.assertEquals(Result.SELF, book.invite(a, "a", a, 0), "no inviting yourself");
        context.complete();
    }

    @GameTest
    public void leadershipPassesAndOneMemberDisbands(TestContext context) {
        FellowshipBook book = new FellowshipBook();
        UUID leader = UUID.randomUUID();
        UUID first = join(book, leader, 0);
        UUID second = join(book, leader, 0);
        book.takeReleased();
        book.leave(leader);
        context.assertEquals(first, book.of(first).leader(), "the earliest joiner leads next");
        context.assertEquals(Result.NOT_LEADER, book.remove(second, first), "members can't remove");
        context.assertEquals(Result.OK, book.remove(first, second), "the leader removes");
        context.assertTrue(book.of(first) == null, "one member left disbands it");
        List<UUID> released = new ArrayList<>(book.takeReleased());
        context.assertTrue(released.containsAll(List.of(leader, first, second)), "everyone who lost it is told");
        context.complete();
    }

    @GameTest
    public void loggedOutMembersKeepTheirPlaceFiveMinutes(TestContext context) {
        FellowshipBook book = new FellowshipBook();
        UUID leader = UUID.randomUUID();
        UUID first = join(book, leader, 0);
        UUID second = join(book, leader, 0);
        book.loggedOut(leader, 1000);
        book.expire(1000 + FellowshipBook.GRACE_MILLIS - 1);
        context.assertTrue(book.of(leader) != null && !book.of(first).members().getFirst().online(), "still a member while away");
        book.loggedOut(second, 2000);
        book.loggedIn(second, "second");
        book.expire(1000 + FellowshipBook.GRACE_MILLIS);
        context.assertTrue(book.of(leader) == null, "dropped after five minutes");
        context.assertEquals(first, book.of(first).leader(), "and leadership passed on");
        context.assertTrue(book.of(second) != null, "a member who came back stays");
        context.complete();
    }

    @GameTest
    public void coinSplitsEvenly(TestContext context) {
        long[] split = Fellowships.splitEvenly(100, 3);
        context.assertTrue(split[0] == 34 && split[1] == 33 && split[2] == 33, "100 copper in three: 34, 33, 33");
        context.assertEquals(0, Fellowships.splitEvenly(5, 0).length, "no shares, nothing split");
        context.complete();
    }

    @GameTest
    public void membersCantHurtEachOtherOrTheirPets(TestContext context) {
        ServerPlayerEntity a = context.createMockCreativeServerPlayerInWorld();
        ServerPlayerEntity b = context.createMockCreativeServerPlayerInWorld();
        WolfEntity wolf = context.spawnEntity(EntityType.WOLF, new BlockPos(1, 2, 1));
        wolf.setTamedBy(b);
        FellowshipBook book = Fellowships.book();
        book.invite(a.getUuid(), "a", b.getUuid(), Fellowships.now());
        book.accept(b.getUuid(), "b", a.getUuid(), Fellowships.now());
        try {
            context.assertTrue(FellowshipFriendlyFire.blocks(b, a), "a member's hit on a member is stopped");
            ArrowEntity arrow = new ArrowEntity(EntityType.ARROW, context.getWorld());
            arrow.setOwner(a);
            context.assertTrue(FellowshipFriendlyFire.blocks(b, arrow), "so is a member's arrow");
            context.assertTrue(!FellowshipFriendlyFire.blocks(a, a), "your own harm is your own");
            float health = wolf.getHealth();
            wolf.damage(context.getWorld(), context.getWorld().getDamageSources().playerAttack(a), 4);
            context.assertEquals(health, wolf.getHealth(), "a member's pet takes no damage");
            context.assertTrue(!wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100), a), "nor harmful effects");
            context.assertTrue(wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100), a), "helpful effects still land");
            book.leave(a.getUuid());
            wolf.damage(context.getWorld(), context.getWorld().getDamageSources().playerAttack(a), 4);
            context.assertTrue(wolf.getHealth() < health, "outside the fellowship the hit lands");
        } finally {
            book.leave(a.getUuid());
            book.leave(b.getUuid());
            book.takeReleased();
        }
        context.complete();
    }
}
