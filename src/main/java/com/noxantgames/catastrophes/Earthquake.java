package com.noxantgames.catastrophes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Earthquake extends Disaster {
    private final double R;
    private final int dur, depth, len, width;
    private final double[][] fis; // x0, z0, dx, dz
    private final int[] opened;

    public Earthquake(Ctx c) {
        super(c);
        R = 25 + 18 * lvl;
        dur = 160 + 100 * lvl;
        depth = 8 + lvl * 5;
        len = (int) (R * 0.95);
        width = lvl / 2;
        int n = 2 + lvl;
        fis = new double[n][4];
        opened = new int[n];
        java.util.Random rg = new java.util.Random(seed);
        for (int i = 0; i < n; i++) {
            double a = rg.nextDouble() * Fx.TAU, dx = Math.cos(a), dz = Math.sin(a);
            double ox = (rg.nextDouble() * 2 - 1) * R * 0.25, oz = (rg.nextDouble() * 2 - 1) * R * 0.25;
            fis[i] = new double[]{cx + ox - dx * len / 2, cz + oz - dz * len / 2, dx, dz};
        }
        announce("§e⚠ Earthquake level " + lvl + "!");
    }

    @Override
    public void tick() {
        Vec3 c = new Vec3(cx, pos.getY(), cz);
        double f = Math.max(0, Math.min(1, age / 20.0) * Math.min(1, (dur - age) / 30.0));
        if (age % 2 == 0) Fx.shake(level, c, R * 1.6, (0.05 + 0.02 * lvl) * f);
        if (age % 20 == 0) {
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.ENDER_DRAGON_GROWL, 40f, 0.5f);
            Fx.sound(level, cx, pos.getY(), cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 40f, 0.4f);
        }
        if (!DisasterManager.destruction) { dust(f); return; }

        int target = (int) Math.min(len, len * age / (dur * 0.6));
        for (int i = 0; i < fis.length; i++) {
            for (; opened[i] < target; opened[i]++) openCell(fis[i], opened[i]);
        }
        for (int i = 0; i < lvl * 8; i++) {
            int[] xz = rand();
            if (xz == null) continue;
            int y = Fx.ground(level, xz[0], xz[1]) + 1 + (int) (Fx.rnd() * 24);
            BlockPos bp = new BlockPos(xz[0], y, xz[1]);
            BlockState s = level.getBlockState(bp);
            float h = s.getDestroySpeed(level, bp);
            if (s.isAir() || h < 0 || h > 0.6 + lvl * 0.7 || s.hasBlockEntity() || !s.getFluidState().isEmpty()) continue;
            FallingBlockEntity fb = FallingBlockEntity.fall(level, bp, s);
            fb.dropItem = false;
            fb.setDeltaMovement(Fx.rs() * 0.15, -0.05, Fx.rs() * 0.15);
        }
        for (int i = 0; i < lvl * 2; i++) {
            int[] xz = rand();
            if (xz == null) continue;
            BlockPos bp = new BlockPos(xz[0], Fx.ground(level, xz[0], xz[1]) - 1, xz[1]);
            BlockState s = level.getBlockState(bp);
            float h = s.getDestroySpeed(level, bp);
            if (s.isAir() || h < 0 || h > 2.5 || s.hasBlockEntity() || !s.getFluidState().isEmpty()) continue;
            FallingBlockEntity fb = FallingBlockEntity.fall(level, bp, s);
            fb.dropItem = false;
            fb.setDeltaMovement(Fx.rs() * 0.2, 0.4 + 0.1 * lvl, Fx.rs() * 0.2);
        }
        dust(f);
    }

    private int[] rand() {
        double a = Fx.rnd() * Fx.TAU, r = R * Math.sqrt(Fx.rnd());
        int x = (int) Math.floor(cx + Math.cos(a) * r), z = (int) Math.floor(cz + Math.sin(a) * r);
        return Fx.loaded(level, x, z) ? new int[]{x, z} : null;
    }

    private void dust(double f) {
        for (int i = 0; i < 6 + lvl * 4; i++) {
            int[] xz = rand();
            if (xz != null) Fx.many(level, ParticleTypes.POOF, xz[0] + .5, Fx.ground(level, xz[0], xz[1]) + 0.5, xz[1] + .5, 3, 1.5, 0.05);
        }
    }

    private void openCell(double[] fi, int k) {
        double px = fi[0] + fi[2] * k, pz = fi[1] + fi[3] * k;
        double wob = Math.sin(k * 0.3) * 1.5;
        px += -fi[3] * wob; pz += fi[2] * wob;
        for (int o = -width; o <= width; o++) {
            int x = (int) Math.floor(px - fi[3] * o), z = (int) Math.floor(pz + fi[2] * o);
            if (!Fx.loaded(level, x, z)) continue;
            int g = Fx.ground(level, x, z);
            for (int y = g - 1; y >= g - depth; y--) {
                BlockPos bp = new BlockPos(x, y, z);
                if (y <= level.getMinBuildHeight() + 1) break;
                BlockState s = level.getBlockState(bp);
                if (s.getDestroySpeed(level, bp) < 0 || s.isAir()) continue;
                level.setBlock(bp, (y == g - depth && lvl >= 4) ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState(), Fx.FLAGS);
            }
            if (o == 0) {
                Fx.many(level, ParticleTypes.LARGE_SMOKE, x + .5, g + 1, z + .5, 3, 0.8, 0.05);
                if (lvl >= 4) Fx.many(level, ParticleTypes.LAVA, x + .5, g, z + .5, 2, 0.5, 0.1);
            }
        }
    }

    @Override public boolean finished() { return age >= dur + 40; }

    @Override public int fxType() { return 4; }
}
