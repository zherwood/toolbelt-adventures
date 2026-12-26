package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Creating, checking and ending camps. Everything the rest of the mod asks about camps goes through here. */
public final class CampManager {
    /** How long an evaluation is trusted before it is redone. */
    private static final int CACHE_TICKS = 60;
    /** How often camps near players are rechecked. */
    private static final int CHECK_INTERVAL = 40;
    private static final int MAX_EDGE_PARTICLES = 160;

    private static final Map<GlobalPos, CampState> CACHE = new HashMap<>();
    private static final Map<GlobalPos, Integer> PULSES = new HashMap<>();

    private CampManager() {}

    public static void clear() {
        CACHE.clear();
        PULSES.clear();
    }

    // ---- looking camps up ----

    public static CampState state(ServerLevel level, Camp camp, boolean fresh) {
        GlobalPos key = GlobalPos.of(level.dimension(), camp.fire());
        CampState cached = CACHE.get(key);
        if (!fresh && cached != null && level.getGameTime() - cached.evaluated() < CACHE_TICKS) return cached;
        CampState state = CampEval.evaluate(level, camp.fire(), camp.owner(), camp.ownerName());
        CACHE.put(key, state);
        return state;
    }

    /** The valid camp whose firelight covers this position, if any. Camps that have stopped being valid are ended. */
    public static Optional<Located> campCovering(ServerLevel level, BlockPos pos) {
        for (Camp camp : CampData.get(level).camps()) {
            if (camp.fire().distManhattan(pos) > 16) continue;
            CampState st = state(level, camp, false);
            if (!st.valid()) {
                end(level, camp, st);
                continue;
            }
            if (st.covers(pos)) return Optional.of(new Located(level, camp, st));
        }
        return Optional.empty();
    }

    public record Located(ServerLevel level, Camp camp, CampState state) {}

    /** The camp this player owns, in any dimension. */
    public static Optional<Located> campOwnedBy(MinecraftServer server, UUID owner) {
        for (ServerLevel level : server.getAllLevels()) {
            for (Camp camp : CampData.get(level).camps()) {
                if (camp.owner().equals(owner)) return Optional.of(new Located(level, camp, state(level, camp, false)));
            }
        }
        return Optional.empty();
    }

    // ---- creating and ending ----

    /** Another camp (not this fire) closer than the spacing setting, if any. */
    public static boolean tooClose(ServerLevel level, BlockPos fire) {
        double min = Config.CAMP_SPACING.get();
        for (Camp other : CampData.get(level).camps()) {
            if (!other.fire().equals(fire) && other.fire().distSqr(fire) < min * min) return true;
        }
        return false;
    }

    /** Makes this player's camp at the fire, ending any camp they had before. The caller has checked it is valid. */
    public static Camp create(ServerLevel level, BlockPos fire, ServerPlayer owner) {
        campOwnedBy(level.getServer(), owner.getUUID()).ifPresent(old -> {
            end(old.level(), old.camp(), null);
            owner.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.replaced"), false);
        });
        Camp camp = new Camp(fire.immutable(), owner.getUUID(), owner.getGameProfile().getName(), level.getGameTime());
        CampData.get(level).addCamp(camp);
        CACHE.remove(GlobalPos.of(level.dimension(), fire));
        return camp;
    }

    /** Ends a camp. With a state, tells its owner (if online) why. */
    public static void end(ServerLevel level, Camp camp, CampState why) {
        CampData.get(level).removeCamp(camp.fire());
        GlobalPos key = GlobalPos.of(level.dimension(), camp.fire());
        CACHE.remove(key);
        PULSES.remove(key);
        if (why == null) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(camp.owner());
        if (owner != null) {
            owner.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.ended", problemText(why)), false);
        }
    }

    public static Component problemText(CampState st) {
        return switch (st.problem()) {
            case FIRE_OUT -> Component.translatable("msg.xenostoolbelt.camp.problem.fire_out");
            case DIMENSION -> Component.translatable("msg.xenostoolbelt.camp.problem.dimension");
            case NO_TENT -> Component.translatable("msg.xenostoolbelt.camp.problem.no_tent", Config.TENTS_PER_CAMP.get());
            case NEED_PIECES -> Component.translatable("msg.xenostoolbelt.camp.problem.need_pieces", st.missing());
            case NEED_LODESTONE -> Component.translatable("msg.xenostoolbelt.camp.problem.need_lodestone");
            case NONE -> Component.empty();
        };
    }

    // ---- per tick ----

    /** Called every tick for each level. */
    public static void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % CHECK_INTERVAL == 0) {
            for (Camp camp : CampData.get(level).camps()) {
                // Only camps with someone around are rechecked; the rest are checked when next used.
                if (level.getNearestPlayer(camp.fire().getX() + 0.5, camp.fire().getY(), camp.fire().getZ() + 0.5, 64, false) == null) continue;
                CampState st = state(level, camp, true);
                if (!st.valid()) end(level, camp, st);
            }
        }
        if (time % 10 == 0 && !PULSES.isEmpty()) {
            List<GlobalPos> done = new ArrayList<>();
            for (Map.Entry<GlobalPos, Integer> e : PULSES.entrySet()) {
                GlobalPos key = e.getKey();
                if (key.dimension() != level.dimension()) continue;
                Camp camp = CampData.get(level).camp(key.pos());
                CampState st = camp == null ? null : state(level, camp, false);
                if (st != null && st.valid()) drawEdge(level, st);
                int left = e.getValue() - 10;
                if (left <= 0 || st == null) done.add(key); else e.setValue(left);
            }
            done.forEach(PULSES::remove);
        }
    }

    /** Makes the camp's edge glow for a few seconds. */
    public static void pulse(ServerLevel level, Camp camp, int ticks) {
        PULSES.put(GlobalPos.of(level.dimension(), camp.fire()), ticks);
    }

    /** Standing spots on the rim of the camp: walkable air blocks with ground below and a block outside the camp beside them. */
    private static void drawEdge(ServerLevel level, CampState st) {
        List<BlockPos> edge = new ArrayList<>();
        for (long key : st.area()) {
            BlockPos p = BlockPos.of(key);
            BlockPos below = p.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
            BlockState here = level.getBlockState(p);
            if (!here.getCollisionShape(level, p, CollisionContext.empty()).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!st.area().contains(p.relative(d).asLong())) {
                    edge.add(p);
                    break;
                }
            }
        }
        RandomSource random = level.getRandom();
        int step = Math.max(1, edge.size() / MAX_EDGE_PARTICLES);
        for (int i = random.nextInt(step); i < edge.size(); i += step) {
            BlockPos p = edge.get(i);
            level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.15, p.getZ() + 0.5, 1, 0.1, 0.05, 0.1, 0.0);
        }
    }

    // ---- respawn ----

    /** A tent the player can respawn at. */
    public record Spot(ServerLevel level, BlockPos tent, Camp camp) {}

    /** The player's own tent in a valid camp they belong to, in any dimension. */
    public static Optional<Spot> respawnSpot(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return Optional.empty();
        for (ServerLevel level : server.getAllLevels()) {
            CampData data = CampData.get(level);
            for (Camp camp : data.camps()) {
                CampState st = state(level, camp, true);
                if (!st.valid()) {
                    end(level, camp, st);
                    continue;
                }
                for (BlockPos tent : st.tents()) {
                    TentRecord rec = data.tents().get(tent);
                    if (rec != null && rec.owner().equals(player.getUUID())) return Optional.of(new Spot(level, tent, camp));
                }
            }
        }
        return Optional.empty();
    }
}
