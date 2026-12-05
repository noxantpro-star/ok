package com.noxantgames.catastrophes;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Mur d'eau qui avance : l'eau est posée devant puis retirée derrière (aucune inondation permanente). */
public final class Tsunami extends Disaster {
    private final Vec3 d, perp;
    private final int W;
    private final double H, travel, speed;
    private double dist = 0;
    private boolean done = false;
    private final LongOpenHashSet placed = new LongOpenHashSet();

    public Tsunami(Ctx c) {
        super(c);
        Vec3 h = new Vec3(c.dir().x, 0, c.dir().z);
        d = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
        perp = new Vec3(-d.z, 0, d.x);
        W = 30 + 16 * lvl;
        H = 8 + 5 * lvl;
        travel = 120 + 20 * lvl + 160;
        speed = 0.9 + 0.15 * lvl;
        announce("§9🌊 Tsunami level " + lvl + " — run!");
    }

    private void clear() {
        for (long k : placed) {
            BlockPos p = BlockPos.of(k);
            if (level.getBlockState(p).is(Blocks.WATER)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Fx.FLAGS);
        }
        placed.clear();
    }

    @Override
    public void tick() {
        clear();
        if (dist >= travel) { done = true; return; }
        dist += speed;
        double atten = 1 - 0.4 * (dist / travel);
        for (int i = 0; i < W; i++) {
            double o = i - W / 2.0 + 0.5;
            int h = (int) Math.round(H * atten * Math.sqrt(Math.sin(Math.PI * (i + 0.5) / W)));
            for (int k = 0; k < 2; k++) {
                int x = (int) Math.floor(cx + d.x * (dist + k) + perp.x * o);
                int z = (int) Math.floor(cz + d.z * (dist + k) + perp.z * o);
                if (!Fx.loaded(level, x, z)) continue;
                int g = Fx.ground(level, x, z);
                for (int y = g; y < g + h; y++) {
                    BlockPos bp = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(bp);
                    float hd = s.getDestroySpeed(level, bp);
                    boolean soft = DisasterManager.destruction && hd >= 0 && hd <= 0.3f + lvl * 0.5f && s.getFluidState().isEmpty();
                    if (s.isAir() || !soft) continue;
                    level.setBlock(bp, Blocks.AIR.defaultBlockState(), Fx.FLAGS);
                }
                if (k == 0 && i % 3 == 0) {
                    Fx.many(level, ParticleTypes.SPLASH, x + .5, g + h, z + .5, 8, 1.5, 0.3);
                    Fx.many(level, ParticleTypes.CLOUD, x + .5, g + h + 1, z + .5, 3, 1.2, 0.1);
                }
            }
        }
        Vec3 front = new Vec3(cx + d.x * dist, pos.getY(), cz + d.z * dist);
        AABB bb = new AABB(front, front).inflate(W / 2.0 + 4, H + 30, W / 2.0 + 4);
        for (Entity e : level.getEntities((Entity) null, bb, en -> !en.isSpectator())) {
            double rx = e.getX() - front.x, rz = e.getZ() - front.z;
            double along = rx * d.x + rz * d.z, side = rx * perp.x + rz * perp.z;
            if (along < -4 || along > 3 || Math.abs(side) > W / 2.0) continue;
            e.setDeltaMovement(d.x * speed * 1.2, Math.max(e.getDeltaMovement().y, 0.25), d.z * speed * 1.2);
            e.hurtMarked = true;
            if (e instanceof LivingEntity le && age % 10 == 0) le.hurt(level.damageSources().drown(), 1 + lvl);
        }
        if (age % 12 == 0) Fx.sound(level, front.x, front.y, front.z, SoundEvents.ENDER_DRAGON_GROWL, 30f, 0.5f);
    }

    @Override public boolean finished() { return done; }
    @Override public void stop() { clear(); }

    @Override public int fxType() { return 1; }
}
