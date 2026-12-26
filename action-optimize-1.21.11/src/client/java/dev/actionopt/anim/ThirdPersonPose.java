package dev.actionopt.anim;

import dev.actionopt.config.ActionConfig;

/** Pure-math third-person pose offsets; all fields are added on top of vanilla angles. */
public final class ThirdPersonPose {
    public float headPitch, headYaw;
    public float bodyPitch, bodyYaw, bodyRoll;
    public float rArmPitch, rArmYaw, rArmRoll;
    public float lArmPitch, lArmYaw, lArmRoll;
    public float rLegPitch, rLegYaw, rLegRoll;
    public float lLegPitch, lLegYaw, lLegRoll;
    public float rArmBend, lArmBend;
    public float rLegBend, lLegBend;
    public boolean limbArticulation;
    public float strafeRoll;
    public float swingYaw;
    public float airArmPitch;
    public float airBodyPitch;
    public float bodyPitchValue;
    public float armPitchValue;
    public float legPitchValue;

    public static ThirdPersonPose compute(PoseInput in, ActionConfig cfg) {
        ThirdPersonPose p = new ThirdPersonPose();
        if (in.gliding || in.swimming || in.vehicle || in.sneaking) {
            return p;
        }
        float dist = clamp(in.limbDistance, 0.0f, 1.0f);
        float idle = 1.0f - dist;
        float breath = (float) Math.sin(in.animationProgress * 0.07f);
        float stride = in.limbAngle;
        float cos = (float) Math.cos(stride);
        boolean sprint = in.sprinting;
        boolean moving = dist > 0.05f;
        boolean air = !in.grounded;

        // Idle breathing + sprint lean; torso is pivoted at the hips by LimbBender.
        float lean = 0.0f;
        if (sprint) {
            lean += 0.175f + 0.018f * (float) Math.sin(stride * 2.0f);
        } else if (moving) {
            lean += 0.045f * dist;
        }
        if (air) {
            float a = 0.075f + 0.03f * clamp(in.fall * 0.35f, 0.0f, 1.0f);
            lean += a;
            p.airBodyPitch = a;
        }
        lean += 0.035f * breath * idle;
        p.bodyPitch = lean;
        p.bodyPitchValue = lean;

        float roll = 0.0f;
        if (moving && Math.abs(in.strafe) > 0.05f) {
            roll += -in.strafe * (0.075f + 0.06f * dist);
        }
        if (sprint) {
            roll += 0.014f * (float) Math.sin(stride);
        }
        p.bodyRoll = roll;
        p.strafeRoll = Math.abs(roll);

        // Head keeps looking ahead while the torso leans.
        p.headPitch = -lean * 0.55f;

        // Torso twist while swinging.
        float sw = clamp(in.handSwingProgress, 0.0f, 1.0f);
        if (in.swingActive && sw > 0.001f) {
            float s = (float) Math.sin(Math.sqrt(sw) * Math.PI);
            p.bodyYaw = 0.17f * s;
            p.swingYaw = Math.abs(p.bodyYaw);
            p.rArmPitch = -0.28f * s;
            p.rArmYaw = -0.22f * s;
            p.rArmRoll = 0.12f * s;
            p.rArmBend = Math.max(p.rArmBend, 0.65f * s);
        }

        // Arm swing / breathing.
        float armSwing = sprint ? 0.22f : 0.08f * dist;
        p.rArmPitch += armSwing * cos;
        p.lArmPitch -= armSwing * cos;
        p.rArmRoll += 0.025f * breath * idle;
        p.lArmRoll -= 0.025f * breath * idle;

        // Leg extension offsets.
        float legSwing = sprint ? 0.14f : 0.06f * dist;
        p.rLegPitch += legSwing * cos;
        p.lLegPitch -= legSwing * cos;

        // Air pose.
        if (air) {
            float rise = clamp(in.rise, 0.0f, 1.0f);
            float fall = clamp(in.fall * 0.35f, 0.0f, 1.0f);
            p.airArmPitch = 0.34f * rise - 0.30f * fall - 0.16f;
            p.rArmPitch += p.airArmPitch;
            p.lArmPitch += p.airArmPitch;
            p.rLegPitch += 0.18f * fall;
            p.lLegPitch += 0.26f * fall;
            p.rArmRoll -= 0.10f;
            p.lArmRoll += 0.10f;
        }

        // Elbow bends (positive = forearm folds).
        float elbow;
        if (in.armsBusy || in.usingItem) {
            elbow = 0.25f;
        } else if (air) {
            elbow = 0.48f + 0.28f * clamp(in.fall * 0.35f, 0.0f, 1.0f) + 0.14f * clamp(in.rise, 0.0f, 1.0f);
        } else if (sprint) {
            elbow = 0.86f + 0.22f * Math.max(0.0f, cos);
        } else if (moving) {
            elbow = 0.28f + 0.16f * dist + 0.12f * Math.max(0.0f, cos);
        } else {
            elbow = 0.18f + 0.02f * breath;
        }
        p.rArmBend = Math.max(p.rArmBend, elbow);
        p.lArmBend = Math.max(p.lArmBend, sprint ? 0.86f + 0.22f * Math.max(0.0f, -cos) : elbow);
        p.rArmBend = clamp(p.rArmBend, 0.0f, 1.35f);
        p.lArmBend = clamp(p.lArmBend, 0.0f, 1.35f);

        // Knee bends.
        float kneeR, kneeL;
        if (air) {
            float rise = clamp(in.rise, 0.0f, 1.0f);
            float fall = clamp(in.fall * 0.35f, 0.0f, 1.0f);
            kneeR = 0.42f + 0.34f * fall + 0.18f * rise;
            kneeL = 0.42f + 0.38f * fall + 0.22f * rise;
        } else if (sprint) {
            kneeR = 0.40f + 0.44f * Math.max(0.0f, -cos);
            kneeL = 0.40f + 0.44f * Math.max(0.0f, cos);
        } else if (moving) {
            kneeR = 0.14f + 0.34f * dist * Math.max(0.0f, -cos) + 0.10f * dist;
            kneeL = 0.14f + 0.34f * dist * Math.max(0.0f, cos) + 0.10f * dist;
        } else {
            kneeR = 0.04f + 0.015f * breath * idle;
            kneeL = 0.04f + 0.015f * breath * idle;
        }
        float strafeBend = 0.10f * Math.abs(in.strafe) * dist;
        p.rLegBend = clamp(kneeR + strafeBend, 0.0f, 1.30f);
        p.lLegBend = clamp(kneeL + strafeBend, 0.0f, 1.30f);

        p.limbArticulation = cfg.tpLimbBend;
        p.armPitchValue = Math.abs(p.rArmPitch) + Math.abs(p.lArmPitch);
        p.legPitchValue = Math.abs(p.rLegPitch) + Math.abs(p.lLegPitch);
        return p;
    }

    private static float clamp(float v, float a, float b) {
        return v < a ? a : (v > b ? b : v);
    }
}
