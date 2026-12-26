package com.xenos.toolbelt.ability;

import com.xenos.toolbelt.gear.Gear;
import net.minecraft.server.level.ServerPlayer;

/** What an ability tool does when used. Register one per effect id in {@link Abilities}. */
@FunctionalInterface
public interface AbilityEffect {
    /**
     * Fires the ability. Return false if it could not be used (no valid target, nowhere to land...):
     * then no charge is spent and no cooldown starts.
     */
    boolean use(ServerPlayer player, Gear gear);
}
