package com.xenos.toolbelt.camp;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.ability.Abilities;
import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.gear.GearManager;
import com.xenos.toolbelt.loadout.Loadout;
import com.xenos.toolbelt.loadout.Loadouts;
import com.xenos.toolbelt.loadout.Unlocks;
import com.xenos.toolbelt.passive.PassiveEvents;
import com.xenos.toolbelt.ui.Screen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The loadout screen, opened from a tent. Click gear you own to equip or unequip it; click gear you don't
 * to unlock it. The loadout can only be changed here, so every click first checks the player is still in
 * their camp.
 */
public final class LoadoutMenu {
    private static final int FIRST_SLOT = 9;
    private static final int PER_PAGE = 36;

    private LoadoutMenu() {}

    /** Passives first, then abilities, each by name. */
    private static List<Gear> sorted() {
        List<Gear> all = new ArrayList<>(GearManager.INSTANCE.all());
        all.sort(Comparator.comparing(Gear::isAbility).thenComparing(g -> g.id().getPath()));
        return all;
    }

    public static void open(ServerPlayer player, int page, Runnable back) {
        Loadout loadout = Loadouts.of(player);
        List<Gear> gear = sorted();
        int pages = Math.max(1, (gear.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        final int shown = page;

        Screen screen = new Screen(6, Component.translatable("ui.xenostoolbelt.loadout.title"));
        screen.set(4, Screen.icon(Items.BOOK, Component.translatable("ui.xenostoolbelt.loadout.header"),
                Component.translatable("ui.xenostoolbelt.loadout.header.passives", loadout.passives().size(), Config.PASSIVE_SLOTS.get()),
                Component.translatable("ui.xenostoolbelt.loadout.header.abilities", loadout.abilities().size(), Config.ABILITY_SLOTS.get()),
                Component.translatable("ui.xenostoolbelt.loadout.header.hint")), null);

        for (int i = 0; i < PER_PAGE && shown * PER_PAGE + i < gear.size(); i++) {
            Gear g = gear.get(shown * PER_PAGE + i);
            screen.set(FIRST_SLOT + i, icon(player, loadout, g), p -> click(p, g, shown, back));
        }
        if (shown > 0) screen.set(45, Screen.icon(Items.ARROW, Component.translatable("ui.xenostoolbelt.loadout.prev")), p -> open(p, shown - 1, back));
        if (shown < pages - 1) screen.set(53, Screen.icon(Items.ARROW, Component.translatable("ui.xenostoolbelt.loadout.next")), p -> open(p, shown + 1, back));
        screen.set(49, Screen.icon(Items.BARRIER, Component.translatable("ui.xenostoolbelt.loadout.back")), p -> back.run());
        screen.open(player);
    }

    private static ItemStack icon(ServerPlayer player, Loadout loadout, Gear g) {
        boolean equipped = loadout.isEquipped(g.id());
        boolean owned = loadout.owns(g.id());
        ChatFormatting colour = equipped ? ChatFormatting.GREEN : owned ? ChatFormatting.WHITE : ChatFormatting.GRAY;

        List<Component> lore = new ArrayList<>();
        lore.add(g.description().copy().withStyle(ChatFormatting.GRAY));
        if (g.isAbility()) {
            lore.add(Component.translatable("ui.xenostoolbelt.loadout.ability", g.charges(), g.cooldownSeconds()).withStyle(ChatFormatting.AQUA));
        } else {
            lore.add(Component.translatable("ui.xenostoolbelt.loadout.passive").withStyle(ChatFormatting.AQUA));
        }
        boolean works = g.isAbility() ? Abilities.isImplemented(g.effect()) : PassiveEvents.IMPLEMENTED.contains(g.effect());
        if (!works) lore.add(Component.translatable("ui.xenostoolbelt.loadout.no_effect").withStyle(ChatFormatting.DARK_GRAY));

        if (equipped) {
            lore.add(Component.translatable("ui.xenostoolbelt.loadout.click_unequip").withStyle(ChatFormatting.GREEN));
        } else if (owned) {
            lore.add(Component.translatable("ui.xenostoolbelt.loadout.click_equip").withStyle(ChatFormatting.YELLOW));
        } else {
            lore.add(Component.translatable("ui.xenostoolbelt.loadout.locked").withStyle(ChatFormatting.RED));
            for (Component line : Unlocks.describe(Unlocks.price(player, g))) lore.add(Component.literal("  ").append(line).withStyle(ChatFormatting.GOLD));
            lore.add(Component.translatable("ui.xenostoolbelt.loadout.click_unlock").withStyle(ChatFormatting.YELLOW));
        }
        ItemStack stack = Screen.icon(g.icon(), g.name().copy().withStyle(colour), lore.toArray(new Component[0]));
        if (equipped) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    private static void click(ServerPlayer player, Gear g, int page, Runnable back) {
        if (!Camps.canUseCamp(player)) {
            player.closeContainer();
            player.displayClientMessage(Component.translatable("msg.xenostoolbelt.loadout.not_in_camp"), true);
            return;
        }
        Loadout loadout = Loadouts.of(player);
        if (loadout.isEquipped(g.id())) {
            loadout.unequip(g.id());
        } else if (loadout.owns(g.id())) {
            Loadout.EquipResult result = loadout.equip(g);
            // With a single ability slot, picking another ability swaps it in.
            if (result == Loadout.EquipResult.SLOTS_FULL && g.isAbility() && Config.ABILITY_SLOTS.get() == 1) {
                loadout.unequip(loadout.abilities().get(0));
                result = loadout.equip(g);
            }
            if (result == Loadout.EquipResult.SLOTS_FULL) {
                player.displayClientMessage(Component.translatable("msg.xenostoolbelt.slots_full", g.name()), true);
            }
        } else {
            confirmUnlock(player, g, page, back);
            return;
        }
        open(player, page, back);
    }

    private static void confirmUnlock(ServerPlayer player, Gear g, int page, Runnable back) {
        Unlocks.Price price = Unlocks.price(player, g);
        boolean can = Unlocks.canAfford(player, price);
        List<Component> cost = new ArrayList<>();
        for (Component line : Unlocks.describe(price)) cost.add(Component.literal("  ").append(line).withStyle(ChatFormatting.GOLD));
        if (cost.isEmpty()) cost.add(Component.translatable("ui.xenostoolbelt.loadout.free").withStyle(ChatFormatting.GREEN));

        List<Component> yes = new ArrayList<>(cost);
        yes.add(can ? Component.translatable("ui.xenostoolbelt.loadout.confirm.can").withStyle(ChatFormatting.YELLOW)
                : Component.translatable("ui.xenostoolbelt.loadout.confirm.cannot").withStyle(ChatFormatting.RED));

        new Screen(3, Component.translatable("ui.xenostoolbelt.loadout.confirm.title", g.name()))
                .set(13, Screen.icon(g.icon(), g.name(), g.description()), null)
                .set(11, Screen.icon(can ? Items.EMERALD : Items.GRAY_DYE, Component.translatable("ui.xenostoolbelt.loadout.confirm.yes"),
                        yes.toArray(new Component[0])), p -> {
                    if (!Camps.canUseCamp(p)) {
                        p.closeContainer();
                        p.displayClientMessage(Component.translatable("msg.xenostoolbelt.loadout.not_in_camp"), true);
                        return;
                    }
                    Unlocks.Price fresh = Unlocks.price(p, g); // the price may have changed since the menu was drawn
                    if (Unlocks.pay(p, fresh)) {
                        Loadouts.of(p).grant(g.id());
                        p.displayClientMessage(Component.translatable("msg.xenostoolbelt.loadout.unlocked", g.name()), true);
                    } else {
                        p.displayClientMessage(Component.translatable("msg.xenostoolbelt.loadout.cannot_afford", g.name()), true);
                    }
                    open(p, page, back);
                })
                .set(15, Screen.icon(Items.RED_DYE, Component.translatable("ui.xenostoolbelt.loadout.confirm.no")), p -> open(p, page, back))
                .open(player);
    }
}
