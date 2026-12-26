package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.loadout.Loadouts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = XenosToolbelt.MODID)
public final class CampEvents {
    private CampEvents() {}

    /** Sneak + empty hand on a campfire: start making camp (or look at the camp that is there). */
    @SubscribeEvent
    public static void onUseCampfire(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        var player = event.getEntity();
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return;
        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof CampfireBlock)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel() instanceof ServerLevel level && player instanceof ServerPlayer sp) {
            MakingCamp.start(sp, level, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MakingCamp.tick(player);
        // Count down the lock-out once a second, so it is clear when the camp can be used again.
        long left = Loadouts.of(player).campLockUntil() - player.level().getGameTime();
        if (left > 0 && left % 20 == 0 && player.isAlive()) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.camp.locked", left / 20), true);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            CampManager.tick(level);
            SafeZone.tick(level);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Tasks.tick();
    }

    /** After dying: a moment later, offer the way back to camp. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player)) return;
        Tasks.later(10, () -> CampRespawn.offer(player));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MakingCamp.cancel(event.getEntity().getUUID());
        com.xenos.toolbelt.passive.PassiveEvents.forget(event.getEntity().getUUID());
    }

    /** The static caches belong to one running world; drop them when it stops (single-player keeps the JVM). */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CampManager.clear();
        MakingCamp.clear();
        Tasks.clear();
        SafeZone.clear();
        com.xenos.toolbelt.passive.PassiveEvents.clear();
    }
}
