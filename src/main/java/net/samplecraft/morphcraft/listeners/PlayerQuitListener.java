package net.samplecraft.morphcraft.listeners;

import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerQuitListener implements Listener {

    private final MorphCraft plugin;

    public PlayerQuitListener(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Zusätzliche Absicherung: Daten explizit (asynchron) speichern, obwohl bereits jede
        // relevante Änderung für sich genommen speichert.
        plugin.getPlayerDataManager().save();
    }
}
