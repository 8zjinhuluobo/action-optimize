package dev.actionopt.anim;

import net.minecraft.client.render.entity.model.BipedEntityModel;

/** Adds ThirdPersonPose offsets on top of the vanilla biped angles. */
public final class ModelPoseApplier {
    private ModelPoseApplier() {
    }

    public static void apply(BipedEntityModel<?> m, ThirdPersonPose p) {
        m.head.pitch += p.headPitch;
        m.head.yaw += p.headYaw;
        m.body.pitch += p.bodyPitch;
        m.body.yaw += p.bodyYaw;
        m.body.roll += p.bodyRoll;
        m.rightArm.pitch += p.rArmPitch;
        m.rightArm.yaw += p.rArmYaw;
        m.rightArm.roll += p.rArmRoll;
        m.leftArm.pitch += p.lArmPitch;
        m.leftArm.yaw += p.lArmYaw;
        m.leftArm.roll += p.lArmRoll;
        m.rightLeg.pitch += p.rLegPitch;
        m.rightLeg.yaw += p.rLegYaw;
        m.rightLeg.roll += p.rLegRoll;
        m.leftLeg.pitch += p.lLegPitch;
        m.leftLeg.yaw += p.lLegYaw;
        m.leftLeg.roll += p.lLegRoll;
    }
}
