package com.xenos.toolbelt.loadout;

import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.gear.GearManager;
import com.xenos.toolbelt.gear.Gear;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public final class Loadouts {
    private Loadouts() {}

    public static Loadout of(Player player) {
        return player.getData(XenosToolbelt.LOADOUT.get());
    }

    /** Does the player have a passive with this effect id equipped? */
    public static boolean hasPassive(Player player, String effect) {
        Loadout loadout = of(player);
        if (loadout.passives().isEmpty()) return false;
        for (ResourceLocation id : loadout.passives()) {
            Gear g = GearManager.INSTANCE.get(id);
            if (g != null && g.effect().equals(effect)) return true;
        }
        return false;
    }

    /** Hands out any starter gear the player has not been given yet. */
    public static void giveStarters(Player player) {
        of(player).grantStarters(GearManager.INSTANCE.all());
    }
}
