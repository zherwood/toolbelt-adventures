package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.XenosToolbelt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = XenosToolbelt.MODID)
public final class SafeZoneEvents {
    private SafeZoneEvents() {}

    /** Hostile mobs can't pick a protected player as a target. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                && SafeZone.affects(event.getEntity()) && SafeZone.isProtected(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        var attacker = event.getSource().getEntity();

        // A protected player is not hurt by hostile mobs (their arrows and explosions count as theirs).
        if (victim instanceof ServerPlayer player && attacker != null && SafeZone.affects(attacker)
                && SafeZone.isProtected(player)) {
            event.setCanceled(true);
            return;
        }
        // Hitting a hostile mob from inside a camp drops your protection for a while.
        if (attacker instanceof ServerPlayer player && victim instanceof Enemy) {
            SafeZone.attackedMob(player);
        }
    }
}
