package com.xenos.toolbelt.guide;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.XenosToolbelt;
import com.xenos.toolbelt.ability.Abilities;
import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.gear.GearManager;
import com.xenos.toolbelt.loadout.Unlocks;
import com.xenos.toolbelt.passive.PassiveEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The player guide. The words live in the language file; this class only chooses which ones to show and
 * fills in the numbers from the config and the gear files, so changing a value changes the guide.
 * Used for the written book and the Guide menu at the tent.
 */
public final class Guide {
    private Guide() {}

    /** A chapter of the guide: an id, how many book pages it has, and how many short lines its menu card has. */
    public enum Chapter {
        CAMP("camp", Items.CAMPFIRE, 3, 3),
        TENT("tent", Items.WHITE_WOOL, 2, 2),
        LOADOUT("loadout", Items.CHEST, 2, 3),
        ABILITIES("abilities", Items.ARROW, 2, 2),
        SAFE("safe", Items.SHIELD, 3, 3),
        RESPAWN("respawn", Items.RED_BED, 2, 2);

        public final String id;
        public final net.minecraft.world.item.Item icon;
        final int pages;
        final int card;

        Chapter(String id, net.minecraft.world.item.Item icon, int pages, int card) {
            this.id = id;
            this.icon = icon;
            this.pages = pages;
            this.card = card;
        }

        public Component title() { return Component.translatable("guide." + XenosToolbelt.MODID + "." + id + ".title"); }

        /** The short lines shown when hovering the chapter in the Guide menu. */
        public List<Component> cardLines() {
            List<Component> out = new ArrayList<>();
            for (int n = 1; n <= card; n++) out.add(Component.translatable("guide." + XenosToolbelt.MODID + "." + id + ".card." + n, args(this, n, true)));
            return out;
        }
    }

    private static String key(Chapter c, String tail) {
        // The camp chapter's last page differs when the Nether and End are allowed.
        if (c == Chapter.CAMP && tail.equals("page.3") && Config.OTHER_DIMENSIONS.get()) tail = "page.3.other";
        return "guide." + XenosToolbelt.MODID + "." + c.id + "." + tail;
    }

    /** The numbers that go into a chapter's text. Same order as the %s in the language file. */
    private static Object[] args(Chapter c, int n, boolean card) {
        Object currency = Config.currencyItem().getDescription();
        Object abilityKey = Component.keybind("key." + XenosToolbelt.MODID + ".ability");
        return switch (c) {
            case CAMP -> card
                    ? (n == 1 ? new Object[]{Config.EXTRA_PIECES.get()} : n == 2 ? new Object[]{Config.MAKE_CAMP_SECONDS.get()} : new Object[]{Config.CAMP_SPACING.get()})
                    : (n == 1 ? new Object[]{Config.EXTRA_PIECES.get()} : n == 2 ? new Object[]{Config.MAKE_CAMP_SECONDS.get(), Config.CAMP_SPACING.get()} : new Object[]{});
            case TENT -> card ? new Object[]{} : (n == 1 ? new Object[]{Config.TENTS_PER_CAMP.get()} : new Object[]{});
            case LOADOUT -> card
                    ? (n == 1 ? new Object[]{Config.ABILITY_SLOTS.get(), Config.PASSIVE_SLOTS.get()} : n == 3 ? new Object[]{currency} : new Object[]{})
                    : (n == 1 ? new Object[]{Config.ABILITY_SLOTS.get(), Config.PASSIVE_SLOTS.get()} : new Object[]{currency});
            case ABILITIES -> n == 1 ? new Object[]{abilityKey} : new Object[]{};
            case SAFE -> card ? (n == 3 ? new Object[]{Config.PROTECTION_DROP_SECONDS.get()} : new Object[]{})
                    : (n == 2 ? new Object[]{Config.PROTECTION_DROP_SECONDS.get()} : new Object[]{});
            case RESPAWN -> n == 2 ? new Object[]{Config.LOCKOUT_SECONDS.get()} : new Object[]{};
        };
    }

