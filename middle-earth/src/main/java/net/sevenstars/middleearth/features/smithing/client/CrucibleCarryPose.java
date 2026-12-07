package net.sevenstars.middleearth.features.smithing.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.item.CruciblePour;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;

/**
 * Third person: Locking Crucible Tongs, or a Crucible by hand, are carried two-handed, both arms held out level in front,
 * following the head a little. Pouring at a Casting Bench, the arms dip as the crucible tips.
 */
public final class CrucibleCarryPose {
    public static final RenderStateDataKey<Boolean> CARRY = RenderStateDataKey.create(() -> "middle-earth:crucible_carry");
    public static final RenderStateDataKey<Float> POUR = RenderStateDataKey.create(() -> "middle-earth:crucible_pour");
    private static final float PITCH = -1.25F, INWARD = 0.4F, FOLLOW = 0.4F, DIP = 0.35F;

    private CrucibleCarryPose() {}

    public static boolean carrying(PlayerEntity player) {
        return CrucibleTongsItem.isCrucibleTongs(player.getMainHandStack()) || player.getMainHandStack().isOf(SmithingItems.CRUCIBLE);
    }

    /** How far over the player's crucible lies in a pour, 0 to 1, or 0 when not pouring. */
    public static float pour(PlayerEntity player, float tickProgress) {
        float age = age(player, tickProgress);
        return age < 0 ? 0 : CruciblePour.roll(age);
    }

    /** Ticks into the pour the player's main-hand tongs are running, or -1. */
    public static float age(PlayerEntity player, float tickProgress) {
        CruciblePour pour = player.getMainHandStack().get(DataComponentTypesME.CRUCIBLE_POUR);
        if (pour == null) return -1;
        float age = player.getEntityWorld().getTime() - pour.start() + tickProgress;
        return age < 0 || age > CruciblePour.TICKS ? -1 : age;
    }

    public static void poseArms(BipedEntityModel<?> model, float pour) {
        float pitch = PITCH + DIP * pour + model.head.pitch * FOLLOW, yaw = model.head.yaw * FOLLOW;
        model.rightArm.pitch = pitch;
        model.rightArm.yaw = yaw - INWARD;
        model.rightArm.roll = 0F;
        model.leftArm.pitch = pitch;
        model.leftArm.yaw = yaw + INWARD;
        model.leftArm.roll = 0F;
    }
}
