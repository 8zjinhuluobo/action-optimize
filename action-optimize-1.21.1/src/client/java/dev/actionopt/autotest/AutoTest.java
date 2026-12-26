package dev.actionopt.autotest;

import dev.actionopt.anim.FirstPersonFx;
import dev.actionopt.anim.LimbBender;
import dev.actionopt.anim.Telemetry;
import dev.actionopt.config.ActionConfig;
import dev.actionopt.gui.ActionConfigScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.tutorial.TutorialStep;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/** Deterministic in-game acceptance run (-Dactionopt.autotest=true). */
public final class AutoTest {
    private static final String[] SHOTS = {
            "ao1211_01_fp_idle.png", "ao1211_02a_fp_swing.png", "ao1211_02b_fp_swing.png", "ao1211_02c_fp_swing.png",
            "ao1211_03_fp_sprint.png", "ao1211_04_fp_landing.png", "ao1211_05_fp_bow_use.png", "ao1211_06_fp_equip.png",
            "ao1211_07_tp_idle_back.png", "ao1211_08_tp_sprint_back.png", "ao1211_08b_tp_sprint_front.png",
            "ao1211_10a_tp_swing_front.png", "ao1211_10b_tp_swing_front.png", "ao1211_11_tp_strafe_front.png",
            "ao1211_12_tp_air_front.png", "ao1211_13_ui_overview.png", "ao1211_14_ui_particles.png",
            "ao1211_15_ui_firstperson.png", "ao1211_16_ui_thirdperson.png", "ao1211_17_particles_preview.png"
    };

    private static int phase = 0;
    private static int pt = 0;
    private static int totalTicks = 0;
    private static boolean finished = false;
    private static final List<String> logs = new ArrayList<>();

    // captured metrics
    private static float fpIdleOffset, fpSprintOffset, fpSwingOffset, fpEquipOffset, fpLandingOffset;
    private static float tpIdleBody, sprintBodyPitch, sprintArmPitch, sprintLegPitch, sprintElbow, sprintKnee;
    private static float swingYaw, strafeRoll, airArm, airBody, bodyPivot;
    private static int landingDust, landingEvents, tpFrames, fpFrames, pelvisFrames;
    private static float pelvisMinY, pelvisMaxY;
    private static boolean airShot, landShot, previewShot;
    private static int landDetectTick = -1, previewDetectTick = -1, waitTicks;
    private static boolean bowUsing;
    private static boolean connectAttempted;

    private AutoTest() {
    }

