package dev.actionopt.anim;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Captures the parameters of every vanilla ModelPart.Cuboid at construction time and can rebuild
 * exact-UV sliced / transformed copies of it. All geometry math mirrors ModelPart.Cuboid.
 */
public final class ActionOptCuboidCapture {
    private static final Map<ModelPart.Cuboid, Box> BOXES = Collections.synchronizedMap(new IdentityHashMap<>());

    private ActionOptCuboidCapture() {
    }

    public static void capture(ModelPart.Cuboid cuboid, int u, int v, float x, float y, float z,
                               float sx, float sy, float sz, float ex, float ey, float ez,
                               boolean mirror, float texW, float texH, Set<Direction> dirs) {
        BOXES.put(cuboid, new Box(u, v, x, y, z, sx, sy, sz, ex, ey, ez, mirror, texW, texH, Set.copyOf(dirs)));
    }

    public static Box boxOf(ModelPart.Cuboid cuboid) {
        return BOXES.get(cuboid);
    }

    // ------------------------------------------------------------------ geometry records

    public record Box(int u, int v, float x, float y, float z, float sx, float sy, float sz,
                      float ex, float ey, float ez, boolean mirror, float texW, float texH,
                      Set<Direction> dirs) {
        public float minX() { return x - ex; }
        public float maxX() { return x + sx + ex; }
        public float minY() { return y - ey; }
        public float maxY() { return y + sy + ey; }
        public float minZ() { return z - ez; }
        public float maxZ() { return z + sz + ez; }
    }

    public static final class V {
        public final float x, y, z, u, v;

        public V(float x, float y, float z, float u, float v) {
            this.x = x; this.y = y; this.z = z; this.u = u; this.v = v;
        }

        public V remap(float nu, float nv) { return new V(x, y, z, nu, nv); }
    }

    public static final class Q {
        public final V[] vs;
        public final float nx, ny, nz;

        public Q(V[] vs, float nx, float ny, float nz) {
            this.vs = vs; this.nx = nx; this.ny = ny; this.nz = nz;
        }
    }

    // ------------------------------------------------------------------ vanilla box UV layout

    public static List<Q> buildQuads(Box b) {
        List<Q> out = new ArrayList<>(6);
        float x = b.x, y = b.y, z = b.z;
        float sx = b.sx, sy = b.sy, sz = b.sz;
        float f = x + sx, g = y + sy, h = z + sz;
        x -= b.ex; y -= b.ey; z -= b.ez;
        f += b.ex; g += b.ey; h += b.ez;
        if (b.mirror) { float t = f; f = x; x = t; }
        V v0 = new V(x, y, z, 0, 0);
        V v2 = new V(f, y, z, 0, 8);
        V v3 = new V(f, g, z, 8, 8);
        V v4 = new V(x, g, z, 8, 0);
        V v5 = new V(x, y, h, 0, 0);
        V v6 = new V(f, y, h, 0, 8);
        V v7 = new V(f, g, h, 8, 8);
        V v8 = new V(x, g, h, 8, 0);
        float j = b.u;
        float k = b.u + sz;
        float l = b.u + sz + sx;
        float m = b.u + sz + sx + sx;
        float n = b.u + sz + sx + sz;
        float o = b.u + sz + sx + sz + sx;
        float p = b.v;
        float q = b.v + sz;
        float r = b.v + sz + sy;
        float tw = b.texW, th = b.texH;
        if (b.dirs.contains(Direction.DOWN)) out.add(quad(new V[]{v6, v5, v0, v2}, k, p, l, q, tw, th, b.mirror, 0, -1, 0));
        if (b.dirs.contains(Direction.UP)) out.add(quad(new V[]{v3, v4, v8, v7}, l, q, m, p, tw, th, b.mirror, 0, 1, 0));
        if (b.dirs.contains(Direction.WEST)) out.add(quad(new V[]{v0, v5, v8, v4}, j, q, k, r, tw, th, b.mirror, -1, 0, 0));
        if (b.dirs.contains(Direction.NORTH)) out.add(quad(new V[]{v2, v0, v4, v3}, k, q, l, r, tw, th, b.mirror, 0, 0, -1));
        if (b.dirs.contains(Direction.EAST)) out.add(quad(new V[]{v6, v2, v3, v7}, l, q, n, r, tw, th, b.mirror, 1, 0, 0));
        if (b.dirs.contains(Direction.SOUTH)) out.add(quad(new V[]{v5, v6, v7, v8}, n, q, o, r, tw, th, b.mirror, 0, 0, 1));
        return out;
    }

    private static Q quad(V[] arr, float u1, float v1, float u2, float v2, float tw, float th,
                          boolean flip, float nx, float ny, float nz) {
        V[] v = new V[]{
                arr[0].remap(u2 / tw, v1 / th),
                arr[1].remap(u1 / tw, v1 / th),
                arr[2].remap(u1 / tw, v2 / th),
                arr[3].remap(u2 / tw, v2 / th)
        };
        if (flip) {
            V[] rev = new V[]{v[3], v[2], v[1], v[0]};
            return new Q(rev, -nx, ny, nz);
        }
        return new Q(v, nx, ny, nz);
    }

    // ------------------------------------------------------------------ quad operations

