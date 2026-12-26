package dev.actionopt.anim;

import dev.actionopt.anim.ActionOptCuboidCapture.Box;
import dev.actionopt.anim.ActionOptCuboidCapture.Q;
import dev.actionopt.anim.ActionOptCuboidCapture.QuadCuboid;
import dev.actionopt.anim.ActionOptCuboidCapture.V;
import dev.actionopt.mixin.ModelPartAccessor;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Epic-Fight-style lower body articulation for the vanilla player skin model:
 * a fixed pelvis attached to the model root, a hip-pivoted torso, arms that follow the torso,
 * and two-segment limbs split at elbow / knee with sampled cut caps.
 */
public final class LimbBender {
    public static final String LOWER_CHILD = "actionopt_lower";
    public static final String PELVIS_CHILD = "actionopt_pelvis";
    private static final float ARM_SPLIT_Y = 3.64f;   // arm cuboid y=-2..10
    private static final float LEG_SPLIT_Y = 6.0f;    // leg cuboid y=0..12
    private static final float HIP_Y = 12.0f;
    private static final float PELVIS_HALF_WIDTH = 4.25f;
    private static final float PELVIS_HALF_DEPTH = 2.45f;
    private static final float PELVIS_TOP = 10.6f;
    private static final float PELVIS_BOTTOM = 15.05f;
    public static float lastPelvisMinY = PELVIS_TOP;
    public static float lastPelvisMaxY = PELVIS_BOTTOM;

    private static final Map<ModelPart, List<ModelPart.Cuboid>> ORIGINALS = new IdentityHashMap<>();
    private static final Map<ModelPart, Boolean> RELOCATED = new IdentityHashMap<>();

    private LimbBender() {
    }

    private static ModelPartAccessor acc(ModelPart part) {
        return (ModelPartAccessor) (Object) part;
    }

    private static void save(ModelPart part) {
        if (!ORIGINALS.containsKey(part)) {
            ORIGINALS.put(part, new ArrayList<>(acc(part).actionopt$getCuboids()));
        }
    }

    private static List<ModelPart.Cuboid> originals(ModelPart part) {
        save(part);
        return ORIGINALS.get(part);
    }

    private static void addChild(ModelPart parent, String name, ModelPart child) {
        Map<String, ModelPart> map = new HashMap<>(acc(parent).actionopt$getChildren());
        map.put(name, child);
        acc(parent).actionopt$setChildren(map);
    }

    private static void removeChild(ModelPart parent, String name) {
        Map<String, ModelPart> map = acc(parent).actionopt$getChildren();
        if (map.containsKey(name)) {
            Map<String, ModelPart> copy = new HashMap<>(map);
            copy.remove(name);
            acc(parent).actionopt$setChildren(copy);
        }
    }

    // ------------------------------------------------------------------ public entry

    public static void apply(PlayerEntityModel<?> model, ThirdPersonPose pose, ModelPart root) {
        if (!pose.limbArticulation || root == null) {
            clear(model);
            return;
        }
        relocateBody(model, true);

        // Arms inherit the torso lean so the shoulder stays connected to the leaning chest.
        followTorso(model.rightArm, -5.0f, model.body);
        followTorso(model.leftArm, 5.0f, model.body);
        model.rightSleeve.copyTransform(model.rightArm);
        model.leftSleeve.copyTransform(model.leftArm);
        // The neck rides on the torso top (hip-pivoted lean moves the shoulders), head stays level.
        followTorsoPivot(model.head, 0.0f, -12.0f, model.body);
        model.hat.pivotX = model.head.pivotX;
        model.hat.pivotY = model.head.pivotY;
        model.hat.pivotZ = model.head.pivotZ;
        if (!hasBoxes(model.rightArm) || !hasBoxes(model.leftArm)) {
            clear(model);
            return;
        }

        splitPart(model.rightArm, ARM_SPLIT_Y, -pose.rArmBend, model.rightArm);
        splitPart(model.leftArm, ARM_SPLIT_Y, -pose.lArmBend, model.leftArm);
        splitPart(model.rightSleeve, ARM_SPLIT_Y, -pose.rArmBend, model.rightArm);
        splitPart(model.leftSleeve, ARM_SPLIT_Y, -pose.lArmBend, model.leftArm);
        splitPart(model.rightLeg, LEG_SPLIT_Y, pose.rLegBend, model.rightLeg);
        splitPart(model.leftLeg, LEG_SPLIT_Y, pose.lLegBend, model.leftLeg);
        splitPart(model.rightPants, LEG_SPLIT_Y, pose.rLegBend, model.rightLeg);
        splitPart(model.leftPants, LEG_SPLIT_Y, pose.lLegBend, model.leftLeg);

        ModelPart pelvis = ensurePelvis(model.body, model.rightLeg, model.leftLeg);
        if (pelvis != null) {
            pelvis.visible = true;
            pelvis.hidden = false;
            pelvis.pitch = 0.0f;
            pelvis.yaw = 0.0f;
            pelvis.roll = 0.0f;
        }
    }

