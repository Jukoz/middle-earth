package net.sevenstars.middleearth.client.renderer.remains;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import org.jetbrains.annotations.Nullable;

/**
 * A biped with no animation: armour drawn on remains takes its limb angles from a {@link State} instead of a walk
 * cycle, and parts the state leaves out are shrunk to nothing. Used both as the context model ME's armour renderers
 * copy from and as the model vanilla armour is drawn with.
 */
@Environment(EnvType.CLIENT)
final class RemainsPoseModel extends BipedEntityModel<BipedEntityRenderState> {
    RemainsPoseModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setAngles(BipedEntityRenderState state) {
        resetTransforms();
        if (!(state instanceof State pose)) return;
        show(head, pose.head);
        show(body, pose.body);
        limb(rightArm, pose.rightArm);
        limb(leftArm, pose.leftArm);
        limb(rightLeg, pose.rightLeg);
        limb(leftLeg, pose.leftLeg);
    }

    private static void show(ModelPart part, boolean shown) {
        if (!shown) part.xScale = part.yScale = part.zScale = 0F;
    }

    private static void limb(ModelPart part, float @Nullable [] degrees) {
        if (degrees == null) {
            show(part, false);
            return;
        }
        part.pitch = (float) Math.toRadians(degrees[0]);
        part.yaw = (float) Math.toRadians(degrees[1]);
        part.roll = (float) Math.toRadians(degrees[2]);
    }

    /** One piece of worn gear: which parts show and how the limbs lie. Kept per block until its draw is done. */
    static final class State extends BipedEntityRenderState {
        boolean head;
        boolean body;
        float @Nullable [] rightArm;
        float @Nullable [] leftArm;
        float @Nullable [] rightLeg;
        float @Nullable [] leftLeg;

        void helm() {
            head = true;
            body = false;
            rightArm = leftArm = rightLeg = leftLeg = null;
        }

        void chest(RemainsAnchors.Chest chest) {
            head = false;
            body = true;
            rightArm = chest.rightArm();
            leftArm = chest.leftArm();
            rightLeg = chest.rightLeg();
            leftLeg = chest.leftLeg();
        }
    }
}