    /** dir = +1 keeps y &lt;= plane (upper piece), -1 keeps y &gt;= plane (lower piece). */
    public static List<Q> clipY(List<Q> quads, float planeY, int dir) {
        List<Q> out = new ArrayList<>();
        for (Q q : quads) {
            List<V> poly = new ArrayList<>(6);
            int n = q.vs.length;
            for (int i = 0; i < n; i++) {
                V a = q.vs[i];
                V b = q.vs[(i + 1) % n];
                float fa = (a.y - planeY) * dir; // inside <= 0
                float fb = (b.y - planeY) * dir;
                boolean inA = fa <= 1.0E-5f;
                boolean inB = fb <= 1.0E-5f;
                if (inA) poly.add(a);
                if (inA != inB) {
                    float t = fa / (fa - fb);
                    poly.add(new V(
                            a.x + (b.x - a.x) * t,
                            a.y + (b.y - a.y) * t,
                            a.z + (b.z - a.z) * t,
                            a.u + (b.u - a.u) * t,
                            a.v + (b.v - a.v) * t));
                }
            }
            if (poly.size() == 4) {
                out.add(new Q(new V[]{poly.get(0), poly.get(1), poly.get(2), poly.get(3)}, q.nx, q.ny, q.nz));
            } else if (poly.size() == 3) {
                // Turn the triangle into a degenerate quad to keep the 4-vertex contract.
                out.add(new Q(new V[]{poly.get(0), poly.get(1), poly.get(2), poly.get(2)}, q.nx, q.ny, q.nz));
            } else if (poly.size() > 4) {
                V first = poly.get(0);
                for (int i = 1; i + 2 < poly.size(); i++) {
                    out.add(new Q(new V[]{first, poly.get(i), poly.get(i + 1), poly.get(i + 1)}, q.nx, q.ny, q.nz));
                }
            }
        }
        return out;
    }

    public static List<Q> offsetY(List<Q> quads, float dy) {
        List<Q> out = new ArrayList<>(quads.size());
        for (Q q : quads) {
            V[] nv = new V[4];
            for (int i = 0; i < 4; i++) {
                V v = q.vs[i];
                nv[i] = new V(v.x, v.y + dy, v.z, v.u, v.v);
            }
            out.add(new Q(nv, q.nx, q.ny, q.nz));
        }
        return out;
    }

    public static float[] sideUv(List<Q> quads) {
        for (Q q : quads) {
            if (Math.abs(q.ny) < 0.5f) {
                float u = 0, v = 0;
                for (V p : q.vs) { u += p.u; v += p.v; }
                return new float[]{u / 4.0f, v / 4.0f};
            }
        }
        return new float[]{0.0f, 0.0f};
    }

    public static Q capQuad(float x0, float x1, float z0, float z1, float y, boolean faceDown,
                            float sampleU, float sampleV) {
        V[] vs = faceDown
                ? new V[]{
                new V(x1, y, z1, sampleU, sampleV), new V(x0, y, z1, sampleU, sampleV),
                new V(x0, y, z0, sampleU, sampleV), new V(x1, y, z0, sampleU, sampleV)}
                : new V[]{
                new V(x1, y, z0, sampleU, sampleV), new V(x0, y, z0, sampleU, sampleV),
                new V(x0, y, z1, sampleU, sampleV), new V(x1, y, z1, sampleU, sampleV)};
        return new Q(vs, 0, faceDown ? -1 : 1, 0);
    }

    public static List<Q> transform(List<Q> quads, Function<float[], float[]> fn) {
        List<Q> out = new ArrayList<>(quads.size());
        for (Q q : quads) {
            V[] nv = new V[4];
            for (int i = 0; i < 4; i++) {
                V v = q.vs[i];
                float[] r = fn.apply(new float[]{v.x, v.y, v.z});
                nv[i] = new V(r[0], r[1], r[2], v.u, v.v);
            }
            out.add(new Q(nv, q.nx, q.ny, q.nz));
        }
        return out;
    }

    /** ModelPart.Cuboid backed by precomputed quads; renders with vanilla vertex layout. */
    public static final class QuadCuboid extends ModelPart.Cuboid {
        private final List<Q> quads;

        public QuadCuboid(List<Q> quads) {
            super(0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, false, 64, 64, Set.of(Direction.UP));
            this.quads = quads;
        }

        @Override
        public void renderCuboid(MatrixStack.Entry entry, VertexConsumer vc, int light, int overlay, int color) {
            org.joml.Matrix4f mat = entry.getPositionMatrix();
            Vector3f tmp = new Vector3f();
            for (Q q : quads) {
                entry.transformNormal(new Vector3f(q.nx, q.ny, q.nz), tmp);
                float nx = tmp.x(), ny = tmp.y(), nz = tmp.z();
                for (V v : q.vs) {
                    Vector3f p = mat.transformPosition(v.x / 16.0f, v.y / 16.0f, v.z / 16.0f, new Vector3f());
                    vc.vertex(p.x(), p.y(), p.z(), color, v.u, v.v, overlay, light, nx, ny, nz);
                }
            }
        }
    }

    public static ModelPart partOf(List<Q> quads) {
        ModelPart p = new ModelPart(List.of(new QuadCuboid(quads)), Map.of());
        p.setOrigin(0, 0, 0);
        return p;
    }
}
