package com.xenos.toolbelt.guide;

import com.xenos.toolbelt.gear.Gear;
import com.xenos.toolbelt.ui.Screen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The Guide menu: a quick reference at the tent. Each chapter is an icon whose hover text lists the key
 * points; the gear list shows every piece with its numbers; one button hands out the full book.
 */
public final class GuideMenu {
    private static final int[] CHAPTER_SLOTS = {10, 11, 12, 14, 15, 16};

    private GuideMenu() {}

    public static void open(ServerPlayer player, Runnable back) {
        Screen screen = new Screen(4, Component.translatable("ui.xenostoolbelt.guide.title"));
        Guide.Chapter[] chapters = Guide.Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            Guide.Chapter c = chapters[i];
            List<Component> lore = new ArrayList<>();
            for (Component line : c.cardLines()) lore.add(line.copy().withStyle(ChatFormatting.GRAY));
            lore.add(Component.translatable("ui.xenostoolbelt.guide.more").withStyle(ChatFormatting.DARK_GRAY));
            screen.set(CHAPTER_SLOTS[i], Screen.icon(c.icon, c.title().copy().withStyle(ChatFormatting.GOLD), lore.toArray(new Component[0])), null);
        }
        screen.set(21, Screen.icon(Items.BUNDLE, Component.translatable("ui.xenostoolbelt.guide.gear"),
                Component.translatable("ui.xenostoolbelt.guide.gear.lore")), p -> gear(p, () -> open(p, back)));
        screen.set(23, Screen.icon(Items.WRITTEN_BOOK, Component.translatable("ui.xenostoolbelt.guide.book"),
                Component.translatable("ui.xenostoolbelt.guide.book.lore")), p -> {
            if (Guide.carriesBook(p)) {
                p.displayClientMessage(Component.translatable("msg.xenostoolbelt.guide.have"), true);
            } else {
                Guide.give(p);
                p.displayClientMessage(Component.translatable("msg.xenostoolbelt.guide.given"), true);
            }
        });
        if (back != null) {
            screen.set(31, Screen.icon(Items.ARROW, Component.translatable("ui.xenostoolbelt.loadout.back")), p -> back.run());
        }
        screen.open(player);
    }

    /** Every piece of gear with its description and numbers. */
    private static void gear(ServerPlayer player, Runnable back) {
        List<Gear> all = Guide.gearInOrder();
        Screen screen = new Screen(6, Component.translatable("ui.xenostoolbelt.guide.gear"));
        for (int i = 0; i < all.size() && i < 45; i++) {
            Gear g = all.get(i);
            List<Component> lore = new ArrayList<>();
            lore.add(g.description().copy().withStyle(ChatFormatting.GRAY));
            for (Component line : Guide.gearFacts(g)) lore.add(line.copy().withStyle(ChatFormatting.DARK_AQUA));
            ItemStack icon = Screen.icon(g.icon(), g.name().copy().withStyle(ChatFormatting.GOLD), lore.toArray(new Component[0]));
            screen.set(i, icon, null);
        }
        screen.set(49, Screen.icon(Items.ARROW, Component.translatable("ui.xenostoolbelt.guide.back")), p -> back.run());
        screen.open(player);
    }
}
