package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Making camp: sneak-use a lit campfire and stay still. A progress bar fills on the action bar; if you
 * move, or the fire goes out, it stops. When it fills the camp is checked and made.
 */
public final class MakingCamp {
    private record Making(ResourceKey<Level> dimension, BlockPos fire, Vec3 start, long begun) {}

    private static final Map<UUID, Making> ACTIVE = new HashMap<>();
    /** How far you may drift while making camp, in blocks. */
    private static final double DRIFT_SQ = 0.6 * 0.6;

    private MakingCamp() {}

    public static void clear() { ACTIVE.clear(); }

    public static void cancel(UUID player) { ACTIVE.remove(player); }

    /** Sneak-use on a campfire. */
    public static void start(ServerPlayer player, ServerLevel level, BlockPos fire) {
        Optional<CampManager.Located> existing = CampManager.campCovering(level, fire);
        if (existing.isPresent()) {
            Camp camp = existing.get().camp();
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.already", camp.ownerName()), true);
            CampManager.pulse(level, camp, 60);
            return;
        }
        Component problem = check(level, fire, player);
        if (problem != null) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.cannot", problem), false);
            return;
        }
        ACTIVE.put(player.getUUID(), new Making(level.dimension(), fire.immutable(), player.position(), level.getGameTime()));
        player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.start", Config.MAKE_CAMP_SECONDS.get()), true);
    }

    /** Why a camp can't be made here, or null if it can. */
    private static Component check(ServerLevel level, BlockPos fire, ServerPlayer player) {
        if (CampManager.tooClose(level, fire)) {
            return Component.translatable("msg.xenostoolbelt.camp.problem.too_close", Config.CAMP_SPACING.get());
        }
        CampState st = CampEval.evaluate(level, fire, player.getUUID(), player.getGameProfile().getName());
        return st.valid() ? null : CampManager.problemText(st);
    }

    /** Runs every tick for every player; does nothing unless they are making camp. */
    public static void tick(ServerPlayer player) {
        Making m = ACTIVE.get(player.getUUID());
        if (m == null) return;
        ServerLevel level = player.serverLevel();
        long elapsed = level.getGameTime() - m.begun();
        long total = Config.MAKE_CAMP_SECONDS.get() * 20L;

        if (!player.isAlive() || level.dimension() != m.dimension()
                || player.position().distanceToSqr(m.start()) > DRIFT_SQ) {
            ACTIVE.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.cancelled"), true);
            return;
        }
        if (elapsed % 10 == 0) {
            // The fire may have gone out, or a piece been removed: say what is wrong and stop.
            CampState st = CampEval.evaluate(level, m.fire(), player.getUUID(), player.getGameProfile().getName());
            if (!st.valid()) {
                ACTIVE.remove(player.getUUID());
                player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.cannot", CampManager.problemText(st)), false);
                return;
            }
        }
        if (elapsed >= total) {
            ACTIVE.remove(player.getUUID());
            finish(player, level, m.fire());
            return;
        }
        if (elapsed % 5 == 0) {
            int filled = (int) (10 * elapsed / total);
            String bar = "[" + "=".repeat(filled) + "-".repeat(10 - filled) + "]";
            long secondsLeft = (total - elapsed + 19) / 20;
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.progress", bar, secondsLeft), true);
        }
    }

    private static void finish(ServerPlayer player, ServerLevel level, BlockPos fire) {
        Component problem = check(level, fire, player);
        if (problem != null) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.cannot", problem), false);
            return;
        }
        Camp camp = CampManager.create(level, fire, player);
        CampState st = CampManager.state(level, camp, true);
        player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.made", st.area().size(), st.tents().size()), false);
        level.playSound(null, fire, SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.BLOCKS, 1.0F, 0.8F);
        CampManager.pulse(level, camp, 80);
    }
}
