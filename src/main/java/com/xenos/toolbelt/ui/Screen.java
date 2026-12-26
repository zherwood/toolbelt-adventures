package com.xenos.toolbelt.ui;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ItemLike;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A chest-shaped menu built and handled entirely on the server, so it needs no client code.
 * Items in it are buttons; clicking one runs its action. Nothing can be taken out.
 */
public final class Screen {
    private final int rows;
    private final Component title;
    private final SimpleContainer box;
    private final Map<Integer, Consumer<ServerPlayer>> actions = new HashMap<>();

    public Screen(int rows, Component title) {
        this.rows = rows;
        this.title = title;
        this.box = new SimpleContainer(rows * 9);
    }

    public Screen set(int slot, ItemStack stack, Consumer<ServerPlayer> action) {
        box.setItem(slot, stack);
        if (action != null) actions.put(slot, action);
        return this;
    }

    public void open(ServerPlayer player) {
        ItemStack filler = icon(Items.GRAY_STAINED_GLASS_PANE, Component.literal(" "));
        for (int i = 0; i < rows * 9; i++) if (box.getItem(i).isEmpty()) box.setItem(i, filler.copy());
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new Menu(id, inv, box, rows, actions), title));
    }

    /** An item with a name and lore lines, without the default italics. */
    public static ItemStack icon(ItemLike item, Component name, Component... lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, plain(name));
        if (lore.length > 0) stack.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lore).map(Screen::plain).toList()));
        return stack;
    }

    private static Component plain(Component c) {
        return c.copy().withStyle(s -> s.withItalic(false));
    }

    private static final class Menu extends ChestMenu {
        private final int grid;
        private final Map<Integer, Consumer<ServerPlayer>> actions;

        Menu(int id, Inventory inv, Container c, int rows, Map<Integer, Consumer<ServerPlayer>> actions) {
            super(type(rows), id, inv, c, rows);
            this.grid = rows * 9;
            this.actions = actions;
        }

        private static MenuType<ChestMenu> type(int rows) {
            return switch (rows) {
                case 1 -> MenuType.GENERIC_9x1;
                case 2 -> MenuType.GENERIC_9x2;
                case 3 -> MenuType.GENERIC_9x3;
                case 4 -> MenuType.GENERIC_9x4;
                case 5 -> MenuType.GENERIC_9x5;
                default -> MenuType.GENERIC_9x6;
            };
        }

        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            if (slot >= 0 && slot < grid && type == ClickType.PICKUP && player instanceof ServerPlayer sp) {
                Consumer<ServerPlayer> action = actions.get(slot);
                if (action != null) action.accept(sp);
            }
            // Put the client's view back to what the server holds, whatever it tried to do.
            if (player instanceof ServerPlayer sp && sp.containerMenu == this) sendAllDataToRemote();
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
