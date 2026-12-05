package com.noxantgames.catastrophes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class NukeBomb extends Disaster {
    static final int[] RAD = {20, 32, 46, 64, 90};
    private final int R;
    private final double maxSw;
    private Vec3 bomb;
    private boolean boom = false;
    private int t = 0;
    private double sw = 0;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 2f);

    public NukeBomb(Ctx c) {
        super(c);
        R = RAD[lvl - 1];
        maxSw = R * 2.6;
        bomb = new Vec3(cx, pos.getY() + 130, cz);
        announce("§4☢ WARNING: nuclear bomb (level " + lvl + ") — impact imminent!");
    }

    @Override
    public void tick() {
        if (!boom) {
            bomb = bomb.add(0, -1.6, 0);
            Fx.many(level, ParticleTypes.END_ROD, bomb.x, bomb.y, bomb.z, 8, 0.4, 0.05);
            Fx.many(level, ParticleTypes.FLAME, bomb.x, bomb.y + 1, bomb.z, 6, 0.3, 0.05);
            for (double y = bomb.y; y > pos.getY(); y -= 6) Fx.many(level, RED, cx, y, cz, 1, 1.0, 0);
            if (bomb.y <= pos.getY() + 1) detonate();
            return;
        }
        t++;
        double gy = pos.getY();

        if (t <= 60) {
            double fr = R * 0.9 * Math.sin(Math.min(t / 60.0, 1) * Math.PI / 2);
            for (int i = 0; i < 150; i++) {
                double a = Fx.rnd() * Fx.TAU, b = Math.acos(2 * Fx.rnd() - 1), rr = fr * (i % 3 == 0 ? Fx.rnd() : 1);
                double vx = Math.sin(b) * Math.cos(a), vy = Math.cos(b), vz = Math.sin(b) * Math.sin(a);
                ParticleOptions o = i % 10 == 0 ? ParticleTypes.LAVA : (i % 4 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME);
                Fx.one(level, o, cx + vx * rr, gy + fr * 0.5 + vy * rr * 0.8, cz + vz * rr, vx * 0.05, vy * 0.05, vz * 0.05);
            }
        }
        if (t < 150 && t % 2 == 0) Fx.shake(level, new Vec3(cx, gy, cz), R * 7, 0.1);

        if (sw < maxSw) {
            double prev = sw;
            sw += 3 + lvl * 0.5;
            for (int i = 0; i < 160; i++) {
                double a = i * Fx.TAU / 160;
                Fx.one(level, i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE,
                        cx + Math.cos(a) * sw, gy + 1, cz + Math.sin(a) * sw, 0, 0.06, 0);
            }
            if (DisasterManager.destruction) blast(prev, sw);
            Fx.fire(level, cx, cz, prev, sw, 40);
            pushBand(prev);
        }

        if (t <= 700) mushroom();
    }

    private void detonate() {
        boom = true;
        Vec3 c = new Vec3(cx, pos.getY(), cz);
        DisasterManager.carve(level, pos.getX(), pos.getY() - (int) (R * 0.15), pos.getZ(), R, 0.45);
        Fx.many(level, ParticleTypes.EXPLOSION_EMITTER, cx, c.y + 2, cz, 30, R * 0.3, 0);
        Fx.many(level, ParticleTypes.FLASH, cx, c.y + 5, cz, 60, R * 0.5, 0);
        Fx.sound(level, cx, c.y, cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 200f, 0.5f);
        Fx.sound(level, cx, c.y, cz, SoundEvents.WITHER_BREAK_BLOCK, 200f, 0.6f);
        for (ServerPlayer p : level.players()) {
            double d = p.position().distanceTo(c);
            if (d < R * 8) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) (60 + 100 * (1 - d / (R * 8))), 0));
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(R * 2))) {
            if (e.position().distanceTo(c) < R * 2) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 1));
        }
        Fx.damage(level, c, R * 1.0, 4000f, 0);
        Fx.damage(level, c, R * 2.6, 30f, 3);
    }

    private void blast(double prev, double now) {
        for (int i = 0; i < 1500; i++) {
            double a = Fx.rnd() * Fx.TAU, r = prev + Fx.rnd() * (now - prev);
            int x = (int) Math.floor(cx + Math.cos(a) * r), z = (int) Math.floor(cz + Math.sin(a) * r);
            if (!Fx.loaded(level, x, z)) continue;
            double thr = 4.0 * (1 - r / maxSw) * (0.5 + lvl * 0.25);
            int g = Fx.ground(level, x, z);
            for (int dy = -1; dy <= 4; dy++) {
                BlockPos bp = new BlockPos(x, g + dy, z);
                BlockState s = level.getBlockState(bp);
                float h = s.getDestroySpeed(level, bp);
                if (s.isAir() || h < 0 || h > thr) continue;
                level.setBlock(bp, Blocks.AIR.defaultBlockState(), Fx.FLAGS);
            }
        }
    }

    private void pushBand(double prev) {
        Vec3 c = new Vec3(cx, pos.getY(), cz);
        for (Entity e : level.getEntities((Entity) null, new AABB(c, c).inflate(sw + 8), en -> !en.isSpectator())) {
            double dx = e.getX() - cx, dz = e.getZ() - cz, d = Math.sqrt(dx * dx + dz * dz);
            if (d < prev - 4 || d > sw + 4 || d < 0.5) continue;
            double k = 0.6 + 2.2 * (1 - sw / maxSw);
            e.setDeltaMovement(dx / d * k, 0.5 * k, dz / d * k);
            e.hurtMarked = true;
            if (e instanceof LivingEntity le) le.hurt(level.damageSources().explosion(null, null), (float) (4 + lvl * 6 * (1 - sw / maxSw)));
        }
    }

    private void mushroom() {
        double top = Math.min(t * 3.0, R * 2.2 + 30), stemR = R * 0.1 + 2.5, capR = R * 0.5 + 8, base = pos.getY() + 1;
        for (int i = 0; i < 45; i++) {
            double h = Fx.rnd() * top, a = Fx.rnd() * Fx.TAU, r = Math.sqrt(Fx.rnd()) * stemR * (1 + 0.4 * (1 - h / top));
            ParticleOptions o = (t < 150 && Fx.rnd() < 0.5) ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE;
            Fx.one(level, o, cx + Math.cos(a) * r, base + h, cz + Math.sin(a) * r, 0, 0.03, 0);
        }
        if (top > R * 0.4) {
            for (int i = 0; i < 140; i++) {
                double phi = Fx.rnd() * Fx.TAU, psi = Fx.rnd() * Fx.TAU;
                double rr = capR * 0.75 + capR * 0.38 * Math.cos(psi), yy = capR * 0.38 * Math.sin(psi) * 0.9;
                boolean hot = t < 260 && Fx.rnd() < 0.55 * (1 - t / 260.0);
                ParticleOptions o = hot ? ParticleTypes.FLAME : (Fx.rnd() < 0.5 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CLOUD);
                Fx.one(level, o, cx + Math.cos(phi) * rr, base + top + yy, cz + Math.sin(phi) * rr, 0, 0.01, 0);
            }
            for (int i = 0; i < 60; i++) {
                double a = Fx.rnd() * Fx.TAU, r = capR * 0.7 * Math.sqrt(Fx.rnd());
                Fx.one(level, ParticleTypes.LARGE_SMOKE, cx + Math.cos(a) * r, base + top + Fx.rs() * capR * 0.3, cz + Math.sin(a) * r, 0, 0.01, 0);
            }
            for (int i = 0; i < 40; i++) {
                double a = Fx.rnd() * Fx.TAU, r = capR * 0.5 + Fx.rnd() * 4;
                Fx.one(level, ParticleTypes.CLOUD, cx + Math.cos(a) * r, base + top * 0.65, cz + Math.sin(a) * r, 0, 0.02, 0);
            }
        }
    }

    @Override public boolean finished() { return boom && t >= 700; }

    @Override public int fxType() { return 3; }
}