    private static void log(String s) {
        logs.add(s);
        try {
            Files.writeString(Path.of("actionopt-autotest.log"), s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) {
        }
    }

    private static void shot(MinecraftClient client, String name) {
        ScreenshotRecorder.saveScreenshot(new File("."), name, client.getFramebuffer(), msg -> { });
    }

    private static void press(MinecraftClient c, boolean fwd, boolean sprint, boolean left, boolean jump) {
        c.options.forwardKey.setPressed(fwd);
        c.options.sprintKey.setPressed(sprint);
        c.options.leftKey.setPressed(left);
        c.options.jumpKey.setPressed(jump);
    }

    private static void releaseAll(MinecraftClient c) {
        c.options.forwardKey.setPressed(false);
        c.options.sprintKey.setPressed(false);
        c.options.leftKey.setPressed(false);
        c.options.jumpKey.setPressed(false);
        c.options.rightKey.setPressed(false);
        c.options.backKey.setPressed(false);
        c.options.useKey.setPressed(false);
    }

    private static void resetTpMetrics() {
        Telemetry.maxBodyPitch = 0;
        Telemetry.maxArmPitch = 0;
        Telemetry.maxLegPitch = 0;
        Telemetry.maxElbow = 0;
        Telemetry.maxKnee = 0;
        Telemetry.maxSwingYaw = 0;
        Telemetry.maxStrafeRoll = 0;
        Telemetry.maxAirArmPitch = 0;
        Telemetry.maxAirBodyPitch = 0;
        Telemetry.pelvisVisibleFrames = 0;
    }

    private static void look(MinecraftClient c, float yaw, float pitch) {
        if (c.player == null) return;
        c.player.setYaw(yaw);
        c.player.setPitch(pitch);
        c.player.setHeadYaw(yaw);
    }

    public static void tick(MinecraftClient c) {
        if (finished) return;
        totalTicks++;
        if (totalTicks > 2600) {
            log("TIMEOUT at phase=" + phase + " pt=" + pt);
            finish(c, true);
            return;
        }
        if (phase == 0) {
            if (!connectAttempted && c.player == null && c.currentScreen != null
                    && !(c.currentScreen instanceof TitleScreen) && !(c.currentScreen instanceof ConnectScreen)) {
                log("SKIP STARTUP SCREEN " + c.currentScreen.getClass().getName());
                c.options.onboardAccessibility = false;
                c.setScreen(new TitleScreen());
                return;
            }
            if (connectAttempted && !(c.currentScreen instanceof TitleScreen) && !(c.currentScreen instanceof ConnectScreen)
                    && c.currentScreen != null && c.player == null) {
                log("CONNECT SCREEN " + c.currentScreen.getClass().getName());
            }
            if (c.player != null && c.world != null) {
                waitTicks++;
                if (waitTicks % 50 == 0) {
                    log("WAIT screen=" + (c.currentScreen == null ? "null" : c.currentScreen.getClass().getSimpleName())
                            + " overlay=" + c.getOverlay() + " pos=" + c.player.getX() + "," + c.player.getY() + "," + c.player.getZ()
                            + " onGround=" + c.player.isOnGround() + " chunks=" + c.world.getChunkManager().getLoadedChunkCount());
                }
                if ((c.currentScreen == null && c.getOverlay() == null) || waitTicks > 240) {
                    if (c.currentScreen != null) {
                        log("FORCE close screen " + c.currentScreen.getClass().getSimpleName());
                        c.setScreen(null);
                    }
                    log("JOINED world=" + c.world.getRegistryKey().getValue() + " pos=" + c.player.getX() + "," + c.player.getY() + "," + c.player.getZ());
                    enter(1);
                }
            } else if (!connectAttempted && c.currentScreen instanceof TitleScreen) {
                connectAttempted = true;
                String addr = System.getProperty("actionopt.server", "127.0.0.1:25565");
                log("CONNECTING to " + addr);
                ServerInfo info = new ServerInfo("ActionOpt Test", addr, ServerInfo.ServerType.OTHER);
                ConnectScreen.connect(c.currentScreen, c, ServerAddress.parse(addr), info, true, null);
            }
            return;
        }
        pt++;
        if (c.world != null && c.player != null) {
            c.world.setTimeOfDay(6000L);
            c.world.setTime(6000L);
        }
        if (c.getToastManager() != null) c.getToastManager().clear();
        switch (phase) {
            case 1 -> setup(c);
            case 2 -> idleFp(c);
            case 3 -> sprintFp(c);
            case 4 -> landFp(c);
            case 5 -> bowFp(c);
            case 6 -> equipFp(c);
            case 7 -> idleTp(c);
            case 8 -> sprintTp(c);
            case 9 -> swingTp(c);
            case 10 -> strafeTp(c);
            case 11 -> airTp(c);
            case 12 -> uiShots(c);
            case 13 -> preview(c);
            case 14 -> finish(c, false);
            default -> {
            }
        }
    }

    private static void enter(int next) {
        phase = next;
        pt = 0;
    }

    private static void setup(MinecraftClient c) {
        if (pt == 1) {
            ActionConfig cfg = ActionConfig.get();
            cfg.enabled = true;
            cfg.firstPerson = true;
            cfg.thirdPerson = true;
            cfg.tpLimbBend = true;
            cfg.particles = true;
            Telemetry.reset();
            FirstPersonFx.reset();
            c.options.setPerspective(Perspective.FIRST_PERSON);
            c.options.hudHidden = false;
            c.options.getFov().setValue(70);
            c.options.getGamma().setValue(1.0);
            c.options.tutorialStep = TutorialStep.NONE;
            c.options.skipMultiplayerWarning = true;
            c.options.hudHidden = false;
            c.getToastManager().clear();
            c.player.getInventory().setStack(0, new ItemStack(Items.IRON_SWORD));
            c.player.getInventory().setStack(1, new ItemStack(Items.BOW));
            c.player.getInventory().setStack(2, new ItemStack(Items.IRON_PICKAXE));
            c.player.getInventory().selectedSlot = 0;
            look(c, 25.0f, 0.0f);
            releaseAll(c);
            log("SETUP done");
        }
        if (pt >= 12) enter(2);
    }

    private static void idleFp(MinecraftClient c) {
        if (pt == 20) {
            tpIdleBody = Telemetry.idleBodyPitch;
            fpIdleOffset = FirstPersonFx.maxIdleOffset;
            shot(c, SHOTS[0]);
        }
        if (pt == 26) c.player.swingHand(Hand.MAIN_HAND);
        if (pt == 28) shot(c, SHOTS[1]);
        if (pt == 31) shot(c, SHOTS[2]);
        if (pt == 34) shot(c, SHOTS[3]);
        if (pt == 44) {
            fpSwingOffset = FirstPersonFx.maxSwingOffset;
            enter(3);
        }
    }

    private static void sprintFp(MinecraftClient c) {
        if (pt == 1) {
            FirstPersonFx.maxSprintOffset = 0;
            press(c, true, true, false, false);
        }
        if (pt == 19) {
            shot(c, SHOTS[4]);
            fpSprintOffset = FirstPersonFx.maxSprintOffset;
        }
        if (pt == 23) releaseAll(c);
        if (pt == 32) enter(4);
    }

    private static void landFp(MinecraftClient c) {
        if (pt == 10) press(c, false, false, false, true);
        if (pt == 12) releaseAll(c);
        if (pt > 12 && landDetectTick < 0 && FirstPersonFx.landingImpulse > 0.20f) {
            landDetectTick = pt;
        }
        if (landDetectTick > 0 && !landShot && pt >= landDetectTick + 1) {
            shot(c, SHOTS[5]);
            landShot = true;
            fpLandingOffset = FirstPersonFx.maxLandingOffset;
            landingDust = FirstPersonFx.landingDust;
            landingEvents = FirstPersonFx.landingEvents;
            log("LAND fp dust=" + landingDust + " events=" + landingEvents + " maxOffset=" + fpLandingOffset);
        }
        if (landShot && pt >= landDetectTick + 14) enter(5);
    }

    private static int shotTick;

    private static void setShotTick() {
        shotTick = pt;
    }

    private static int lastShotPt() {
        // landFp only: entry tick + 10 jump + up to ~25 ticks airborne
        return 38;
    }

    private static void bowFp(MinecraftClient c) {
        if (pt == 1) {
            c.player.getInventory().selectedSlot = 1;
            c.options.useKey.setPressed(true);
        }
        if (pt == 16) {
            bowUsing = c.player.isUsingItem();
            shot(c, SHOTS[6]);
            log("BOW using=" + bowUsing + " useTime=" + c.player.getItemUseTime());
        }
        if (pt == 20) {
            c.options.useKey.setPressed(false);
            c.player.stopUsingItem();
            c.player.getInventory().selectedSlot = 0;
        }
        if (pt == 30) enter(6);
    }

    private static void equipFp(MinecraftClient c) {
        if (pt == 1) {
            FirstPersonFx.maxEquipOffset = 0;
            c.player.getInventory().selectedSlot = 2;
        }
        if (pt == 4) shot(c, SHOTS[7]);
        if (pt == 14) {
            fpEquipOffset = FirstPersonFx.maxEquipOffset;
            log("EQUIP max=" + fpEquipOffset);
            enter(7);
        }
    }

    private static void idleTp(MinecraftClient c) {
        if (pt == 1) {
            releaseAll(c);
            c.player.getInventory().selectedSlot = 0;
            c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            c.options.hudHidden = true;
            c.options.getFov().setValue(50);
            look(c, 25.0f, 6.0f);
        }
        if (pt == 25) {
            tpIdleBody = Telemetry.idleBodyPitch;
            shot(c, SHOTS[8]);
            log(String.format("TP IDLE body=%.4f pelvisFrames=%d pivot=%.1f minY=%.2f maxY=%.2f",
                    Telemetry.idleBodyPitch, Telemetry.pelvisVisibleFrames, Telemetry.lastBodyPivotY,
                    Telemetry.lastPelvisMinY, Telemetry.lastPelvisMaxY));
        }
        if (pt == 34) enter(8);
    }

    private static void sprintTp(MinecraftClient c) {
        if (pt == 1) {
            resetTpMetrics();
            press(c, true, true, false, false);
        }
        if (pt == 24) shot(c, SHOTS[9]);
        if (pt == 28) c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        if (pt == 34) shot(c, SHOTS[10]);
        if (pt == 36) {
            sprintBodyPitch = Telemetry.maxBodyPitch;
            sprintArmPitch = Telemetry.maxArmPitch;
            sprintLegPitch = Telemetry.maxLegPitch;
            sprintElbow = Telemetry.maxElbow;
            sprintKnee = Telemetry.maxKnee;
            pelvisFrames = Telemetry.pelvisVisibleFrames;
            pelvisMinY = Telemetry.lastPelvisMinY;
            pelvisMaxY = Telemetry.lastPelvisMaxY;
            bodyPivot = Telemetry.lastBodyPivotY;
            log(String.format("TP SPRINT body=%.4f arm=%.4f leg=%.4f elbow=%.4f knee=%.4f pelvisFrames=%d pivot=%.1f pelvisY=[%.2f,%.2f]",
                    sprintBodyPitch, sprintArmPitch, sprintLegPitch, sprintElbow, sprintKnee, pelvisFrames, bodyPivot, pelvisMinY, pelvisMaxY));
            releaseAll(c);
            enter(9);
        }
    }

    private static void swingTp(MinecraftClient c) {
        if (pt == 1) {
            resetTpMetrics();
            look(c, 25.0f, 6.0f);
        }
        if (pt == 6) c.player.swingHand(Hand.MAIN_HAND);
        if (pt == 8) shot(c, SHOTS[11]);
        if (pt == 11) shot(c, SHOTS[12]);
        if (pt == 16) {
            swingYaw = Telemetry.maxSwingYaw;
            log(String.format("TP SWING yaw=%.4f", swingYaw));
        }
        if (pt == 24) enter(10);
    }

    private static void strafeTp(MinecraftClient c) {
        if (pt == 1) {
            resetTpMetrics();
            c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
            look(c, 25.0f, 6.0f);
            press(c, true, false, true, false);
        }
        if (pt == 18) {
            shot(c, SHOTS[13]);
            strafeRoll = Telemetry.maxStrafeRoll;
            log(String.format("TP STRAFE roll=%.4f", strafeRoll));
            releaseAll(c);
        }
        if (pt == 30) enter(11);
    }

    private static void airTp(MinecraftClient c) {
        if (pt == 1) {
            resetTpMetrics();
            c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
            look(c, 25.0f, 6.0f);
        }
        if (pt == 6) press(c, false, false, false, true);
        if (pt == 8) releaseAll(c);
        if (!airShot && pt > 9 && !c.player.isOnGround() && c.player.getVelocity().y < 0.14) {
            shot(c, SHOTS[14]);
            airShot = true;
            airArm = Telemetry.maxAirArmPitch;
            airBody = Telemetry.maxAirBodyPitch;
            log(String.format("TP AIR arm=%.4f body=%.4f", airArm, airBody));
        }
        if (airShot && pt > 40 && c.player.isOnGround()) enter(12);
    }

    private static void uiShots(MinecraftClient c) {
        if (pt == 1) {
            releaseAll(c);
            c.options.setPerspective(Perspective.FIRST_PERSON);
            c.options.hudHidden = false;
            c.options.getFov().setValue(70);
            look(c, 25.0f, 0.0f);
            c.setScreen(new ActionConfigScreen());
        }
        if (pt == 6) shot(c, SHOTS[15]);
        if (pt == 9) shot(c, SHOTS[16]);
        if (pt == 12) shot(c, SHOTS[17]);
        if (pt == 15) shot(c, SHOTS[18]);
        if (pt == 18) {
            c.setScreen(null);
            c.options.hudHidden = true;
        }
        if (pt == 26) enter(13);
    }

    private static void preview(MinecraftClient c) {
        if (pt == 1) {
            c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            c.options.getFov().setValue(50);
            look(c, 25.0f, 6.0f);
        }
        if (pt == 6) press(c, false, false, false, true);
        if (pt == 8) releaseAll(c);
        if (!previewShot && previewDetectTick < 0 && pt > 12 && FirstPersonFx.landingImpulse > 0.2f) {
            previewDetectTick = pt;
        }
        if (previewDetectTick > 0 && !previewShot && pt >= previewDetectTick + 1) {
            shot(c, SHOTS[19]);
            previewShot = true;
        }
        if (previewShot && pt >= previewDetectTick + 16) enter(14);
    }

    private static void finish(MinecraftClient c, boolean timeout) {
        releaseAll(c);
        List<String> checks = new ArrayList<>();
        Path shotsDir = Path.of("screenshots");
        for (int i = 0; i < SHOTS.length; i++) {
            Path f = shotsDir.resolve(SHOTS[i]);
            boolean ok = false;
            try {
                ok = Files.exists(f) && Files.size(f) > 4000;
            } catch (Exception ignored) {
            }
            checks.add((ok ? "PASS " : "FAIL ") + String.format("screenshot[%02d] %s", i + 1, SHOTS[i]));
        }
        addCheck(checks, FirstPersonFx.fpFrames > 20, "fpFrames=" + FirstPersonFx.fpFrames);
        addCheck(checks, fpIdleOffset > 0.0015f, "fpIdleOffset=" + fpIdleOffset);
        addCheck(checks, fpSprintOffset > 0.025f, "fpSprintOffset=" + fpSprintOffset);
        addCheck(checks, fpLandingOffset > 0.04f, "fpLandingOffset=" + fpLandingOffset);
        addCheck(checks, landingDust >= 10, "landingDust=" + landingDust);
        addCheck(checks, landingEvents >= 1, "landingEvents=" + landingEvents);
        addCheck(checks, fpSwingOffset > 0.03f, "fpSwingOffset=" + fpSwingOffset);
        addCheck(checks, fpEquipOffset > 0.03f, "fpEquipOffset=" + fpEquipOffset);
        addCheck(checks, Telemetry.tpFrames > 40, "tpFrames=" + Telemetry.tpFrames);
        addCheck(checks, Math.abs(tpIdleBody) > 0.003f, "tpIdleBody=" + tpIdleBody);
        addCheck(checks, sprintBodyPitch > 0.12f, "sprintBodyPitch=" + sprintBodyPitch);
        addCheck(checks, sprintArmPitch > 0.15f, "sprintArmPitch=" + sprintArmPitch);
        addCheck(checks, sprintLegPitch > 0.08f, "sprintLegPitch=" + sprintLegPitch);
        addCheck(checks, sprintElbow > 0.6f, "sprintElbow=" + sprintElbow);
        addCheck(checks, sprintKnee > 0.5f, "sprintKnee=" + sprintKnee);
        addCheck(checks, swingYaw > 0.04f, "swingYaw=" + swingYaw);
        addCheck(checks, strafeRoll > 0.02f, "strafeRoll=" + strafeRoll);
        addCheck(checks, airArm > 0.08f, "airArm=" + airArm);
        addCheck(checks, airBody > 0.03f, "airBody=" + airBody);
        addCheck(checks, pelvisFrames > 20, "pelvisFrames=" + pelvisFrames);
        addCheck(checks, pelvisMinY <= 11.5f && pelvisMaxY >= 14.5f, "pelvisY=[" + pelvisMinY + "," + pelvisMaxY + "]");
        addCheck(checks, Math.abs(bodyPivot - 12.0f) < 0.01f, "bodyPivot=" + bodyPivot);

        int failed = 0;
        for (String s : checks) if (s.startsWith("FAIL")) failed++;
        log("==== METRICS ====");
        log(String.format("fp frames=%d idle=%.4f sprint=%.4f landing=%.4f swing=%.4f equip=%.4f",
                FirstPersonFx.fpFrames, fpIdleOffset, fpSprintOffset, fpLandingOffset, fpSwingOffset, fpEquipOffset));
        log(String.format("landing events=%d dust=%d", landingEvents, landingDust));
        log(String.format("tp frames=%d idleBody=%.4f sprintBody=%.4f arm=%.4f leg=%.4f elbow=%.4f knee=%.4f",
                Telemetry.tpFrames, tpIdleBody, sprintBodyPitch, sprintArmPitch, sprintLegPitch, sprintElbow, sprintKnee));
        log(String.format("swingYaw=%.4f strafeRoll=%.4f airArm=%.4f airBody=%.4f pelvisFrames=%d pelvisY=[%.2f,%.2f] pivot=%.1f",
                swingYaw, strafeRoll, airArm, airBody, pelvisFrames, pelvisMinY, pelvisMaxY, bodyPivot));
        for (String s : checks) log(s);
        log("SUMMARY: " + checks.size() + " checks, " + failed + " failed" + (timeout ? " (TIMEOUT)" : ""));
        try {
            Files.writeString(Path.of("autotest-result.txt"), String.join("\n", logs) + "\n");
        } catch (Exception e) {
            e.printStackTrace();
        }
        finished = true;
        c.stop();
    }

    private static void addCheck(List<String> checks, boolean ok, String detail) {
        checks.add((ok ? "PASS " : "FAIL ") + detail);
    }
}
