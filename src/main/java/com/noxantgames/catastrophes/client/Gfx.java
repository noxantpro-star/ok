package com.noxantgames.catastrophes.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Mini moteur de rendu : billboards, rubans, quads au sol, mélange alpha ou additif (lumière). */
final class Gfx {
    static Matrix4f M;
    static final Matrix4f MV = new Matrix4f(), P = new Matrix4f();
    static Vec3 cam;
    static Vector3f L, U;
    static BufferBuilder bb;
    static ShaderInstance SHADER;
    /** Temps (s) de l'effet en cours de rendu : sert à animer les flipbooks. */
    static double T;

    private Gfx() {}

    static void frame(Matrix4f m, Camera c, Matrix4f proj) {
        M = m; MV.set(m); P.set(proj);
        cam = c.getPosition(); L = c.getLeftVector(); U = c.getUpVector();
    }

    /** Position écran (gui) d'un point du monde, ou null s'il est derrière la caméra. */
    static double[] project(double x, double y, double z, int w, int h) {
        Vector4f v = new Vector4f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), 1f);
        v.mul(MV);
        v.mul(P);
        if (v.w <= 0.01f) return null;
        return new double[]{(v.x / v.w * 0.5 + 0.5) * w, (1 - (v.y / v.w * 0.5 + 0.5)) * h, v.w};
    }

    /**
     * Surface du terrain côté CLIENT. La heightmap MOTION_BLOCKING_NO_LEAVES n'est pas envoyée au client
     * (elle valait -64 : les vagues étaient sous terre). MOTION_BLOCKING est synchronisée, on retire ensuite feuilles et troncs.
     */
    static int surface(Level l, int bx, int bz) {
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(bx, y - 1, bz);
        for (int i = 0; i < 24; i++) {
            BlockState s = l.getBlockState(p);
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)) p.move(0, -1, 0);
            else break;
        }
        return p.getY() + 1;
    }

    static double sm(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    static int rgb(int r, int g, int b) {
        r = Math.max(0, Math.min(255, r)); g = Math.max(0, Math.min(255, g)); b = Math.max(0, Math.min(255, b));
        return (r << 16) | (g << 8) | b;
    }

    static int mix(int c1, int c2, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return rgb(r, g, b);
    }

    static int argb(int col, double a) {
        int ai = (int) (Math.max(0, Math.min(1, a)) * 255);
        return (ai << 24) | (col & 0xFFFFFF);
    }

    static int ground(double x, double z) {
        return surface(Minecraft.getInstance().level, (int) Math.floor(x), (int) Math.floor(z));
    }

    static double groundOr(double x, double z, double fb) {
        var l = Minecraft.getInstance().level;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!l.hasChunk(bx >> 4, bz >> 4)) return fb;
        return surface(l, bx, bz);
    }

    static double groundNaN(double x, double z) {
        var l = Minecraft.getInstance().level;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!l.hasChunk(bx >> 4, bz >> 4)) return Double.NaN;
        return surface(l, bx, bz);
    }

    static void useShader() {
        java.util.function.Supplier<ShaderInstance> s = SHADER != null ? () -> SHADER : GameRenderer::getPositionTexColorShader;
        RenderSystem.setShader(s);
    }

    static void begin(ResourceLocation t, boolean additive) {
        useShader();
        RenderSystem.setShaderTexture(0, t);
        RenderSystem.enableBlend();
        if (additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void end() {
        MeshData m = bb.build();
        if (m != null) BufferUploader.drawWithShader(m);
        bb = null;
    }

    static void v(double x, double y, double z, float u, float v, int col, double a) {
        bb.addVertex(M, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z))
                .setUv(u, v)
                .setColor((col >> 16) & 255, (col >> 8) & 255, col & 255, (int) (Math.max(0, Math.min(1, a)) * 255));
    }

    /** Sprite face caméra, w x h blocs, rotation rot. */
    static void bill(double x, double y, double z, double w, double h, double rot, int col, double a) {
        if (a <= 0.003) return;
        double cr = Math.cos(rot), sr = Math.sin(rot);
        double ax = (L.x * cr + U.x * sr) * w / 2, ay = (L.y * cr + U.y * sr) * w / 2, az = (L.z * cr + U.z * sr) * w / 2;
        double bx = (-L.x * sr + U.x * cr) * h / 2, by = (-L.y * sr + U.y * cr) * h / 2, bz = (-L.z * sr + U.z * cr) * h / 2;
        v(x - ax - bx, y - ay - by, z - az - bz, 0, 1, col, a);
        v(x + ax - bx, y + ay - by, z + az - bz, 1, 1, col, a);
        v(x + ax + bx, y + ay + by, z + az + bz, 1, 0, col, a);
        v(x - ax + bx, y - ay + by, z - az + bz, 0, 0, col, a);
    }

    static void billUV(double x, double y, double z, double w, double h, double rot, int col, double a, float u0, float v0, float u1, float v1) {
        if (a <= 0.003) return;
        double cr = Math.cos(rot), sr = Math.sin(rot);
        double ax = (L.x * cr + U.x * sr) * w / 2, ay = (L.y * cr + U.y * sr) * w / 2, az = (L.z * cr + U.z * sr) * w / 2;
        double bx = (-L.x * sr + U.x * cr) * h / 2, by = (-L.y * sr + U.y * cr) * h / 2, bz = (-L.z * sr + U.z * cr) * h / 2;
        v(x - ax - bx, y - ay - by, z - az - bz, u0, v1, col, a);
        v(x + ax - bx, y + ay - by, z + az - bz, u1, v1, col, a);
        v(x + ax + bx, y + ay + by, z + az + bz, u1, v0, col, a);
        v(x - ax + bx, y - ay + by, z - az + bz, u0, v0, col, a);
    }

    private static void atlas(int f, double x, double y, double z, double w, double h, double rot, int col, double a) {
        float in = 0.004f;
        int cx = f % 4, cy = f / 4;
        billUV(x, y, z, w, h, rot, col, a, cx / 4f + in, cy / 4f + in, (cx + 1) / 4f - in, (cy + 1) / 4f - in);
    }

    /** Sprite animé (atlas 16 images) avec fondu entre images : fr = position dans l'animation. */
    static void flip(double x, double y, double z, double w, double h, double rot, int col, double a, double fr) {
        if (a <= 0.003) return;
        fr = ((fr % 16) + 16) % 16;
        int f0 = (int) fr, f1 = (f0 + 1) % 16;
        double k = fr - f0;
        atlas(f0, x, y, z, w, h, rot, col, a * (1 - k));
        atlas(f1, x, y, z, w, h, rot, col, a * k);
    }

    static void flipF(double x, double y, double z, double w, double h, double rot, int col, double a) {
        flip(x, y, z, w, h, rot, col, a, T * 10 + rot * 3.7);
    }

    static void flipS(double x, double y, double z, double w, double h, double rot, int col, double a) {
        flip(x, y, z, w, h, rot, col, a, T * 3 + rot * 5.3);
    }

    /** Ruban entre deux points, toujours tourné vers la caméra (faisceaux, éclairs, traînées). */
    static void ribbon(double ax, double ay, double az, double bx, double by, double bz,
                       double w0, double w1, int col, double a, float v0, float v1) {
        if (a <= 0.003) return;
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double tx = cam.x - (ax + bx) / 2, ty = cam.y - (ay + by) / 2, tz = cam.z - (az + bz) / 2;
        double sx = dy * tz - dz * ty, sy = dz * tx - dx * tz, sz = dx * ty - dy * tx;
        double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1e-6) return;
        sx /= len; sy /= len; sz /= len;
        v(ax - sx * w0 / 2, ay - sy * w0 / 2, az - sz * w0 / 2, 0, v0, col, a);
        v(ax + sx * w0 / 2, ay + sy * w0 / 2, az + sz * w0 / 2, 1, v0, col, a);
        v(bx + sx * w1 / 2, by + sy * w1 / 2, bz + sz * w1 / 2, 1, v1, col, a);
        v(bx - sx * w1 / 2, by - sy * w1 / 2, bz - sz * w1 / 2, 0, v1, col, a);
    }

    /** Ruban posé à plat (fissures). */
    static void strip(double ax, double ay, double az, double bx, double by, double bz, double w, int col, double a) {
        double dx = bx - ax, dz = bz - az, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-6) return;
        double sx = -dz / len * w / 2, sz = dx / len * w / 2;
        v(ax - sx, ay, az - sz, 0, 0, col, a);
        v(ax + sx, ay, az + sz, 1, 0, col, a);
        v(bx + sx, by, bz + sz, 1, 1, col, a);
        v(bx - sx, by, bz - sz, 0, 1, col, a);
    }

    /** Carré horizontal (anneaux d'onde de choc, halos au sol), demi-côté half. */
    static void flat(double x, double y, double z, double half, double rot, int col, double a) {
        if (a <= 0.003) return;
        double cr = Math.cos(rot), sr = Math.sin(rot);
        double[][] k = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (double[] p : k) {
            double rx = (p[0] * cr - p[1] * sr) * half, rz = (p[0] * sr + p[1] * cr) * half;
            v(x + rx, y, z + rz, (float) ((p[0] + 1) / 2), (float) ((p[1] + 1) / 2), col, a);
        }
    }

    private static void dv(double x, double y, double z, double r, int la, int lo, int LA, int LO, int col, double a) {
        double th = lo * Math.PI * 2 / LO, ph = la * (Math.PI / 2) / LA;
        double nx = Math.cos(ph) * Math.cos(th), ny = Math.sin(ph), nz = Math.cos(ph) * Math.sin(th);
        double px = x + r * nx, py = y + r * ny, pz = z + r * nz;
        double vx = cam.x - px, vy = cam.y - py, vz = cam.z - pz, vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double f = Math.abs((nx * vx + ny * vy + nz * vz) / Math.max(vl, 1e-6));
        v(px, py, pz, 0.5f, 0.5f, col, a * (Math.pow(1 - f, 2.2) + 0.06));
    }

    /** Dôme de lumière (onde de choc sphérique) : bord brillant, centre transparent. Utiliser avec Tex.GLOW additif. */
    static void dome(double x, double y, double z, double r, int col, double a) {
        if (a <= 0.003) return;
        int LA = 10, LO = 28;
        for (int la = 0; la < LA; la++)
            for (int lo = 0; lo < LO; lo++) {
                dv(x, y, z, r, la, lo, LA, LO, col, a);
                dv(x, y, z, r, la, lo + 1, LA, LO, col, a);
                dv(x, y, z, r, la + 1, lo + 1, LA, LO, col, a);
                dv(x, y, z, r, la + 1, lo, LA, LO, col, a);
            }
    }

    /** Lot de nuages triés de l'arrière vers l'avant (mélange alpha correct). */
    static final class Puffs {
        final ArrayList<double[]> l = new ArrayList<>();

        void add(double x, double y, double z, double size, double rot, int col, double a) {
            if (a > 0.003) l.add(new double[]{x, y, z, size, rot, col, a});
        }

        private static double d2(double[] p) {
            double dx = p[0] - cam.x, dy = p[1] - cam.y, dz = p[2] - cam.z;
            return dx * dx + dy * dy + dz * dz;
        }

        void flush() {
            if (l.isEmpty()) return;
            l.sort((p, q) -> Double.compare(d2(q), d2(p)));
            begin(Tex.SMOKEA, false);
            for (double[] p : l) flipS(p[0], p[1], p[2], p[3], p[3], p[4], (int) p[5], p[6]);
            end();
            l.clear();
        }
    }
}
