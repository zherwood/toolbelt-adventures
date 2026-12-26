package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.ModTags;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The camp's safe zone. Mob-safe, not invincible: hostile mobs are pushed out of the firelight and lose
 * interest in the people inside, and what mobs do to them is cancelled. Falls, lava, drowning and other
 * players still hurt. It covers the camp's owner and party. Attacking a mob from inside drops your
 * protection for a few seconds.
 */
public final class SafeZone {
    /** Players who attacked a mob: game time at which their protection returns. */
    private static final Map<UUID, Long> EXPOSED = new HashMap<>();
    private static final int NUDGE_INTERVAL = 5;
    private static final double NUDGE_SPEED = 0.35;

    private SafeZone() {}

    public static void clear() { EXPOSED.clear(); }

    /** A hostile mob the safe zone applies to: anything that counts as an enemy, except bosses and the exempt tag. */
    public static boolean affects(Entity mob) {
        return mob instanceof Enemy && !mob.getType().is(Tags.EntityTypes.BOSSES) && !mob.getType().is(ModTags.CAMP_EXEMPT);
    }

    /** The valid camp this player is standing in and belongs to, if any. */
    private static Optional<CampManager.Located> camp(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return Optional.empty();
        return CampManager.campCovering(level, player.blockPosition()).filter(c -> Parties.sameParty(
                level.getServer(), c.camp().owner(), c.camp().ownerName(), player.getUUID(), player.getGameProfile().getName()));
    }

    /** Is this player in their camp's safe zone right now? */
    public static boolean isProtected(ServerPlayer player) {
        Long until = EXPOSED.get(player.getUUID());
        if (until != null) {
            if (until > player.level().getGameTime()) return false;
            EXPOSED.remove(player.getUUID());
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.safe.back"), true);
        }
        return camp(player).isPresent();
    }

    /** The player hit a mob: if they were protected, they are not for a while. */
    public static void attackedMob(ServerPlayer player) {
        int seconds = Config.PROTECTION_DROP_SECONDS.get();
        if (seconds <= 0 || EXPOSED.containsKey(player.getUUID()) || camp(player).isEmpty()) return;
        EXPOSED.put(player.getUUID(), player.level().getGameTime() + seconds * 20L);
        player.displayClientMessage(Component.translatable("msg.xenostoolbelt.safe.dropped", seconds), true);
    }

    /** Every few ticks: push hostile mobs out of each camp that has someone nearby, and make them forget protected players. */
    public static void tick(ServerLevel level) {
        if (level.getGameTime() % NUDGE_INTERVAL != 0) return;
        for (Camp camp : CampData.get(level).camps()) {
            Vec3 fire = Vec3.atCenterOf(camp.fire());
            if (level.getNearestPlayer(fire.x, fire.y, fire.z, 48, false) == null) continue;
            CampState st = CampManager.state(level, camp, false);
            if (!st.valid()) continue;
            AABB box = new AABB(camp.fire()).inflate(16);
            List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box, m -> affects(m) && st.covers(m.blockPosition()));
            for (Mob mob : mobs) {
                if (mob.getTarget() instanceof ServerPlayer target && isProtected(target)) mob.setTarget(null);
                Vec3 away = mob.position().subtract(fire);
                Vec3 flat = new Vec3(away.x, 0, away.z);
                if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(level.random.nextDouble() - 0.5, 0, level.random.nextDouble() - 0.5);
                Vec3 push = flat.normalize().scale(NUDGE_SPEED);
                mob.getNavigation().stop();
                mob.setDeltaMovement(mob.getDeltaMovement().add(push.x, 0.1, push.z));
                mob.hasImpulse = true;
            }
        }
    }
}
