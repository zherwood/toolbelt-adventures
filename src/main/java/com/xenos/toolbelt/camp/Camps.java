package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.loadout.Loadouts;
import com.xenos.toolbelt.ui.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.util.Optional;

/** What happens when a player uses a tent. */
public final class Camps {
    private Camps() {}

    public static void useTent(ServerPlayer player, ServerLevel level, BlockPos tent) {
        Optional<CampManager.Located> found = CampManager.campCovering(level, tent);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.tent.no_camp"), true);
            return;
        }
        CampManager.Located camp = found.get();
        // Only tents that count (in the area, party-owned, within the limit) belong to the camp.
        if (!camp.state().tents().contains(tent)) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.tent.not_counted"), true);
            return;
        }
        Camp c = camp.camp();
        if (!Parties.sameParty(level.getServer(), c.owner(), c.ownerName(), player.getUUID(), player.getGameProfile().getName())) {
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.tent.not_member", c.ownerName()), true);
            return;
        }
        openMenu(player, level, camp, tent);
    }

    /** Is this player standing in a valid camp that is theirs or their party's? Gear can only be changed there. */
    public static boolean canUseCamp(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        return CampManager.campCovering(level, player.blockPosition()).filter(c -> Parties.sameParty(
                level.getServer(), c.camp().owner(), c.camp().ownerName(), player.getUUID(), player.getGameProfile().getName())).isPresent();
    }

    private static void openMenu(ServerPlayer player, ServerLevel level, CampManager.Located camp, BlockPos tent) {
        CampState st = camp.state();
        Screen screen = new Screen(3, Component.translatable("ui.xenostoolbelt.tent.title"));
        screen.set(10, Screen.icon(Items.CAMPFIRE, Component.translatable("ui.xenostoolbelt.tent.rest"),
                Component.translatable("ui.xenostoolbelt.tent.rest.lore")), p -> {
            Loadouts.of(p).refillCharges();
            p.closeContainer();
            p.displayClientMessage(Component.translatable("msg.xenostoolbelt.refilled"), true);
        });
        screen.set(12, Screen.icon(Items.CHEST, Component.translatable("ui.xenostoolbelt.tent.loadout"),
                Component.translatable("ui.xenostoolbelt.tent.loadout.lore")),
                p -> LoadoutMenu.open(p, 0, () -> useTent(p, level, tent)));
        screen.set(14, Screen.icon(Items.WRITABLE_BOOK, Component.translatable("ui.xenostoolbelt.tent.info"),
                Component.translatable("ui.xenostoolbelt.tent.info.owner", camp.camp().ownerName()),
                Component.translatable("ui.xenostoolbelt.tent.info.size", st.area().size()),
                Component.translatable("ui.xenostoolbelt.tent.info.pieces", st.pieces()),
                Component.translatable("ui.xenostoolbelt.tent.info.tents", st.tents().size())), null);
        screen.set(16, Screen.icon(Items.LANTERN, Component.translatable("ui.xenostoolbelt.tent.show"),
                Component.translatable("ui.xenostoolbelt.tent.show.lore")), p -> {
            p.closeContainer();
            CampManager.pulse(level, camp.camp(), 100);
        });
        screen.set(22, Screen.icon(Items.BOOK, Component.translatable("ui.xenostoolbelt.tent.guide"),
                Component.translatable("ui.xenostoolbelt.tent.guide.lore")),
                p -> com.xenos.toolbelt.guide.GuideMenu.open(p, () -> useTent(p, level, tent)));
        screen.open(player);
        CampManager.pulse(level, camp.camp(), 60);
    }
}
