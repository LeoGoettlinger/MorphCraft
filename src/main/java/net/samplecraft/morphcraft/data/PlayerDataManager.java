package net.samplecraft.morphcraft.data;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.MorphMode;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Verwaltet spieler.yml: automatisches Laden beim Start, automatisches (asynchrones)
 * Speichern nach jeder relevanten Änderung sowie periodisch per Autosave-Task
 * (siehe MorphCraft#startAutosaveTask) als zusätzliche Absicherung.
 *
 * spieler.yml ist keine Standard-Bukkit-Config (kein config.yml-Mechanismus), sondern wird
 * hier manuell im Plugin-Datenordner erzeugt, geladen und geschrieben.
 */
public class PlayerDataManager {

    private final MorphCraft plugin;
    private final File file;
    private final Map<UUID, PlayerMorphData> data = new ConcurrentHashMap<>();
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "MorphCraft-IO");
        t.setDaemon(true);
        return t;
    });
    private final Random random = new Random();

    public PlayerDataManager(MorphCraft plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "spieler.yml");
    }

    /** Liest spieler.yml synchron beim Serverstart. Legt die Datei neu an, falls sie fehlt. */
    public synchronized void load() {
        data.clear();

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        if (!file.exists()) {
            plugin.getLogger().info("spieler.yml nicht gefunden - erstelle eine neue Datei.");
            saveBlocking();
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection playersSection = yaml.getConfigurationSection("players");
        if (playersSection == null) {
            plugin.getLogger().info("spieler.yml geladen (keine bestehenden Spieler-Einträge).");
            return;
        }

        for (String uuidString : playersSection.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidString);
                String path = "players." + uuidString + ".";
                String name = yaml.getString(path + "name", "unknown");

                PlayerMorphData entry = new PlayerMorphData(uuid, name);
                entry.setAssignedMob(yaml.getString(path + "assigned-mob", null));
                entry.setCurrentDisguise(yaml.getString(path + "current-disguise", null));

                List<String> unlocked = yaml.getStringList(path + "unlocked-mobs");
                for (String mob : unlocked) {
                    entry.unlock(mob);
                }

                ConfigurationSection killSection = yaml.getConfigurationSection(path + "kill-progress");
                if (killSection != null) {
                    for (String mob : killSection.getKeys(false)) {
                        entry.setKillProgress(mob, killSection.getInt(mob, 0));
                    }
                }

                data.put(uuid, entry);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Ungültige UUID in spieler.yml übersprungen: " + uuidString);
            }
        }

        plugin.getLogger().info("spieler.yml geladen: " + data.size() + " Spieler-Eintrag/Einträge.");
    }

    /** Baut einen Snapshot und schreibt ihn asynchron auf die Platte (blockiert den Main-Thread nicht). */
    public void save() {
        YamlConfiguration snapshot = buildSnapshot();
        ioExecutor.submit(() -> writeToDisk(snapshot));
    }

    /** Synchrones Speichern für Serverstart/-stopp, wo async keinen Sinn ergibt bzw. abgewartet werden muss. */
    public synchronized void saveBlocking() {
        writeToDisk(buildSnapshot());
    }

    private synchronized YamlConfiguration buildSnapshot() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (PlayerMorphData entry : data.values()) {
            String path = "players." + entry.getPlayerId() + ".";
            yaml.set(path + "name", entry.getPlayerName());
            yaml.set(path + "assigned-mob", entry.getAssignedMob());
            yaml.set(path + "unlocked-mobs", List.copyOf(entry.getUnlockedMobs()));
            yaml.set(path + "current-disguise", entry.getCurrentDisguise());
            for (var killEntry : entry.getKillProgressMap().entrySet()) {
                yaml.set(path + "kill-progress." + killEntry.getKey(), killEntry.getValue());
            }
        }
        return yaml;
    }

    private void writeToDisk(YamlConfiguration yaml) {
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Konnte spieler.yml nicht speichern!", ex);
        }
    }

    public void shutdown() {
        // Drain queued autosaves before writing the final snapshot. Otherwise an older queued
        // snapshot could finish after saveBlocking() and overwrite the newest player state.
        ioExecutor.shutdown();
        try {
            if (!ioExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Spielerdaten-Speicherqueue brauchte zu lange; breche alte Schreibvorgänge ab.");
                ioExecutor.shutdownNow();
                ioExecutor.awaitTermination(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ioExecutor.shutdownNow();
        }
        saveBlocking();
    }

    public synchronized PlayerMorphData getOrCreate(Player player) {
        boolean isNew = !data.containsKey(player.getUniqueId());
        PlayerMorphData entry = data.computeIfAbsent(player.getUniqueId(),
                id -> new PlayerMorphData(id, player.getName()));

        if (!entry.getPlayerName().equals(player.getName())) {
            entry.setPlayerName(player.getName());
        }

        if (plugin.getConfigManager().getMode() == MorphMode.RANDOM && entry.getAssignedMob() == null) {
            assignRandomMob(entry);
        }

        if (isNew) {
            save();
        }
        return entry;
    }

    public PlayerMorphData get(UUID uuid) {
        return data.get(uuid);
    }

    public void assignRandomMob(PlayerMorphData entry) {
        List<String> pool = plugin.getConfigManager().getRandomModePool();
        if (pool.isEmpty()) {
            plugin.getLogger().warning("random-mode-pool ist leer oder enthält keine aktivierten Mobs! "
                    + "Bitte config.yml prüfen.");
            return;
        }
        String mob = pool.get(random.nextInt(pool.size()));
        entry.setAssignedMob(mob);
        save();
    }

    public void unlockMob(UUID uuid, String mob) {
        PlayerMorphData entry = data.get(uuid);
        if (entry == null || mob == null) {
            return;
        }
        entry.unlock(mob);
        save();
    }

    public void setCurrentDisguise(UUID uuid, String mob) {
        PlayerMorphData entry = data.get(uuid);
        if (entry == null) {
            return;
        }
        entry.setCurrentDisguise(mob);
        save();
    }

    public void reset(UUID uuid) {
        data.remove(uuid);
        save();
    }

    public Map<UUID, PlayerMorphData> getAll() {
        return Collections.unmodifiableMap(data);
    }

    public MorphCraft getPlugin() {
        return plugin;
    }
}
