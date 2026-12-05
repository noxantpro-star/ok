package com.noxantgames.catastrophes.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.noxantgames.catastrophes.FxPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class ClientFx {
    abstract static class Effect {
        final long t0 = System.nanoTime();
        final java.util.BitSet fired = new java.util.BitSet();

        /** Vrai une seule fois, dès que t atteint when (déclencheurs de sons). */
        boolean once(int id, double t, double when) {
            if (t < when || fired.get(id)) return false;
            fired.set(id);
            return true;
        }

        abstract void render(double t);
        abstract boolean done(double t);
        int hud(Vec3 p, double t) { return 0; }
        float shake(Vec3 p, double t) { return 0; }
        float bars(Vec3 p, double t) { return 0; }
        /** Étalonnage : {R, G, B (teinte multiplicative 0-255), force 0..1, vignette 0..1} ou null. */
        double[] grade(Vec3 p, double t) { return null; }
        /** Bloom : {x, y, z (monde), intensité, couleur RGB} ou null. */
        double[] glare(Vec3 p, double t) { return null; }
    }

    private static final List<Effect> FX = new ArrayList<>();
    private static float jx, jy;

    private ClientFx() {}

    /** Son local avec retard de propagation (le tonnerre arrive après l'éclair). */
    static void snd(SoundEvent e, double x, double y, double z, float vol, float pitch) {
        var l = Minecraft.getInstance().level;
        if (l != null) l.playLocalSound(x, y, z, e, SoundSource.AMBIENT, vol, pitch, true);
    }

    static double now(Effect e) { return (System.nanoTime() - e.t0) / 1e9; }

    public static void spawn(FxPayload p) {
        switch (p.kind()) {
            case -1 -> FX.clear();
            case 0 -> FX.add(new Effects.Meteor(p));
            case 1 -> FX.add(new Effects.TsunamiFx(p));
            case 2 -> FX.add(new Effects.HurricaneFx(p));
            case 3 -> FX.add(new Effects.Nuke(p));
            case 4 -> FX.add(new Effects.QuakeFx(p));
            case 5 -> FX.add(new Effects.PlantFx(p));
            default -> { }
        }
    }

    public static void render(WorldRenderContext ctx) {
        if (FX.isEmpty() || Minecraft.getInstance().level == null) return;
        Tex.init();
        Gfx.frame(ctx.matrixStack().last().pose(), ctx.camera(), ctx.projectionMatrix());
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        FogRenderer.setupNoFog();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        for (Effect e : FX) {
            double t = now(e);
            Gfx.T = t;
            e.render(t);
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** Quad plein écran / centré, dessiné immédiatement (mêmes sommets que GuiGraphics.fill). */
    private static void quad(GuiGraphics g, ResourceLocation tex, double x0, double y0, double x1, double y1, int r, int gg, int b, int a) {
        g.flush();
        Gfx.useShader();
        RenderSystem.setShaderTexture(0, tex);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(m, (float) x0, (float) y0, 0f).setUv(0f, 0f).setColor(r, gg, b, a);
        bb.addVertex(m, (float) x0, (float) y1, 0f).setUv(0f, 1f).setColor(r, gg, b, a);
        bb.addVertex(m, (float) x1, (float) y1, 0f).setUv(1f, 1f).setColor(r, gg, b, a);
        bb.addVertex(m, (float) x1, (float) y0, 0f).setUv(1f, 0f).setColor(r, gg, b, a);
        MeshData md = bb.build();
        if (md != null) BufferUploader.drawWithShader(md);
    }

    public static void hud(GuiGraphics g, DeltaTracker dt) {
        LocalPlayer pl = Minecraft.getInstance().player;
        if (pl == null || FX.isEmpty()) return;
        Vec3 p = pl.position();
        int w = g.guiWidth(), h = g.guiHeight();
        float bars = 0;
        double mr = 1, mg = 1, mb = 1, vig = 0;
        List<double[]> glares = new ArrayList<>();
        for (Effect e : FX) {
            double t = now(e);
            double[] gr = e.grade(p, t);
            if (gr != null) {
                double s = Math.max(0, Math.min(1, gr[3])) * 0.7;
                mr *= 1 - (1 - gr[0] / 255.0) * s;
                mg *= 1 - (1 - gr[1] / 255.0) * s;
                mb *= 1 - (1 - gr[2] / 255.0) * s;
                vig = Math.max(vig, Math.min(0.5, gr[4] * 0.8));
            }
            double[] gl = e.glare(p, t);
            if (gl != null) glares.add(gl);
            bars = Math.max(bars, e.bars(p, t));
        }
        RenderSystem.enableBlend();
        if (mr < 0.995 || mg < 0.995 || mb < 0.995) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
            quad(g, Tex.WHITE, 0, 0, w, h, (int) (mr * 255), (int) (mg * 255), (int) (mb * 255), 255);
            RenderSystem.defaultBlendFunc();
        }
        if (vig > 0.01) quad(g, Tex.VIG, 0, 0, w, h, 0, 0, 0, (int) (Math.min(1, vig) * 255));
        for (double[] gl : glares) {
            double[] s = Gfx.project(gl[0], gl[1], gl[2], w, h);
            if (s == null) continue;
            double size = h * 1.8 * Math.min(1.5, gl[3]);
            int col = (int) gl[4];
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            quad(g, Tex.GLOW, s[0] - size / 2, s[1] - size / 2, s[0] + size / 2, s[1] + size / 2,
                    (col >> 16) & 255, (col >> 8) & 255, col & 255, (int) (Math.min(1, gl[3]) * 255));
            RenderSystem.defaultBlendFunc();
        }
        for (Effect e : FX) {
            int c = e.hud(p, now(e));
            if ((c >>> 24) <= 2) continue;
            int cr = (c >> 16) & 255, cg = (c >> 8) & 255, cb = c & 255;
            if (cr + cg + cb > 600) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                quad(g, Tex.WHITE, 0, 0, w, h, cr, cg, cb, c >>> 24);
                RenderSystem.defaultBlendFunc();
            } else g.fill(0, 0, w, h, c);
        }
        if (bars > 0.01f) {
            int bh = (int) (h * 0.12 * bars);
            g.fill(0, 0, w, bh, 0xFF000000);
            g.fill(0, h - bh, w, h, 0xFF000000);
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer pl = mc.player;
        if (pl == null || mc.level == null) { FX.clear(); jx = jy = 0; return; }
        if (jx != 0 || jy != 0) {
            pl.setYRot(pl.getYRot() - jx);
            pl.setXRot(pl.getXRot() - jy);
            jx = jy = 0;
        }
        Vec3 p = pl.position();
        float s = 0;
        for (Effect e : FX) s += e.shake(p, now(e));
        FX.removeIf(e -> e.done(now(e)));
        if (s > 0.02f) {
            s = Math.min(s, 1.5f) * 0.35f;
            jx = (float) ((Math.random() * 2 - 1) * s);
            jy = (float) ((Math.random() * 2 - 1) * s * 0.7);
            pl.setYRot(pl.getYRot() + jx);
            pl.setXRot(pl.getXRot() + jy);
        }
    }
}
