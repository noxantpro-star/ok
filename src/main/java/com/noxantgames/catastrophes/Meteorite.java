package com.noxantgames.catastrophes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Meteorite extends Disaster {
    static final int[] CRATER = {5, 9, 14, 21, 30};
    private Vec3 cur;
    private final Vec3 vel, target;
    private final double speed;
    private boolean hit = false;
    private int since = 0;

    public Meteorite(Ctx c) {
        super(c);
        target = new Vec3(cx, pos.getY() + 1, cz);
        double a = new java.util.Random(seed).nextDouble() * Fx.TAU;
        speed = 3.0 + 0.6 * lvl;
        cur = target.add(Math.cos(a) * 140, 240, Math.sin(a) * 140);
        vel = target.subtract(cur).normalize().scale(speed);
        if (lvl >= 2) announce("§6☄ Meteor incoming — level " + lvl);
    }

    @Override
    public void tick() {
        if (!hit) {
            cur = cur.add(vel);
            double size = 1.5 + lvl * 1.2;
            Fx.many(level, ParticleTypes.FLAME, cur.x, cur.y, cur.z, 25 + lvl * 15, size, 0.05);
            Fx.many(level, ParticleTypes.LARGE_SMOKE, cur.x, cur.y, cur.z, 10 + lvl * 5, size, 0.02);
            Fx.many(level, ParticleTypes.LAVA, cur.x, cur.y, cur.z, 6, size, 0.1);
            for (int i = 1; i <= 18; i++) {
                Vec3 q = cur.subtract(vel.scale(i * 1.5));
                Fx.many(level, ParticleTypes.FLAME, q.x, q.y, q.z, 4, size * 0.6, 0.02);
                if (i % 3 == 0) Fx.many(level, ParticleTypes.LARGE_SMOKE, q.x, q.y, q.z, 3, size * 0.8, 0.02);
            }
            if (age % 8 == 0) Fx.sound(level, cur.x, cur.y, cur.z, SoundEvents.LIGHTNING_BOLT_THUNDER, 40f, 0.5f);
            if (cur.distanceTo(target) <= speed + 1 || cur.y <= target.y) impact();
            return;
        }
        since++;
        double R = CRATER[lvl - 1];
        double ring = since * 2.5;
        for (int i = 0; i < 90; i++) {
            double a = i * Fx.TAU / 90;
            Fx.one(level, ParticleTypes.CLOUD, cx + Math.cos(a) * ring, target.y + 0.5, cz + Math.sin(a) * ring, 0, 0.05, 0);
        }
        double top = Math.min(since * 2.0, 40 + lvl * 15);
        for (int i = 0; i < 30; i++) {
            double h = Fx.rnd() * top;
            Fx.one(level, since < 25 && Fx.rnd() < 0.4 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                    cx + Fx.rs() * (2 + lvl), target.y + h, cz + Fx.rs() * (2 + lvl), 0, 0.04, 0);
        }
        if (lvl >= 2 && since % 4 == 0) Fx.fire(level, cx, cz, 0, R * 2, 6);
        if (since < 40) Fx.shake(level, target, R * 8, 0.1);
    }

    private void impact() {
        hit = true;
        double R = CRATER[lvl - 1];
        level.explode(null, target.x, target.y, target.z, (float) Math.min(11, 3 + lvl * 1.6), true, DisasterManager.mode());
        DisasterManager.carve(level, pos.getX(), pos.getY(), pos.getZ(), (int) R, 0.5);
        Fx.many(level, ParticleTypes.EXPLOSION_EMITTER, cx, target.y + 2, cz, 3 + lvl * 2, R * 0.4, 0);
        Fx.many(level, ParticleTypes.FLASH, cx, target.y + 3, cz, 10 + lvl * 4, R * 0.3, 0);
        Fx.damage(level, target, R * 2.5, 10 + lvl * 10, 2.0 + lvl * 0.4);
        Fx.sound(level, cx, target.y, cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 120f, 0.6f);
        for (int i = 0; i < lvl - 2; i++) {
            int x = pos.getX() + (int) (Fx.rs() * (12 + 5 * lvl)), z = pos.getZ() + (int) (Fx.rs() * (12 + 5 * lvl));
            int y = Fx.loaded(level, x, z) ? Fx.ground(level, x, z) - 1 : pos.getY();
            DisasterManager.add(new Meteorite(new Ctx(level, new BlockPos(x, y, z), 1, dir)));
        }
    }

    @Override
    public boolean finished() { return hit && since >= 70; }

    @Override public int fxType() { return 0; }
}
