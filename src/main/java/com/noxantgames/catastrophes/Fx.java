package com.noxantgames.catastrophes;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Fx {
    public static final double TAU = Math.PI * 2;
    public static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Particules vanilla (désactivées par défaut : le rendu est fait par le mod client). */
    public static boolean vanilla = false;

    private Fx() {}

    public static double rnd() { return ThreadLocalRandom.current().nextDouble(); }
    public static double rs() { return rnd() * 2 - 1; }

    /** Une particule précise avec vitesse (envoyée jusqu'à 512 blocs). */
    public static void one(ServerLevel l, ParticleOptions o, double x, double y, double z, double vx, double vy, double vz) {
        if (!vanilla) return;
        for (ServerPlayer p : l.players()) l.sendParticles(p, o, true, x, y, z, 0, vx, vy, vz, 1.0);
    }

    /** n particules dispersées autour d'un point. */
    public static void many(ServerLevel l, ParticleOptions o, double x, double y, double z, int n, double spread, double speed) {
        if (!vanilla) return;
        for (ServerPlayer p : l.players()) l.sendParticles(p, o, true, x, y, z, n, spread, spread, spread, speed);
    }

    public static void sound(ServerLevel l, double x, double y, double z, SoundEvent s, float vol, float pitch) {
        l.playSound(null, x, y, z, s, SoundSource.AMBIENT, vol, pitch);
    }

    /** Secoue la caméra des joueurs proches (animation de dégât) + petites secousses. */
    public static void shake(ServerLevel l, Vec3 c, double radius, double push) {
        for (ServerPlayer p : l.players()) {
            if (p.position().distanceTo(c) > radius) continue;
            p.connection.send(new ClientboundHurtAnimationPacket(p));
            if (push > 0 && p.onGround()) {
                p.setDeltaMovement(p.getDeltaMovement().add(rs() * push, push * 0.6 * rnd(), rs() * push));
                p.hurtMarked = true;
            }
        }
    }

    public static boolean loaded(ServerLevel l, int x, int z) { return l.hasChunk(x >> 4, z >> 4); }

    /** Y du premier bloc libre au-dessus du sol (feuillages ignorés). */
    public static int ground(ServerLevel l, int x, int z) {
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    public static void damage(ServerLevel l, Vec3 c, double radius, float max, double knock) {
        AABB bb = new AABB(c, c).inflate(radius);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, bb)) {
            double d = e.position().distanceTo(c);
            if (d > radius) continue;
            double f = 1 - d / radius;
            e.hurt(l.damageSources().explosion(null, null), (float) (max * f));
            if (knock > 0) {
                Vec3 v = e.position().subtract(c).normalize();
                e.setDeltaMovement(e.getDeltaMovement().add(v.x * knock * f, 0.4 * knock * f + 0.1, v.z * knock * f));
                e.hurtMarked = true;
            }
        }
    }

    /** Allume des feux au sol dans une couronne. */
    public static void fire(ServerLevel l, double cx, double cz, double minR, double maxR, int n) {
        if (!DisasterManager.destruction) return;
        for (int i = 0; i < n; i++) {
            double a = rnd() * TAU, r = minR + rnd() * (maxR - minR);
            int x = (int) Math.floor(cx + Math.cos(a) * r), z = (int) Math.floor(cz + Math.sin(a) * r);
            if (!loaded(l, x, z)) continue;
            BlockPos bp = new BlockPos(x, ground(l, x, z), z);
            if (l.getBlockState(bp).isAir() && !l.getBlockState(bp.below()).isAir()
                    && l.getBlockState(bp.below()).getFluidState().isEmpty())
                l.setBlock(bp, Blocks.FIRE.defaultBlockState(), 3);
        }
    }
}
