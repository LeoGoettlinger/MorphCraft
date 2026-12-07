package net.samplecraft.morphcraft.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.MorphMode;
import net.samplecraft.morphcraft.data.PlayerMorphData;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Paginiertes Auswahlmenü (45 Mob-Slots pro Seite + Navigationsreihe unten). Nutzt sich selbst
 * als InventoryHolder, damit MorphMenuListener Klicks zuverlässig zuordnen kann.
 */
public class MorphMenuGUI implements InventoryHolder {

    public static final int SIZE = 54;
    public static final int ITEMS_PER_PAGE = 45; // Reihen 1-5 (Slots 0-44)
    public static final int SLOT_PREV = 45;
    public static final int SLOT_INFO = 49;
    public static final int SLOT_NEXT = 53;

    private final Inventory inventory;
    private final Map<Integer, String> slotToMob = new HashMap<>();
    private final int page;
    private final int totalPages;

    public MorphMenuGUI(MorphCraft plugin, Player player, int page) {
        List<String> mobs = resolveMobList(plugin, player);
        this.totalPages = Math.max(1, (int) Math.ceil(mobs.size() / (double) ITEMS_PER_PAGE));
        this.page = Math.max(0, Math.min(page, totalPages - 1));

        Component titleComponent = plugin.getMessageManager().get("menu.title");
        this.inventory = Bukkit.createInventory(this, SIZE, totalPages > 1
                ? titleComponent.append(Component.text(" (" + (this.page + 1) + "/" + totalPages + ")"))
                : titleComponent);

        populate(plugin, player, mobs);
        addNavigationItems(plugin);
    }

    private List<String> resolveMobList(MorphCraft plugin, Player player) {
        MorphMode mode = plugin.getConfigManager().getMode();
        if (mode == MorphMode.RANDOM) {
            PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(player);
            return data.getAssignedMob() == null ? List.of() : List.of(data.getAssignedMob());
        }
        return plugin.getConfigManager().getConfiguredMobs().stream()
                .filter(plugin.getConfigManager()::isMobEnabled)
                .sorted()
                .toList();
    }

    private void populate(MorphCraft plugin, Player player, List<String> allMobs) {
        MorphMode mode = plugin.getConfigManager().getMode();
        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(player);
        boolean seesAllLocked = player.isOp() || player.hasPermission("morphcraft.bypasskill.*");

        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(allMobs.size(), start + ITEMS_PER_PAGE);

        int slot = 0;
        for (int i = start; i < end; i++) {
            String mob = allMobs.get(i);
            boolean unlocked = mode == MorphMode.RANDOM || data.hasUnlocked(mob) || seesAllLocked;
            inventory.setItem(slot, buildItem(plugin, mob, unlocked, mode));
            slotToMob.put(slot, mob);
            slot++;
        }
    }

    private void addNavigationItems(MorphCraft plugin) {
        if (page > 0) {
            inventory.setItem(SLOT_PREV, navItem(Material.ARROW, "<yellow>« Vorherige Seite</yellow>"));
        }
        if (page < totalPages - 1) {
            inventory.setItem(SLOT_NEXT, navItem(Material.ARROW, "<yellow>Nächste Seite »</yellow>"));
        }
        if (totalPages > 1) {
            inventory.setItem(SLOT_INFO, navItem(Material.BOOK,
                    "<gray>Seite " + (page + 1) + " / " + totalPages + "</gray>"));
        }
    }

    private ItemStack navItem(Material material, String miniMessageName) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                    .deserialize(miniMessageName).decoration(TextDecoration.ITALIC, false));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildItem(MorphCraft plugin, String mob, boolean unlocked, MorphMode mode) {
        Material material = unlocked ? spawnEggFor(mob) : Material.BARRIER;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(capitalize(mob))
                    .decoration(TextDecoration.ITALIC, false)
                    .color(unlocked ? NamedTextColor.GREEN : NamedTextColor.GRAY));

            String loreKey = unlocked
                    ? (mode == MorphMode.RANDOM ? "menu.assigned-lore" : "menu.unlocked-lore")
                    : "menu.locked-lore";
            Component lore = plugin.getMessageManager().get(loreKey).decoration(TextDecoration.ITALIC, false);
            meta.lore(List.of(lore));
            item.setItemMeta(meta);
        }
        return item;
    }

    private Material spawnEggFor(String mob) {
        try {
            return Material.valueOf(mob.toUpperCase(Locale.ROOT) + "_SPAWN_EGG");
        } catch (IllegalArgumentException ex) {
            return Material.PAPER;
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    public String getMobAt(int slot) {
        return slotToMob.get(slot);
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean hasPrevPage() {
        return page > 0;
    }

    public boolean hasNextPage() {
        return page < totalPages - 1;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
