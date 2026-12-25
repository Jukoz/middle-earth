package net.sevenstars.middleearth.entity.beasts.cave_troll;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

// How far the walk, run and smash animations carry a rider from its seat
final class CaveTrollSeats {
    private CaveTrollSeats() {
    }

    static Vec3d offset(CaveTrollEntity troll, Entity passenger) {
        LivingEntity rider = troll.getControllingPassenger();
        boolean saddled = troll.hasSaddleEquipped();
        boolean inFront = passenger.equals(rider) || !saddled;
        boolean sprinting = troll.isCharging() || rider != null && rider.isSprinting();

        float animationSpeed = Math.min(troll.limbAnimator.getSpeed(), 1.0f);
        float animationProgress = troll.limbAnimator.getAnimationProgress() * MathHelper.RADIANS_PER_DEGREE * 18;
        // frequency is calculated by dividing the speed of the animation by the duration of the animation.
        float frequency = sprinting ? CaveTrollEntity.RUN_ANIMATION_SPEED / CaveTrollEntity.RUN_LOOP_SECONDS : CaveTrollEntity.WALK_ANIMATION_SPEED / CaveTrollEntity.WALK_LOOP_SECONDS;
        float stride = frequency * animationProgress;

        // The front rider bobs with every footfall, a side rider with every other
        float bob = inFront ? 2 * stride : stride;
        double y = sprinting ? -MathHelper.cos(bob) * 0.06 * animationSpeed : MathHelper.sin(bob) * 0.02;
        if(!inFront && isLeft(troll, passenger)) {
            y = -y;
        }
        if(sprinting) {
            y += inFront ? 0.1 : 0.15;
        }
        double side = sprinting ? MathHelper.sin(stride - (4f/15f)*MathHelper.PI) * (inFront ? 0.225 : 0.15) : MathHelper.sin(stride) * 0.04;
        double front = sprinting ? 0.35 : 0;
        if(!saddled) {
            y -= 0.32;
            front += 0.5;
        }

        if(troll.getEntityWorld().isClient() && troll.smashingAnimationState.isRunning()) {
            long elapsed = troll.smashingAnimationState.getTimeInMilliseconds(troll.age);
            float lean = MathHelper.sin((elapsed / 2000.0F) * 2 * MathHelper.PI); // Once around over the duration of the animation
            if(elapsed < 1000) {
                front -= lean * 0.3;
            }
            else {
                front -= lean * (inFront ? 2f : 1.8f);
                y += lean * 0.3f;
            }
        }

        return new Vec3d(side, y, front).rotateY(-troll.getBodyYaw() * MathHelper.RADIANS_PER_DEGREE);
    }

    // It moves inverted to the right one
    private static boolean isLeft(CaveTrollEntity troll, Entity passenger) {
        List<Entity> passengers = troll.getPassengerList();
        return passengers.size() >= 3 && passenger.equals(passengers.get(2));
    }
}
