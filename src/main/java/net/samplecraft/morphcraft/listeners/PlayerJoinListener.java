package net.samplecraft.morphcraft.listeners;

import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {

    private final MorphCraft plugin;

    public PlayerJoinListener(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Legt bei Bedarf einen neuen spieler.yml-Eintrag an (inkl. automatischer
        // RANDOM-Zuweisung) und aktualisiert den zuletzt bekannten Anzeigenamen.
        plugin.getPlayerDataManager().getOrCreate(event.getPlayer());
    }
}