    /** Gear in guide order: passives then ability tools, by name. */
    public static List<Gear> gearInOrder() {
        List<Gear> list = new ArrayList<>(GearManager.INSTANCE.all());
        list.sort(Comparator.comparing(Gear::isAbility).thenComparing(g -> g.id().getPath()));
        return list;
    }

    public static boolean works(Gear g) {
        return g.isAbility() ? Abilities.isImplemented(g.effect()) : PassiveEvents.IMPLEMENTED.contains(g.effect());
    }

    /** What the data says about a piece of gear, one line each: kind, range, cost, and whether it is finished. */
    public static List<Component> gearFacts(Gear g) {
        List<Component> out = new ArrayList<>();
        out.add(g.isAbility()
                ? Component.translatable("ui.xenostoolbelt.loadout.ability", g.charges(), g.cooldownSeconds())
                : Component.translatable("ui.xenostoolbelt.loadout.passive"));
        if (g.range() > 0) out.add(Component.translatable("guide.xenostoolbelt.gear.range", g.range()));
        if (g.starter() || g.unlock().isFree()) {
            out.add(Component.translatable(g.starter() ? "guide.xenostoolbelt.gear.starter" : "ui.xenostoolbelt.loadout.free"));
        } else {
            out.add(Component.translatable("guide.xenostoolbelt.gear.cost"));
            out.addAll(Unlocks.describe(new Unlocks.Price(g.unlock().currency(), g.unlock().items())));
        }
        if (!works(g)) out.add(Component.translatable("ui.xenostoolbelt.loadout.no_effect"));
        return out;
    }

    // ---- the book ----

    private static Filterable<Component> page(Component c) { return Filterable.passThrough(c); }

    public static ItemStack book() {
        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(page(Component.translatable("guide.xenostoolbelt.cover")));
        MutableComponent contents = Component.translatable("guide.xenostoolbelt.contents.title").withStyle(ChatFormatting.BOLD).append("\n\n");
        for (Chapter c : Chapter.values()) contents.append(c.title()).append("\n");
        contents.append(Component.translatable("guide.xenostoolbelt.gear.title")).append("\n");
        pages.add(page(contents));

        for (Chapter c : Chapter.values()) {
            for (int n = 1; n <= c.pages; n++) {
                MutableComponent text = n == 1 ? c.title().copy().withStyle(ChatFormatting.BOLD).append("\n\n") : Component.empty();
                text.append(Component.translatable(key(c, "page." + n), args(c, n, false)));
                pages.add(page(text));
            }
        }
        pages.add(page(Component.translatable("guide.xenostoolbelt.gear.title").withStyle(ChatFormatting.BOLD)
                .append("\n\n").append(Component.translatable("guide.xenostoolbelt.gear.intro"))));
        for (Gear g : gearInOrder()) {
            MutableComponent text = g.name().copy().withStyle(ChatFormatting.BOLD).append("\n\n").append(g.description());
            for (Component line : gearFacts(g)) text.append("\n").append(line);
            pages.add(page(text));
        }

        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("Xenos Toolbelt Guide"), "Xenos Toolbelt", 0, pages, true));
        return stack;
    }

    /** Puts a copy of the book in the player's inventory, or at their feet if it is full. */
    public static void give(ServerPlayer player) {
        ItemStack book = book();
        if (!player.getInventory().add(book)) {
            ItemEntity drop = player.drop(book, false);
            if (drop != null) drop.setNoPickUpDelay();
        }
    }

    /** Does the player already carry the guide? (Any written book titled as ours.) */
    public static boolean carriesBook(ServerPlayer player) {
        for (ItemStack s : player.getInventory().items) {
            WrittenBookContent content = s.get(DataComponents.WRITTEN_BOOK_CONTENT);
            if (content != null && content.title().raw().equals("Xenos Toolbelt Guide")) return true;
        }
        return false;
    }
}
