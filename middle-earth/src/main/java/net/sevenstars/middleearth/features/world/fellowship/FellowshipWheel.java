package net.sevenstars.middleearth.features.world.fellowship;

import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipBook.Fellowship;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelContext;

/** Hooks for the player wheel (action_wheel/fellowship_player.json): invite the player you look at, or remove them. */
final class FellowshipWheel {
    private FellowshipWheel() {}

    static void register() {
        ActionWheels.registerCondition(MiddleEarth.id("fellowship_any"), (context, args) -> canInvite(context) || canRemove(context));
        ActionWheels.registerCondition(MiddleEarth.id("fellowship_can_invite"), (context, args) -> canInvite(context));
        ActionWheels.registerCondition(MiddleEarth.id("fellowship_can_remove"), (context, args) -> canRemove(context));
        ActionWheels.registerAction(MiddleEarth.id("fellowship_invite"), (context, args) -> {
            if (context.entity() instanceof ServerPlayerEntity other)
                Fellowships.invite(context.player(), other);
        });
        ActionWheels.registerAction(MiddleEarth.id("fellowship_remove"), (context, args) -> {
            if (context.entity() instanceof ServerPlayerEntity other)
                Fellowships.remove(context.player(), other.getNameForScoreboard());
        });
    }

    private static boolean canInvite(WheelContext context) {
        if (!(context.entity() instanceof ServerPlayerEntity other) || other == context.player())
            return false;
        FellowshipBook book = Fellowships.book();
        Fellowship mine = book.of(context.player().getUuid());
        return book.of(other.getUuid()) == null
                && (mine == null || mine.leader().equals(context.player().getUuid()) && mine.size() < FellowshipBook.MAX_MEMBERS);
    }

    private static boolean canRemove(WheelContext context) {
        if (!(context.entity() instanceof ServerPlayerEntity other) || other == context.player())
            return false;
        Fellowship mine = Fellowships.book().of(context.player().getUuid());
        return mine != null && mine.leader().equals(context.player().getUuid()) && mine.has(other.getUuid());
    }
}
