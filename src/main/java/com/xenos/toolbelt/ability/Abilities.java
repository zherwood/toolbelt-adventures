package com.xenos.toolbelt.ability;

import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.gear.GearManager;
import com.xenos.toolbelt.loadout.Loadout;
import com.xenos.toolbelt.loadout.Loadouts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/**
 * Using the equipped ability: the one place that checks charges and cooldown. The ability key and the
 * /ability command both come here.
 */
public final class Abilities {
    private static final Map<String, AbilityEffect> EFFECTS = new HashMap<>();

    private Abilities() {}

    public static void register(String effectId, AbilityEffect effect) { EFFECTS.put(effectId, effect); }

    public static boolean isImplemented(String effectId) { return EFFECTS.containsKey(effectId); }

    public static void use(ServerPlayer player) {
        Loadout loadout = Loadouts.of(player);
        Gear gear = GearManager.INSTANCE.get(loadout.activeAbility());
        if (gear == null) {
            say(player, Component.translatable("msg.xenostoolbelt.no_ability"));
            return;
        }
        if (loadout.chargesLeft(gear) <= 0) {
            say(player, Component.translatable("msg.xenostoolbelt.no_charges", gear.name()));
            return;
        }
        long wait = loadout.readyAt(gear) - player.level().getGameTime();
        if (wait > 0) {
            say(player, Component.translatable("msg.xenostoolbelt.cooling", gear.name(), (wait + 19) / 20));
            return;
        }
        AbilityEffect effect = EFFECTS.get(gear.effect());
        if (effect == null) {
            say(player, Component.translatable("msg.xenostoolbelt.not_implemented", gear.name()));
            return;
        }
        if (!effect.use(player, gear)) return;
        loadout.spendCharge(gear);
        loadout.startCooldown(gear, player.level().getGameTime());
        say(player, Component.translatable("msg.xenostoolbelt.used", gear.name(), loadout.chargesLeft(gear)));
    }

    private static void say(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
