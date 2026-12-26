package dev.actionopt.anim;

import dev.actionopt.config.ActionConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** First-person held-item motion, landing bounce impulse and landing dust ring. */
public final class FirstPersonFx {
    public static float landingImpulse;
    public static int landingEvents;
    public static int landingDust;
    public static int fpFrames;
    public static float maxSprintOffset;
    public static float maxLandingOffset;
    public static float maxSwingOffset;
    public static float maxEquipOffset;
    public static float maxIdleOffset;
    private static boolean prevOnGround = true;
    private static float airFallMax;
    private static boolean wasAirborne;

    private FirstPersonFx() {
    }

    public static void reset() {
        landingImpulse = 0;
        landingEvents = 0;
        landingDust = 0;
        fpFrames = 0;
        maxSprintOffset = 0;
        maxLandingOffset = 0;
        maxSwingOffset = 0;
        maxEquipOffset = 0;
        maxIdleOffset = 0;
        prevOnGround = true;
        airFallMax = 0;
        wasAirborne = false;
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            landingImpulse = 0;
            prevOnGround = true;
            wasAirborne = false;
            return;
        }
        boolean onGround = player.isOnGround();
        if (!onGround) {
            airFallMax = Math.max(airFallMax, (float) player.fallDistance);
            wasAirborne = true;
        }
        if (onGround && wasAirborne) {
            float fall = Math.max(airFallMax, (float) player.fallDistance);
            if (fall > 0.4f) {
                landingImpulse = MathHelper.clamp(fall / 3.2f, 0.35f, 1.0f);
                landingEvents++;
                if (ActionConfig.get().enabled && ActionConfig.get().particles) {
                    spawnDustRing(client, player, landingImpulse);
                }
            }
            wasAirborne = false;
            airFallMax = 0;
        }
        prevOnGround = onGround;
        landingImpulse *= 0.86f;
        if (landingImpulse < 0.004f) landingImpulse = 0;
    }

    private static void spawnDustRing(MinecraftClient client, ClientPlayerEntity player, float strength) {
        int count = 12 + Math.round(strength * 4f);
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2.0 * i) / count + player.age * 0.13;
            double r = 0.55 + 0.12 * Math.sin(i * 2.1);
            double x = player.getX() + Math.cos(a) * r;
            double z = player.getZ() + Math.sin(a) * r;
            double vx = Math.cos(a) * (0.12 + 0.10 * strength);
            double vz = Math.sin(a) * (0.12 + 0.10 * strength);
            client.world.addParticleClient(ParticleTypes.CLOUD, x, player.getY() + 0.06, z, vx, 0.035 + 0.02 * strength, vz);
            landingDust++;
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 2.0 * i / 4.0 + 0.4;
            client.world.addParticleClient(ParticleTypes.CRIT, player.getX() + Math.cos(a) * 0.35, player.getY() + 0.1,
                    player.getZ() + Math.sin(a) * 0.35, Math.cos(a) * 0.15, 0.08, Math.sin(a) * 0.15);
            landingDust++;
        }
    }

    public static void apply(MatrixStack matrices, ClientPlayerEntity player, Hand hand, float swingProgress,
                             float equipProgress, float tickDelta) {
        ActionConfig cfg = ActionConfig.get();
        if (!cfg.enabled || !cfg.firstPerson || hand != Hand.MAIN_HAND) return;
        fpFrames++;
        float age = player.age + tickDelta;

        if (player.isSprinting()) {
            float s = MathHelper.sin(age * 0.85f);
            float c = MathHelper.cos(age * 0.85f);
            matrices.translate(0.024f * s, -0.055f + 0.014f * c, 0.035f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-5.0f * s));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(3.4f * c));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(2.5f * c));
            maxSprintOffset = Math.max(maxSprintOffset, Math.abs(0.055f - 0.014f * c));
        }
        if (landingImpulse > 0.004f) {
            matrices.translate(0.0f, -0.17f * landingImpulse, 0.025f * landingImpulse);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(8.0f * landingImpulse));
            maxLandingOffset = Math.max(maxLandingOffset, Math.abs(0.17f * landingImpulse));
        }
        if (swingProgress > 0.001f) {
            float s = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
            matrices.translate(-0.06f * s, 0.035f * s, -0.035f * s);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(10.0f * s));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-7.0f * s));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(6.0f * s));
            maxSwingOffset = Math.max(maxSwingOffset, Math.abs(0.06f * s) + Math.abs(0.035f * s));
        }
        if (equipProgress > 0.01f) {
            matrices.translate(0.0f, -0.11f * equipProgress, 0.02f * equipProgress);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(7.0f * equipProgress));
            maxEquipOffset = Math.max(maxEquipOffset, Math.abs(0.11f * equipProgress));
        } else if (swingProgress <= 0.001f && landingImpulse <= 0.004f && !player.isSprinting()) {
            float a = MathHelper.sin(age * 0.12f);
            float b = MathHelper.sin(age * 0.17f + 1.0f);
            matrices.translate(0.004f * a, 0.006f * b, 0.0f);
            maxIdleOffset = Math.max(maxIdleOffset, Math.abs(0.004f * a) + Math.abs(0.006f * b));
        }
    }
}
