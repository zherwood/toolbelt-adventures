package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.ModTags;
import com.xenos.toolbelt.block.TentBlock;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Works out what a camp covers and whether it is valid. Pure reading: never changes the world. */
public final class CampEval {
    private CampEval() {}

    /**
     * Spreads the campfire's light the way vanilla does (one level lost per block, more through
     * dense blocks, nothing through solid ones) and keeps every block at or above the threshold.
     * Our own pass, so the camp is the same whatever else lights the area, and a torch or lantern
     * doesn't make a camp bigger.
     */
    static LongSet flood(ServerLevel level, BlockPos fire, int startLevel, int threshold) {
        Long2IntOpenHashMap best = new Long2IntOpenHashMap();
        best.defaultReturnValue(-1);
        LongArrayList[] buckets = new LongArrayList[startLevel + 1];
        for (int i = 0; i <= startLevel; i++) buckets[i] = new LongArrayList();
        best.put(fire.asLong(), startLevel);
        buckets[startLevel].add(fire.asLong());
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int lvl = startLevel; lvl >= threshold; lvl--) {
            LongArrayList bucket = buckets[lvl];
            for (int i = 0; i < bucket.size(); i++) {
                long key = bucket.getLong(i);
                if (best.get(key) != lvl) continue; // reached a better way since
                for (Direction dir : Direction.values()) {
                    cursor.set(key).move(dir);
                    if (!level.isLoaded(cursor)) continue;
                    BlockState state = level.getBlockState(cursor);
                    int next = lvl - Math.max(1, state.getLightBlock(level, cursor));
                    if (next < threshold) continue;
                    long nk = cursor.asLong();
                    if (best.get(nk) >= next) continue;
                    best.put(nk, next);
                    buckets[next].add(nk);
                }
            }
        }
        return new LongOpenHashSet(best.keySet());
    }

    /** Evaluates the camp whose fire is at {@code fire}, belonging to the given player. */
    public static CampState evaluate(ServerLevel level, BlockPos fire, UUID owner, String ownerName) {
        long now = level.getGameTime();
        BlockState fireState = level.getBlockState(fire);
        if (!(fireState.getBlock() instanceof CampfireBlock) || !fireState.getValue(CampfireBlock.LIT)) {
            return new CampState(new LongOpenHashSet(), 0, List.of(), CampState.Problem.FIRE_OUT, 0, now);
        }
        boolean overworld = level.dimension() == Level.OVERWORLD;
        if (!overworld && !Config.OTHER_DIMENSIONS.get()) {
            return new CampState(new LongOpenHashSet(), 0, List.of(), CampState.Problem.DIMENSION, 0, now);
        }

        int start = Math.min(15, fireState.getLightEmission(level, fire));
        int threshold = Math.min(Config.CAMP_LIGHT_THRESHOLD.get(), start);
        LongSet area = flood(level, fire, start, threshold);

        int pieces = 0;
        boolean lodestone = false;
        for (long key : area) {
            BlockState s = level.getBlockState(BlockPos.of(key));
            if (s.is(ModTags.CAMP_PIECES)) pieces++;
            if (s.is(Blocks.LODESTONE)) lodestone = true;
        }

        List<BlockPos> tents = new ArrayList<>();
        int limit = Config.TENTS_PER_CAMP.get();
        for (Map.Entry<BlockPos, TentRecord> e : CampData.get(level).tents().entrySet()) {
            if (tents.size() >= limit) break;
            BlockPos pos = e.getKey();
            if (!area.contains(pos.asLong())) continue;
            if (!(level.getBlockState(pos).getBlock() instanceof TentBlock)) continue;
            TentRecord rec = e.getValue();
            if (Parties.sameParty(level.getServer(), owner, ownerName, rec.owner(), rec.ownerName())) tents.add(pos);
        }

        CampState.Problem problem = CampState.Problem.NONE;
        int missing = 0;
        if (tents.isEmpty()) {
            problem = CampState.Problem.NO_TENT;
        } else if (overworld) {
            missing = Config.EXTRA_PIECES.get() - pieces;
            if (missing > 0) problem = CampState.Problem.NEED_PIECES;
        } else if (!lodestone) {
            problem = CampState.Problem.NEED_LODESTONE;
        }
        return new CampState(area, pieces, tents, problem, Math.max(0, missing), now);
    }
}
