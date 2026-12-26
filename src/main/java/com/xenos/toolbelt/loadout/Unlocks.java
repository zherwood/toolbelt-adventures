package com.xenos.toolbelt.loadout;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.gear.Unlock;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/** Paying for gear: some currency, some materials, or both, taken from the player's inventory. */
public final class Unlocks {
    /**
     * Price modifiers: each returns a multiplier for the currency part (0.8 = 20% off). A pack can add one,
     * for example for a profession. Materials are never discounted.
     */
    private static final List<ToDoubleFunction<ServerPlayer>> DISCOUNTS = new ArrayList<>();

    private Unlocks() {}

    public static void addDiscount(ToDoubleFunction<ServerPlayer> discount) { DISCOUNTS.add(discount); }

    public record Price(int currency, List<Unlock.Cost> items) {}

    public static Price price(ServerPlayer player, Gear gear) {
        double factor = 1.0;
        for (ToDoubleFunction<ServerPlayer> d : DISCOUNTS) factor *= d.applyAsDouble(player);
        int currency = (int) Math.ceil(gear.unlock().currency() * Math.max(0.0, factor));
        return new Price(currency, gear.unlock().items());
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().clearOrCountMatchingItems(s -> s.is(item), 0, new SimpleContainer(0));
    }

    public static boolean canAfford(ServerPlayer player, Price price) {
        if (price.currency() > 0 && count(player, Config.currencyItem()) < price.currency()) return false;
        for (Unlock.Cost c : price.items()) if (count(player, c.item()) < c.count()) return false;
        return true;
    }

    /** Takes the price from the inventory. Returns false (and takes nothing) if the player can't pay. */
    public static boolean pay(ServerPlayer player, Price price) {
        if (!canAfford(player, price)) return false;
        if (price.currency() > 0) take(player, Config.currencyItem(), price.currency());
        for (Unlock.Cost c : price.items()) take(player, c.item(), c.count());
        return true;
    }

    private static void take(ServerPlayer player, Item item, int n) {
        player.getInventory().clearOrCountMatchingItems(s -> s.is(item), n, new SimpleContainer(0));
    }

    /** "24 x Emerald", "6 x Iron Ingot" ... one line per part of the price, for menu text. */
    public static List<Component> describe(Price price) {
        List<Component> lines = new ArrayList<>();
        if (price.currency() > 0) lines.add(line(price.currency(), Config.currencyItem()));
        for (Unlock.Cost c : price.items()) lines.add(line(c.count(), c.item()));
        return lines;
    }

    private static Component line(int n, Item item) {
        return Component.literal(n + " x ").append(item.getDescription());
    }
}
