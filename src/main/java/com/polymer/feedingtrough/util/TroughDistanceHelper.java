package com.polymer.feedingtrough.util;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;

public final class TroughDistanceHelper {
    public static final int DEFAULT_VERTICAL_TOLERANCE = 2;

    private TroughDistanceHelper() {
    }

    public static boolean isWithinHorizontalRange(Entity entity, BlockPos troughPos, int rangeBlocks, int yTolerance) {
        if (rangeBlocks <= 0) return false;
        double cx = troughPos.getX() + 0.5;
        double cz = troughPos.getZ() + 0.5;
        double dx = entity.getX() - cx;
        double dz = entity.getZ() - cz;
        double horizSq = dx * dx + dz * dz;
        double r = rangeBlocks;
        if (horizSq > r * r) return false;
        int dy = Math.abs(entity.getBlockY() - troughPos.getY());
        return dy <= yTolerance;
    }
}
