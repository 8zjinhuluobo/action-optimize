package dev.actionopt.anim;

import net.minecraft.client.model.ModelPart;

/** Rolling telemetry consumed by the in-game AutoTest and shown on the config screen. */
public final class Telemetry {
    public static int tpFrames;
    public static int fpFrames;
    public static float idleBodyPitch;
    public static float maxBodyPitch;
    public static float maxArmPitch;
    public static float maxLegPitch;
    public static float maxElbow;
    public static float maxKnee;
    public static float maxSwingYaw;
    public static float maxStrafeRoll;
    public static float maxAirArmPitch;
    public static float maxAirBodyPitch;
    public static int pelvisVisibleFrames;
    public static float lastPelvisMinY = 99;
    public static float lastPelvisMaxY = -99;
    public static float lastBodyPivotY = 0;

    private Telemetry() {
    }

    public static void reset() {
        tpFrames = 0;
        fpFrames = 0;
        idleBodyPitch = 0;
        maxBodyPitch = 0;
        maxArmPitch = 0;
        maxLegPitch = 0;
        maxElbow = 0;
        maxKnee = 0;
        maxSwingYaw = 0;
        maxStrafeRoll = 0;
        maxAirArmPitch = 0;
        maxAirBodyPitch = 0;
        pelvisVisibleFrames = 0;
        lastPelvisMinY = 99;
        lastPelvisMaxY = -99;
        lastBodyPivotY = 0;
    }

    public static void recordThirdPerson(ThirdPersonPose p, float headYaw, float bodyYaw, float bodyRoll,
                                         ModelPart pelvis, float bodyPivotY) {
        tpFrames++;
        idleBodyPitch = p.bodyPitchValue;
        maxBodyPitch = Math.max(maxBodyPitch, Math.abs(p.bodyPitchValue));
        maxArmPitch = Math.max(maxArmPitch, p.armPitchValue);
        maxLegPitch = Math.max(maxLegPitch, p.legPitchValue);
        maxElbow = Math.max(maxElbow, Math.max(p.rArmBend, p.lArmBend));
        maxKnee = Math.max(maxKnee, Math.max(p.rLegBend, p.lLegBend));
        maxSwingYaw = Math.max(maxSwingYaw, p.swingYaw);
        maxStrafeRoll = Math.max(maxStrafeRoll, p.strafeRoll);
        maxAirArmPitch = Math.max(maxAirArmPitch, Math.abs(p.airArmPitch));
        maxAirBodyPitch = Math.max(maxAirBodyPitch, Math.abs(p.airBodyPitch));
        lastBodyPivotY = bodyPivotY;
        if (pelvis != null && pelvis.visible && !pelvis.hidden) {
            pelvisVisibleFrames++;
            lastPelvisMinY = LimbBender.lastPelvisMinY;
            lastPelvisMaxY = LimbBender.lastPelvisMaxY;
        }
    }
}
