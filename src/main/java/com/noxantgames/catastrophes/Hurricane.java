package com.noxantgames.catastrophes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Hurricane extends Disaster {
    private final double R;
    private final int dur;
    private double x, z;
    private final Vec3 drift;

    public Hurricane(Ctx c) {
        super(c);
        R = 25 + 12 * lvl;
        dur = 900 + 450 * lvl;
        x = cx; z = cz;
        Vec3 h = new Vec3(c.dir().x, 0, c.dir().z);
        drift = h.lengthSqr() < 1e-4 ? Vec3.ZERO : h.normalize().scale(0.1);
        level.setWeatherParameters(0, dur + 200, true, true);
        announce("§7🌀 Hurricane level " + lvl + " — take cover!");
    }

    @Override
    public void tick() {
        double f = Math.max(0, Math.min(1, age / 100.0) * Math.min(1, (dur - age) / 100.0));
        x += drift.x; z += drift.z;
        int gy = Fx.loaded(level, (int) x, (int) z) ? Fx.ground(level, (int) x, (int) z) : pos.getY();

        if (f > 0) {
            for (int arm = 0; arm < 4; arm++) {
                double t0 = age * 0.13 + arm * Math.PI / 2;
                for (int s = 1; s <= 12; s++) {
                    double r = R * s / 12.0, th = t0 + r * 0.14;
                    double y = gy + 4 + 50 * Math.pow(1 - r / R, 1.5) * f;
                    Fx.many(level, ParticleTypes.CLOUD, x + Math.cos(th) * r, y, z + Math.sin(th) * r, 3, 2.0, 0.02);
                    if (s % 3 == 0) Fx.many(level, ParticleTypes.LARGE_SMOKE, x + Math.cos(th) * r, y, z + Math.sin(th) * r, 1, 1.5, 0.02);
                    if (s % 2 == 0) Fx.many(level, ParticleTypes.POOF, x + Math.cos(th) * r, gy + 1, z + Math.sin(th) * r, 2, 2.0, 0.1);
                }
            }
            for (int h = 0; h <= 70; h += 4) {
                double r = R * 0.14 + h * 0.08, th = age * 0.22 + h * 0.15;
                Fx.many(level, ParticleTypes.LARGE_SMOKE, x + Math.cos(th) * r, gy + h, z + Math.sin(th) * r, 2, 1.5, 0.02);
            }
        }

        AABB bb = new AABB(x - R, gy - 20, z - R, x + R, gy + 120, z + R);
        for (Entity e : level.getEntities((Entity) null, bb, en -> !en.isSpectator())) {
            double dx = e.getX() - x, dz = e.getZ() - z, d = Math.sqrt(dx * dx + dz * dz);
            if (d > R || d < R * 0.1) continue;
            double ratio = 1 - d / R, inv = 1 / Math.max(d, 1), w = (0.03 + 0.025 * lvl) * f * ratio;
            double up = d < R * 0.55 ? (0.02 + 0.012 * lvl) * f * ratio : 0;
            Vec3 v = e.getDeltaMovement().add(-dz * inv * w * 2 - dx * inv * w * 0.8, up, dx * inv * w * 2 - dz * inv * w * 0.8);
            if (v.length() > 1.8) v = v.normalize().scale(1.8);
            e.setDeltaMovement(v);
            e.hurtMarked = true;
        }

        if (Fx.rnd() < 0.012 * lvl * f) {
            double a = Fx.rnd() * Fx.TAU, r = R * Fx.rnd();
            int bx = (int) (x + Math.cos(a) * r), bz = (int) (z + Math.sin(a) * r);
            if (Fx.loaded(level, bx, bz)) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(bx + 0.5, Fx.ground(level, bx, bz), bz + 0.5);
                    level.addFreshEntity(bolt);
                }
            }
        }

        if (DisasterManager.destruction && f > 0.4) {
            for (int i = 0; i < lvl * 2; i++) {
                double a = Fx.rnd() * Fx.TAU, r = R * (0.12 + 0.88 * Fx.rnd());
                int bx = (int) (x + Math.cos(a) * r), bz = (int) (z + Math.sin(a) * r);
                if (!Fx.loaded(level, bx, bz)) continue;
                int by = Fx.ground(level, bx, bz) - 1 + (int) (Fx.rnd() * 12);
                BlockPos bp = new BlockPos(bx, by, bz);
                BlockState s = level.getBlockState(bp);
                float h = s.getDestroySpeed(level, bp);
                if (s.isAir() || h < 0 || h > 0.3 + 0.6 * lvl || s.hasBlockEntity() || !s.getFluidState().isEmpty()) continue;
                FallingBlockEntity fb = FallingBlockEntity.fall(level, bp, s);
                fb.dropItem = false;
                fb.setDeltaMovement(-Math.sin(a) * 0.6 + Fx.rs() * 0.2, 0.5, Math.cos(a) * 0.6 + Fx.rs() * 0.2);
            }
        }
    }

    @Override public boolean finished() { return age >= dur; }
    @Override public void stop() { level.setWeatherParameters(6000, 0, false, false); }

    @Override public int fxType() { return 2; }
}
