package com.xenos.toolbelt.camp;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * What a camp looks like right now: the blocks its firelight covers, what is in them, and whether
 * it still counts as a camp.
 *
 * @param area      packed positions of every block the campfire's light reaches (see {@link CampEval})
 * @param pieces    how many camp-piece blocks are in the area
 * @param tents     the tents that count: inside the area, owned by the camp's party, within the limit
 * @param problem   why it is not a camp, or NONE
 * @param missing   for NEED_PIECES: how many more pieces are needed
 * @param evaluated game time of this evaluation
 */
public record CampState(LongSet area, int pieces, List<BlockPos> tents, Problem problem, int missing, long evaluated) {
    public enum Problem { NONE, FIRE_OUT, DIMENSION, NO_TENT, NEED_PIECES, NEED_LODESTONE }

    public boolean valid() { return problem == Problem.NONE; }

    public boolean covers(BlockPos pos) { return area.contains(pos.asLong()); }
}
