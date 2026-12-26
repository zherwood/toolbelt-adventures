package com.xenos.toolbelt.atlas;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The map's idea of terrain: each chunk is a 4x4 grid of 4-block cells, and a cell is either land or
 * water (judged by the top block at its centre). One chunk is remembered as 16 bits, one per cell, set
 * for water. That is enough for coastlines and little else, which is the point.
 */
public final class Terrain {
    private static final long MASK22 = 0x3FFFFFL;

    private Terrain() {}

    /** Identifies a chunk. 22 bits each way covers the whole world border. */
    public static long key(int chunkX, int chunkZ) {
        return (chunkX & MASK22) | ((chunkZ & MASK22) << 22);
    }

    /** A chunk and its 16 water bits in one long, for saving and for the network. */
    public static long pack(long key, int water) {
        return key | ((long) water << 44);
    }

    public static long keyOf(long packed) { return packed & ((1L << 44) - 1); }

    public static int waterOf(long packed) { return (int) (packed >>> 44) & 0xFFFF; }

    public static int chunkX(long key) { return signExtend22(key & MASK22); }

    public static int chunkZ(long key) { return signExtend22((key >>> 22) & MASK22); }

    private static int signExtend22(long v) { return (int) ((v << 42) >> 42); }

    /** Bit for the cell containing this block position (x and z are world coordinates). */
    public static int bit(int blockX, int blockZ) {
        return 1 << ((((blockZ & 15) >> 2) << 2) | ((blockX & 15) >> 2));
    }

    /** Reads a loaded chunk: sets the bit of every cell whose centre is water (or ice over water). */
    public static int sample(LevelChunk chunk) {
        int water = 0;
        for (int cz = 0; cz < 4; cz++) {
            for (int cx = 0; cx < 4; cx++) {
                int x = cx * 4 + 2;
                int z = cz * 4 + 2;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                BlockPos pos = new BlockPos(chunk.getPos().getBlockX(x), top, chunk.getPos().getBlockZ(z));
                BlockState state = chunk.getBlockState(pos);
                boolean isWater = state.getFluidState().is(FluidTags.WATER);
                if (!isWater && state.is(BlockTags.ICE)) { // a frozen sea is still sea
                    isWater = chunk.getBlockState(pos.below()).getFluidState().is(FluidTags.WATER);
                }
                if (isWater) water |= 1 << (cz * 4 + cx);
            }
        }
        return water;
    }
}
