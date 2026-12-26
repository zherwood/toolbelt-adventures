package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.loadout.Loadouts;
import com.xenos.toolbelt.ui.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The respawn rule. You respawn at your bed as usual; a prompt then offers to take you to your tent.
 * After a camp respawn there is a lock-out: dying again inside it means no offer, so you land at your
 * normal spawn. The bed is never touched.
 */
public final class CampRespawn {
    private CampRespawn() {}

    /** Called a moment after the player respawns. */
    public static void offer(ServerPlayer player) {
        if (player.hasDisconnected() || !player.isAlive()) return;
        long now = player.level().getGameTime();
        long lock = Loadouts.of(player).campLockUntil();
        if (lock > now) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.locked", (lock - now + 19) / 20), true);
            return;
        }
        Optional<CampManager.Spot> spot = CampManager.respawnSpot(player);
        if (spot.isEmpty()) return;

        new Screen(3, Component.translatable("ui.xenostoolbelt.respawn.title"))
                .set(11, Screen.icon(Items.CAMPFIRE, Component.translatable("ui.xenostoolbelt.respawn.yes"),
                        Component.translatable("ui.xenostoolbelt.respawn.yes.lore", Config.LOCKOUT_SECONDS.get())), p -> {
                    p.closeContainer();
                    go(p);
                })
                .set(15, Screen.icon(Items.RED_BED, Component.translatable("ui.xenostoolbelt.respawn.no")), ServerPlayer::closeContainer)
                .open(player);
    }

    /** Takes the player to their tent, if it is still a valid camp and they are not locked out. */
    private static void go(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (Loadouts.of(player).campLockUntil() > now) return;
        Optional<CampManager.Spot> found = CampManager.respawnSpot(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.gone"), true);
            return;
        }
        CampManager.Spot spot = found.get();
        BlockPos at = standingSpotNear(spot.level(), spot.tent());
        player.teleportTo(spot.level(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        Loadouts.of(player).lockCamp(now + Config.LOCKOUT_SECONDS.get() * 20L);
        CampManager.pulse(spot.level(), spot.camp(), 60);
    }

    /** A free spot beside the tent: its open ends first, then the sides, then above it. */
    static BlockPos standingSpotNear(ServerLevel level, BlockPos tent) {
        List<BlockPos> candidates = new ArrayList<>();
        Direction.Axis axis = level.getBlockState(tent).getOptionalValue(com.xenos.toolbelt.block.TentBlock.AXIS).orElse(Direction.Axis.Z);
        for (Direction d : Direction.Plane.HORIZONTAL) if (d.getAxis() == axis) candidates.add(tent.relative(d));
        for (Direction d : Direction.Plane.HORIZONTAL) if (d.getAxis() != axis) candidates.add(tent.relative(d));
        for (BlockPos c : candidates) {
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos p = c.above(dy);
                if (isStandable(level, p)) return p;
            }
        }
        return tent.above();
    }

    private static boolean isStandable(ServerLevel level, BlockPos p) {
        BlockState feet = level.getBlockState(p);
        BlockState head = level.getBlockState(p.above());
        BlockPos below = p.below();
        return feet.getCollisionShape(level, p, CollisionContext.empty()).isEmpty() && feet.getFluidState().isEmpty()
                && head.getCollisionShape(level, p.above(), CollisionContext.empty()).isEmpty()
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }
}
