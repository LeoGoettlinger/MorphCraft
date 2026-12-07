package net.samplecraft.morphcraft.gui;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.commands.MorphResult;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Map;

public class MorphMenuListener implements Listener {

    private final MorphCraft plugin;

    public MorphMenuListener(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MorphMenuGUI gui)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) {
            return;
        }

        if (slot == MorphMenuGUI.SLOT_PREV && gui.hasPrevPage()) {
            MorphMenuGUI newGui = new MorphMenuGUI(plugin, player, gui.getPage() - 1);
            player.openInventory(newGui.getInventory());
            return;
        }
        if (slot == MorphMenuGUI.SLOT_NEXT && gui.hasNextPage()) {
            MorphMenuGUI newGui = new MorphMenuGUI(plugin, player, gui.getPage() + 1);
            player.openInventory(newGui.getInventory());
            return;
        }
        if (slot == MorphMenuGUI.SLOT_INFO) {
            return;
        }

        String mob = gui.getMobAt(slot);
        if (mob == null) {
            return;
        }

        MorphResult result = plugin.getMorphExecutor().attemptMorph(player, mob);
        Map<String, String> placeholders = Map.of("mob", mob);

        switch (result) {
            case SUCCESS -> {
                plugin.getMessageManager().send(player, "morph.success", placeholders);
                player.closeInventory();
            }
            case PLUGIN_DISABLED -> plugin.getMessageManager().send(player, "general.plugin-disabled");
            case NOT_UNLOCKED -> plugin.getMessageManager().send(player, "morph.not-unlocked", placeholders);
            case MOB_DISABLED -> plugin.getMessageManager().send(player, "morph.disabled-mob", placeholders);
            case NO_PERMISSION -> plugin.getMessageManager().send(player, "morph.no-permission-mob", placeholders);
            case ON_COOLDOWN -> plugin.getMessageManager().send(player, "morph.cooldown",
                    Map.of("seconds", String.valueOf(plugin.getMorphExecutor().remainingCooldownSeconds(player))));
            case WRONG_WORLD -> plugin.getMessageManager().send(player, "morph.wrong-world");
            case NO_ASSIGNED_MOB -> plugin.getMessageManager().send(player, "morph.no-assigned-mob");
            case UNKNOWN_MOB -> plugin.getMessageManager().send(player, "admin.unknown-mob", placeholders);
        }
    }
}
