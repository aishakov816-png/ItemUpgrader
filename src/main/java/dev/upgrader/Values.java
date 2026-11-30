package dev.upgrader;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Стоимость предметов. Всё, чего нет в таблице, стоит 1. Каталог = предметы из таблицы по возрастанию цены. */
public final class Values {
    private static final Map<Item, Integer> MAP = new LinkedHashMap<>();
    public static final List<Map.Entry<Item, Integer>> CATALOG;

    private static void put(Item item, int value) {
        MAP.put(item, value);
    }

    static {
        put(Items.COBBLESTONE, 1);
        put(Items.OAK_LOG, 2);
        put(Items.WHEAT, 2);
        put(Items.COPPER_INGOT, 3);
        put(Items.REDSTONE, 3);
        put(Items.BREAD, 3);
        put(Items.COAL, 4);
        put(Items.LAPIS_LAZULI, 4);
        put(Items.QUARTZ, 5);
        put(Items.COOKED_BEEF, 6);
        put(Items.AMETHYST_SHARD, 8);
        put(Items.IRON_INGOT, 10);
        put(Items.OBSIDIAN, 12);
        put(Items.GOLD_INGOT, 25);
        put(Items.BREEZE_ROD, 25);
        put(Items.ENDER_PEARL, 30);
        put(Items.BLAZE_ROD, 30);
        put(Items.EXPERIENCE_BOTTLE, 40);
        put(Items.ENDER_EYE, 40);
        put(Items.EMERALD, 60);
        put(Items.GHAST_TEAR, 80);
        put(Items.IRON_BLOCK, 90);
        put(Items.DIAMOND, 100);
        put(Items.GOLDEN_APPLE, 120);
        put(Items.ANCIENT_DEBRIS, 200);
        put(Items.DIAMOND_SWORD, 220);
        put(Items.GOLD_BLOCK, 225);
        put(Items.NETHERITE_SCRAP, 250);
        put(Items.DIAMOND_PICKAXE, 330);
        put(Items.SHULKER_SHELL, 400);
        put(Items.EMERALD_BLOCK, 540);
        put(Items.HEART_OF_THE_SEA, 700);
        put(Items.DIAMOND_CHESTPLATE, 800);
        put(Items.WITHER_SKELETON_SKULL, 800);
        put(Items.DIAMOND_BLOCK, 900);
        put(Items.NETHERITE_INGOT, 1100);
        put(Items.TRIDENT, 1200);
        put(Items.NETHERITE_SWORD, 1400);
        put(Items.TOTEM_OF_UNDYING, 1500);
        put(Items.NETHERITE_PICKAXE, 1500);
        put(Items.ENCHANTED_GOLDEN_APPLE, 2500);
        put(Items.HEAVY_CORE, 2500);
        put(Items.NETHERITE_CHESTPLATE, 2600);
        put(Items.MACE, 3000);
        put(Items.NETHER_STAR, 4000);
        put(Items.BEACON, 5000);
        put(Items.ELYTRA, 6000);
        put(Items.DRAGON_EGG, 9000);
        put(Items.NETHERITE_BLOCK, 9900);

        CATALOG = MAP.entrySet().stream().sorted(Map.Entry.comparingByValue()).toList();
    }

    private Values() {}

    public static int value(Item item) {
        return MAP.getOrDefault(item, 1);
    }

    /** Шанс победы: ставка / цель с комиссией казино 5%, от 1% до 95%. */
    public static double chance(double stake, int targetValue) {
        double c = 0.95 * stake / targetValue;
        return Math.max(0.01, Math.min(0.95, c));
    }
}