    public static void clear(PlayerEntityModel<?> model) {
        relocateBody(model, false);
        restorePart(model.rightArm);
        restorePart(model.leftArm);
        restorePart(model.rightSleeve);
        restorePart(model.leftSleeve);
        restorePart(model.rightLeg);
        restorePart(model.leftLeg);
        restorePart(model.rightPants);
        restorePart(model.leftPants);
        hidePelvis(model);
    }

    private static boolean hasBoxes(ModelPart arm) {
        for (ModelPart.Cuboid c : originals(arm)) {
            if (ActionOptCuboidCapture.boxOf(c) != null) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ torso / arms

    private static void relocateBody(PlayerEntityModel<?> model, boolean relocate) {
        ModelPart body = model.body;
        ModelPart jacket = model.jacket;
        boolean isRelocated = RELOCATED.getOrDefault(body, false);
        if (relocate) {
            if (!isRelocated) {
                List<Q> bodyQuads = allQuads(originals(body));
                List<Q> jacketQuads = allQuads(originals(jacket));
                if (bodyQuads.isEmpty()) return;
                acc(body).actionopt$setCuboids(List.of(new QuadCuboid(ActionOptCuboidCapture.offsetY(bodyQuads, -HIP_Y))));
                if (!jacketQuads.isEmpty()) {
                    acc(jacket).actionopt$setCuboids(List.of(new QuadCuboid(ActionOptCuboidCapture.offsetY(jacketQuads, -HIP_Y))));
                }
                RELOCATED.put(body, true);
            }
            body.pivotY = HIP_Y;
            jacket.pivotY = 0.0f;
            jacket.pivotZ = 0.0f;
        } else if (isRelocated) {
            acc(body).actionopt$setCuboids(new ArrayList<>(originals(body)));
            acc(jacket).actionopt$setCuboids(new ArrayList<>(originals(jacket)));
            // Vanilla setAngles already ran this frame and restored the right pivot for sneak/ride/etc.
            RELOCATED.put(body, false);
        }
    }

    private static List<Q> allQuads(List<ModelPart.Cuboid> cuboids) {
        List<Q> out = new ArrayList<>();
        for (ModelPart.Cuboid c : cuboids) {
            Box b = ActionOptCuboidCapture.boxOf(c);
            if (b != null) out.addAll(ActionOptCuboidCapture.buildQuads(b));
        }
        return out;
    }

    private static void followTorso(ModelPart arm, float side, ModelPart body) {
        followTorsoPivot(arm, side, -10.0f, body); // shoulder is 10px above the hip pivot (y=2 vs y=12)
        arm.pitch += body.pitch;
        arm.roll += body.roll;
        arm.yaw += body.yaw;
    }

    private static void followTorsoPivot(ModelPart part, float side, float up, ModelPart body) {
        float p = body.pitch;
        float r = body.roll;
        float yaw = body.yaw;
        float dx = side;
        float dy = up;
        float dz = 0.0f;
        float cp = (float) Math.cos(p), sp = (float) Math.sin(p);
        float cr = (float) Math.cos(r), sr = (float) Math.sin(r);
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        // pitch around X at the hip
        float y1 = dy * cp - dz * sp;
        float z1 = dy * sp + dz * cp;
        // roll around Z
        float x2 = dx * cr - y1 * sr;
        float y2 = dx * sr + y1 * cr;
        // yaw around Y
        float x3 = x2 * cy + z1 * sy;
        float z3 = -x2 * sy + z1 * cy;
        part.pivotX = x3;
        part.pivotY = HIP_Y + y2;
        part.pivotZ = z3;
    }

    // ------------------------------------------------------------------ two-segment limbs

    private static void splitPart(ModelPart part, float splitY, float bend, ModelPart unusedParent) {
        List<ModelPart.Cuboid> orig = originals(part);
        List<Q> src = allQuads(orig);
        if (src.isEmpty()) return;

        List<Q> upper = ActionOptCuboidCapture.clipY(src, splitY, +1);
        List<Q> lower = ActionOptCuboidCapture.clipY(src, splitY, -1);

        float[] uv = ActionOptCuboidCapture.sideUv(src);
        float x0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, z0 = Float.MAX_VALUE, z1 = -Float.MAX_VALUE;
        for (Q q : src) for (V v : q.vs) {
            x0 = Math.min(x0, v.x); x1 = Math.max(x1, v.x);
            z0 = Math.min(z0, v.z); z1 = Math.max(z1, v.z);
        }
        upper.add(ActionOptCuboidCapture.capQuad(x0, x1, z0, z1, splitY, false, uv[0], uv[1]));
        lower = ActionOptCuboidCapture.offsetY(lower, -splitY);
        lower.add(ActionOptCuboidCapture.capQuad(x0, x1, z0, z1, 0.0f, true, uv[0], uv[1]));

        acc(part).actionopt$setCuboids(List.of(new QuadCuboid(upper)));
        ModelPart child = new ModelPart(List.of(new QuadCuboid(lower)), new HashMap<>());
        child.setPivot(0.0f, splitY, 0.0f);
        child.pitch = bend;
        child.visible = true;
        child.hidden = false;
        addChild(part, LOWER_CHILD, child);
    }

    private static void restorePart(ModelPart part) {
        if (!ORIGINALS.containsKey(part)) return;
        removeChild(part, LOWER_CHILD);
        acc(part).actionopt$setCuboids(new ArrayList<>(ORIGINALS.get(part)));
    }

    // ------------------------------------------------------------------ pelvis bridge

    public static ModelPart ensurePelvis(ModelPart body, ModelPart rightLeg, ModelPart leftLeg) {
        if (body.hasChild(PELVIS_CHILD)) {
            return body.getChild(PELVIS_CHILD);
        }
        List<Q> quads = new ArrayList<>();
        addPelvisHalf(quads, rightLeg, true);
        addPelvisHalf(quads, leftLeg, false);
        if (quads.isEmpty()) return null;
        ModelPart pelvis = new ModelPart(List.of(new QuadCuboid(quads)), new HashMap<>());
        lastPelvisMinY = PELVIS_TOP;
        lastPelvisMaxY = PELVIS_BOTTOM;
        pelvis.setPivot(0.0f, 0.0f, 0.0f);
        pelvis.visible = false;
        pelvis.hidden = true;
        addChild(body, PELVIS_CHILD, pelvis);
        return pelvis;
    }

    private static void addPelvisHalf(List<Q> out, ModelPart leg, boolean right) {
        float pivotX = leg.pivotX;
        for (ModelPart.Cuboid c : originals(leg)) {
            Box b = ActionOptCuboidCapture.boxOf(c);
            if (b == null) continue;
            float xMin = b.minX(), xMax = b.maxX(), zMin = b.minZ(), zMax = b.maxZ();
            List<Q> qs = ActionOptCuboidCapture.clipY(ActionOptCuboidCapture.buildQuads(b), 3.0f, +1);
            float[] uv = ActionOptCuboidCapture.sideUv(qs);
            float cx = (zMin + zMax) * 0.5f;
            float zScale = (PELVIS_HALF_DEPTH * 2.0f) / (zMax - zMin);
            float innerWx = right ? pivotX + xMax : pivotX + xMin;
            float outerWx = right ? pivotX + xMin : pivotX + xMax;
            float xScale = (PELVIS_HALF_WIDTH) / (outerWx - innerWx);
            float capX0 = Float.MAX_VALUE, capX1 = -Float.MAX_VALUE, capZ0 = Float.MAX_VALUE, capZ1 = -Float.MAX_VALUE;
            for (Q q : qs) {
                if (q.ny < -0.5f) continue; // top face of the leg (hidden inside the torso)
                if (right && q.nx > 0.5f) continue;  // inner face towards the other leg
                if (!right && q.nx < -0.5f) continue;
                V[] nv = new V[4];
                for (int i = 0; i < 4; i++) {
                    V v = q.vs[i];
                    float wx = pivotX + v.x;
                    float nx = (wx - innerWx) * xScale;
                    float nz = (v.z - cx) * zScale;
                    // Vertices are hip-local: the pelvis is a child of body, whose pivot is the hip (y=12).
                    float ny = (PELVIS_TOP - HIP_Y) + (v.y / 3.0f) * (PELVIS_BOTTOM - PELVIS_TOP);
                    nv[i] = new V(nx, ny, nz, v.u, v.v);
                    if (ny > PELVIS_BOTTOM - HIP_Y - 0.05f) {
                        capX0 = Math.min(capX0, nx); capX1 = Math.max(capX1, nx);
                        capZ0 = Math.min(capZ0, nz); capZ1 = Math.max(capZ1, nz);
                    }
                }
                out.add(new Q(nv, q.nx, q.ny, q.nz));
            }
            if (capX0 < capX1 && capZ0 < capZ1) {
                out.add(ActionOptCuboidCapture.capQuad(capX0, capX1, capZ0, capZ1, PELVIS_BOTTOM - HIP_Y, false, uv[0], uv[1]));
            }
        }
    }

    private static void hidePelvis(PlayerEntityModel<?> model) {
        if (model.body.hasChild(PELVIS_CHILD)) {
            ModelPart pelvis = model.body.getChild(PELVIS_CHILD);
            pelvis.visible = false;
            pelvis.hidden = true;
        }
    }
}
