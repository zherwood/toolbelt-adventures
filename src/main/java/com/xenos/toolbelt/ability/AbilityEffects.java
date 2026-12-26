package com.xenos.toolbelt.ability;

import com.xenos.toolbelt.gear.Gear;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The ability tools that work so far. Each is registered under the effect id of its gear file. */
public final class AbilityEffects {
    /** Bandages heal this much (6 = three hearts). */
    private static final float BANDAGE_HEAL = 6.0F;
    /** A thrown knife does this much damage (6 = three hearts). */
    private static final float KNIFE_DAMAGE = 6.0F;

    private AbilityEffects() {}

    public static void registerAll() {
        Abilities.register("bandages", AbilityEffects::bandages);
        Abilities.register("throwing_knives", AbilityEffects::knife);
        Abilities.register("grappling_hook", AbilityEffects::grapple);
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    // ---- bandages ----

    private static boolean bandages(ServerPlayer player, Gear gear) {
        if (player.getHealth() >= player.getMaxHealth()) {
            say(player, "msg.xenostoolbelt.ability.not_hurt");
            return false;
        }
        player.heal(BANDAGE_HEAL);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + 1.0, player.getZ(), 6, 0.3, 0.4, 0.3, 0.0);
        return true;
    }

    // ---- throwing knives: the first living thing in your line of sight, up to the gear's range ----

    private static boolean knife(ServerPlayer player, Gear gear) {
        ServerLevel level = (ServerLevel) player.level();
        double range = Math.max(4, gear.range());
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        // Walls stop a knife.
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, from, end,
                new AABB(from, end).inflate(1.0), e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(player));
        if (hit == null) {
            say(player, "msg.xenostoolbelt.ability.no_target");
            return false;
        }
        Entity target = hit.getEntity();
        trail(level, from.add(0, -0.2, 0), hit.getLocation(), ParticleTypes.CRIT);
        target.hurt(level.damageSources().playerAttack(player), KNIFE_DAMAGE);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.8F, 1.6F);
        return true;
    }

    // ---- grappling hook: pulls you toward the block you are looking at ----

    private static boolean grapple(ServerPlayer player, Gear gear) {
        ServerLevel level = (ServerLevel) player.level();
        double range = Math.max(4, gear.range());
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            say(player, "msg.xenostoolbelt.ability.nothing_to_hook");
            return false;
        }
        // Aim a little off the block face, and a little up if it is a wall, so you land on a ledge rather than in it.
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        Vec3 target = hit.getLocation().add(normal.scale(0.7));
        if (hit.getDirection().getAxis().isHorizontal()) target = target.add(0, 0.4, 0);

        Vec3 delta = target.subtract(player.position());
        // In the air a player's horizontal speed decays by about 9% a tick, so v / 0.09 is how far one push carries.
        // Gravity pulls you down over the flight, so lift is added to meet the target height.
        double flight = 11.0;
        Vec3 velocity = new Vec3(delta.x / flight, delta.y / flight + 0.04 * flight, delta.z / flight);
        double max = 3.0;
        if (velocity.length() > max) velocity = velocity.scale(max / velocity.length());

        player.setDeltaMovement(velocity);
        player.hurtMarked = true; // tells the client about the new velocity
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, false));
        trail(level, from.add(0, -0.3, 0), hit.getLocation(), ParticleTypes.ELECTRIC_SPARK);
        level.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    /** A line of particles between two points, one every half block. */
    private static void trail(ServerLevel level, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions particle) {
        Vec3 d = b.subtract(a);
        int steps = Math.max(1, (int) (d.length() * 2));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.add(d.scale((double) i / steps));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}
