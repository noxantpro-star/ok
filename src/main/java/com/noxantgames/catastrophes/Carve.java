package com.noxantgames.catastrophes;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Creuse un ellipsoïde (cratère) progressivement pour ne pas figer le serveur. */
final class Carve {
    private static final int BUDGET = 70000;
    private final ServerLevel l;
    private final int cx, cy, cz, r, ry, sx, sy, sz;
    private final long total;
    private long idx = 0;

    Carve(ServerLevel l, int cx, int cy, int cz, int r, double ky) {
        this.l = l; this.cx = cx; this.cy = cy; this.cz = cz; this.r = r;
        this.ry = Math.max(2, (int) (r * ky));
        this.sx = 2 * r + 1; this.sz = 2 * r + 1; this.sy = 2 * ry + 1;
        this.total = (long) sx * sy * sz;
    }

    boolean tick() {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = 0;
        while (idx < total && n < BUDGET) {
            long i = idx++; n++;
            int ix = (int) (i % sx);
            long rest = i / sx;
            int iz = (int) (rest % sz);
            int iy = (int) (rest / sz);
            double dx = (ix - r) / (double) r, dy = (iy - ry) / (double) ry, dz = (iz - r) / (double) r;
            double lim = 1.0 + 0.12 * Math.sin(ix * 0.45) * Math.cos(iz * 0.4);
            if (dx * dx + dy * dy + dz * dz > lim * lim) continue;
            p.set(cx + ix - r, cy + iy - ry, cz + iz - r);
            if (p.getY() <= l.getMinBuildHeight() + 1 || !l.hasChunkAt(p)) continue;
            BlockState s = l.getBlockState(p);
            if (s.isAir() || s.getDestroySpeed(l, p) < 0) continue;
            l.setBlock(p, Blocks.AIR.defaultBlockState(), Fx.FLAGS);
        }
        return idx >= total;
    }
}
