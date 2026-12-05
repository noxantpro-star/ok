package com.noxantgames.catastrophes;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Accident de centrale : alerte, explosion principale, explosions en chaîne, puis zone de radiation durable. */
public final class NuclearPlant extends Disaster {
    static final int[] CR = {8, 12, 17, 24, 32};
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.2f, 0.6f, 1f), 3f);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.3f, 1f, 0.2f), 1.8f);
    private final int spread, zone, end;

    public NuclearPlant(Ctx c) {
        super(c);
        spread = 6 + lvl * 4;
        zone = 20 + 14 * lvl;
        end = 280 + 1000 * lvl;
        announce("§2☢ Nuclear plant meltdown (level " + lvl + ") — evacuate the area!");
    }

    @Override
    public void tick() {
        double gy = pos.getY();
        if (age < 80) {
            for (int y = 0; y < 160; y += 2) Fx.many(level, BLUE, cx, gy + y, cz, 1, 1.5, 0);
            Fx.many(level, ParticleTypes.END_ROD, cx, gy + Fx.rnd() * 120, cz, 5, 1.0, 0.05);
            if (age % 12 == 0) {
                double x = cx + Fx.rs() * spread, z = cz + Fx.rs() * spread;
                level.explode(null, x, gy + 1, z, 1.5f, Level.ExplosionInteraction.NONE);
            }
            Fx.shake(level, new Vec3(cx, gy, cz), spread * 8, 0.04);
            return;
        }
        if (age == 80) mainBlast();
        if (age <= 300 && age % 5 == 0 && Fx.rnd() < 0.5 + 0.1 * lvl) {
            double a = Fx.rnd() * Fx.TAU, r = Fx.rnd() * spread * 2;
            double x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r;
            if (Fx.loaded(level, (int) x, (int) z))
                level.explode(null, x, Fx.ground(level, (int) x, (int) z) + 1, z, 3f + lvl * 0.5f, true, DisasterManager.mode());
        }
        if (age <= 400) {
            double top = Math.min((age - 80) * 2.5, 150);
            for (int i = 0; i < 50; i++) {
                double h = Fx.rnd() * top, a = Fx.rnd() * Fx.TAU, r = (2 + h * 0.05) * Math.sqrt(Fx.rnd());
                Fx.one(level, (h < 30 && Fx.rnd() < 0.6) ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE,
                        cx + Math.cos(a) * r, gy + h, cz + Math.sin(a) * r, 0, 0.05, 0);
            }
            for (int i = 0; i < 25; i++) Fx.many(level, GREEN, cx, gy + Fx.rnd() * top, cz, 1, 3, 0);
            Fx.fire(level, cx, cz, 0, zone * 0.7, 3);
        }
        for (int i = 0; i < 40; i++) {
            double a = Fx.rnd() * Fx.TAU, r = zone * Math.sqrt(Fx.rnd());
            Fx.many(level, GREEN, cx + Math.cos(a) * r, gy + Fx.rnd() * 6, cz + Math.sin(a) * r, 1, 0.5, 0);
        }
        if (age % 20 == 0) {
            Vec3 c = new Vec3(cx, gy, cz);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(zone))) {
                if (e.position().distanceTo(c) > zone) continue;
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, lvl >= 3 ? 1 : 0));
                e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
                if (lvl >= 4) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            }
        }
    }

    private void mainBlast() {
        Vec3 c = new Vec3(cx, pos.getY(), cz);
        int cr = CR[lvl - 1];
        level.explode(null, cx, c.y + 1, cz, 5f + lvl * 2.2f, true, DisasterManager.mode());
        DisasterManager.carve(level, pos.getX(), pos.getY(), pos.getZ(), cr, 0.7);
        Fx.many(level, ParticleTypes.EXPLOSION_EMITTER, cx, c.y + 3, cz, 12 + lvl * 4, cr * 0.5, 0);
        Fx.many(level, ParticleTypes.FLASH, cx, c.y + 6, cz, 30, cr * 0.5, 0);
        Fx.sound(level, cx, c.y, cz, SoundEvents.LIGHTNING_BOLT_THUNDER, 150f, 0.5f);
        Fx.sound(level, cx, c.y, cz, SoundEvents.WITHER_BREAK_BLOCK, 150f, 0.6f);
        Fx.damage(level, c, cr * 0.8, 2000f, 0);
        Fx.damage(level, c, spread * 3, 60f, 2.5);
    }

    @Override public boolean finished() { return age >= end; }

    @Override public int fxType() { return 5; }
}
