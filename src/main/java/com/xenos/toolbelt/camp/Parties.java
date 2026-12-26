package com.xenos.toolbelt.camp;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.UUID;

/**
 * Who counts as being in someone's party. By default: the same vanilla scoreboard team
 * (/team add, /team join), which works offline too because teams are keyed by player name.
 * A pack with its own party system can replace this one method.
 */
public final class Parties {
    private Parties() {}

    public static boolean sameParty(MinecraftServer server, UUID aId, String aName, UUID bId, String bName) {
        if (aId.equals(bId)) return true;
        Scoreboard board = server.getScoreboard();
        PlayerTeam a = board.getPlayersTeam(aName);
        return a != null && a == board.getPlayersTeam(bName);
    }
}
