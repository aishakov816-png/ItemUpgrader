package dev.upgrader;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * Сундук 6x9:
 * ряд 0 (0-8)    ставка: сюда кладёшь предметы
 * ряды 1-2       каталог целей (18 на страницу), клик = выбрать цель
 * ряд 3          указатель
 * ряд 4 (36-44)  лента рулетки
 * ряд 5          45 назад, 49 СТАРТ, 53 вперёд
 */
public class UpgraderMenu extends ChestMenu {
    static final int STAKE_SLOTS = 9;
    static final int CATALOG_START = 9;
    static final int PAGE_SIZE = 18;
    static final int STRIP = 36;
    static final int PREV = 45;
    static final int START = 49;
    static final int NEXT = 53;
    static final int TOP_SIZE = 54;

    private final SimpleContainer box;
    private final ServerPlayer player;
    private int page = 0;
    private Item target = null;
    boolean spinning = false;

    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new UpgraderMenu(id, inv, new SimpleContainer(TOP_SIZE)),
                Component.literal("Апгрейдер")));
    }

    private UpgraderMenu(int id, Inventory inv, SimpleContainer box) {
        super(MenuType.GENERIC_9x6, id, inv, box, 6);
        this.box = box;
        this.player = (ServerPlayer) inv.player;
        for (int i = 0; i < 9; i++) {
            box.setItem(STRIP + i, named(Items.GRAY_STAINED_GLASS_PANE, " "));
        }
        refresh();
    }

    private static ItemStack named(Item item, String name) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return s;
    }

    private double stakeValue() {
        double sum = 0;
        for (int i = 0; i < STAKE_SLOTS; i++) {
            ItemStack s = box.getItem(i);
            if (!s.isEmpty()) sum += (double) Values.value(s.getItem()) * s.getCount();
        }
        return sum;
    }

    void refresh() {
        List<Map.Entry<Item, Integer>> list = Values.CATALOG;
        int pages = Math.max(1, (list.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < PAGE_SIZE; i++) {
            int idx = page * PAGE_SIZE + i;
            int slot = CATALOG_START + i;
            if (idx < list.size()) {
                Map.Entry<Item, Integer> e = list.get(idx);
                ItemStack s = new ItemStack(e.getKey());
                s.set(DataComponents.LORE, new ItemLore(List.of(
                        Component.literal("Стоимость: " + e.getValue()).withStyle(ChatFormatting.GOLD))));
                if (e.getKey() == target) {
                    s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                }
                box.setItem(slot, s);
            } else {
                box.setItem(slot, named(Items.GRAY_STAINED_GLASS_PANE, " "));
            }
        }

        for (int i = 27; i < 36; i++) box.setItem(i, named(Items.GRAY_STAINED_GLASS_PANE, " "));
        box.setItem(31, named(Items.HOPPER, "▼"));

        for (int i = 45; i < 54; i++) box.setItem(i, named(Items.GRAY_STAINED_GLASS_PANE, " "));
        box.setItem(PREV, named(Items.ARROW, "◀ Назад"));
        box.setItem(NEXT, named(Items.ARROW, "Вперёд ▶"));

        double stake = stakeValue();
        ItemStack start;
        if (spinning) {
            start = named(Items.YELLOW_CONCRETE, "Крутится...");
        } else if (target == null) {
            start = named(Items.GRAY_CONCRETE, "Выбери предмет-цель в каталоге");
        } else if (stake <= 0) {
            start = named(Items.GRAY_CONCRETE, "Положи ставку в верхний ряд");
        } else {
            int tv = Values.value(target);
            int pct = (int) Math.round(Values.chance(stake, tv) * 100);
            start = named(Items.LIME_CONCRETE,
                    "СТАРТ: ставка " + (long) stake + " -> цель " + tv + ", шанс " + pct + "%");
        }
        box.setItem(START, start);
    }

    void setStripCell(int i, boolean green) {
        box.setItem(STRIP + i, named(
                green ? Items.LIME_STAINED_GLASS_PANE : Items.RED_STAINED_GLASS_PANE,
                green ? "ВЫИГРЫШ" : "Мимо"));
    }

    void spinFinished() {
        spinning = false;
        refresh();
    }

    private void msg(String text) {
        player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.YELLOW), false);
    }

    private void startSpin() {
        if (spinning) return;
        if (target == null) {
            msg("Сначала выбери предмет-цель.");
            return;
        }
        double stake = stakeValue();
        if (stake <= 0) {
            msg("Положи предметы в верхний ряд (ставка).");
            return;
        }
        double chance = Values.chance(stake, Values.value(target));
        boolean win = ThreadLocalRandom.current().nextDouble() < chance;
        for (int i = 0; i < STAKE_SLOTS; i++) box.setItem(i, ItemStack.EMPTY);
        spinning = true;
        UpgraderMod.addSpin(new Spin(player, this, target, win, chance));
        refresh();
    }

    private void onButton(int slot) {
        if (slot == PREV) {
            page--;
        } else if (slot == NEXT) {
            page++;
        } else if (slot == START) {
            startSpin();
        } else if (slot >= CATALOG_START && slot < CATALOG_START + PAGE_SIZE) {
            int idx = page * PAGE_SIZE + (slot - CATALOG_START);
            if (idx < Values.CATALOG.size()) target = Values.CATALOG.get(idx).getKey();
        }
        refresh();
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player p) {
        if (clickType == ClickType.QUICK_CRAFT) return; // перетаскивание блокируем
        if (slotId >= STAKE_SLOTS && slotId < TOP_SIZE) {
            if (!spinning && clickType == ClickType.PICKUP) onButton(slotId);
            return;
        }
        if (slotId >= 0 && slotId < STAKE_SLOTS && spinning) return;
        super.clicked(slotId, button, clickType, p);
        refresh();
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < STAKE_SLOTS) {
            if (!this.moveItemStackTo(stack, TOP_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (index >= TOP_SIZE) {
            if (spinning) return ItemStack.EMPTY;
            if (!this.moveItemStackTo(stack, 0, STAKE_SLOTS, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index < STAKE_SLOTS || slot.index >= TOP_SIZE;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        // ставка, которую не успели прокрутить, возвращается игроку
        for (int i = 0; i < STAKE_SLOTS; i++) {
            ItemStack s = box.removeItemNoUpdate(i);
            if (!s.isEmpty()) p.getInventory().placeItemBackInInventory(s);
        }
    }
}
