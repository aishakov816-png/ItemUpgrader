package dev.upgrader;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Одна прокрутка рулетки. Результат уже решён, анимация только показывает его. */
public class Spin {
    private static final int STEPS = 40;

    final ServerPlayer player;
    private final UpgraderMenu menu;
    private final Item target;
    private final boolean win;
    private final boolean[] strip = new boolean[STEPS + 9];
    private int step = 0;
    private int wait = 0;
    private int hold = -1;
    private boolean done = false;

    public Spin(ServerPlayer player, UpgraderMenu menu, Item target, boolean win, double chance) {
        this.player = player;
        this.menu = menu;
        this.target = target;
        this.win = win;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int i = 0; i < strip.length; i++) {
            strip[i] = rnd.nextDouble() < chance;
        }
        strip[STEPS + 4] = win; // центральная ячейка в конце = результат
    }

    private static int delay(int step) {
        if (step < 20) return 1;
        if (step < 30) return 2;
        if (step < 36) return 3;
        return 5;
    }

    /** @return true, когда прокрутка закончена */
    boolean tick() {
        if (done) return true;
        if (hold >= 0) {
            if (--hold <= 0) {
                finish();
                return true;
            }
            return false;
        }
        if (--wait > 0) return false;
        for (int i = 0; i < 9; i++) {
            menu.setStripCell(i, strip[step + i]);
        }
        if (step >= STEPS) {
            hold = 20;
            return false;
        }
        step++;
        wait = delay(step);
        return false;
    }

    /** Можно вызывать много раз: сработает только один. */
    void finish() {
        if (done) return;
        done = true;
        if (win) {
            player.getInventory().placeItemBackInInventory(new ItemStack(target));
            player.displayClientMessage(
                    Component.literal("Победа! Ты получил: ")
                            .append(new ItemStack(target).getHoverName())
                            .withStyle(ChatFormatting.GREEN),
                    false);
        } else {
            player.displayClientMessage(
                    Component.literal("Проигрыш. Ставка сгорела.").withStyle(ChatFormatting.RED), false);
        }
        menu.spinFinished();
    }
}
