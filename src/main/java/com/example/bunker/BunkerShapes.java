package com.example.bunker;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shape helpers. */
final class BunkerShapes {
    private BunkerShapes() {}

    /** A box (x1,y1,z1,x2,y2,z2 in pixels) scaled about the block's floor centre and clamped to the block. */
    static VoxelShape scaled(double[] b, float s) {
        double x1 = 8 + (b[0] - 8) * s, x2 = 8 + (b[3] - 8) * s, z1 = 8 + (b[2] - 8) * s, z2 = 8 + (b[5] - 8) * s;
        return Block.box(Math.max(0, x1), b[1] * s, Math.max(0, z1), Math.min(16, x2), Math.min(16, b[4] * s), Math.min(16, z2));
    }
}
