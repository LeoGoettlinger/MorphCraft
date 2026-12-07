package net.samplecraft.morphcraft.util;

import net.samplecraft.morphcraft.MorphCraft;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Beobachtet den Plugin-Datenordner per {@link WatchService} und lädt config.yml,
 * messages_de.yml/messages_en.yml sowie spieler.yml automatisch neu, sobald sich eine dieser
 * Dateien auf der Platte ändert - z. B. weil ein Admin sie während der Server läuft von Hand
 * bearbeitet hat. Läuft in einem eigenen Daemon-Thread; die eigentliche Reload-Arbeit wird auf
 * den Bukkit-Main-Thread zurückgereicht.
 */
public class FileWatchService {

    private static final long DEBOUNCE_MILLIS = 500;

    private final MorphCraft plugin;
    private WatchService watchService;
    private Thread watchThread;
    private final AtomicBoolean running = new AtomicBoolean(false);

    private volatile long lastConfigReload = 0;
    private volatile long lastMessagesReload = 0;
    private volatile long lastPlayerDataReload = 0;

    public FileWatchService(MorphCraft plugin) {
        this.plugin = plugin;
    }

    public void start() {
        try {
            Path dataFolder = plugin.getDataFolder().toPath();
            if (!Files.exists(dataFolder)) {
                Files.createDirectories(dataFolder);
            }
            this.watchService = FileSystems.getDefault().newWatchService();
            dataFolder.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_CREATE);
            running.set(true);

            this.watchThread = new Thread(this::watchLoop, "MorphCraft-FileWatcher");
            watchThread.setDaemon(true);
            watchThread.start();
        } catch (IOException ex) {
            plugin.getLogger().warning("Datei-Überwachung (Auto-Reload) konnte nicht gestartet werden ("
                    + ex.getMessage() + "). config.yml/messages_*.yml/spieler.yml müssen dann manuell "
                    + "per /morphadmin reload neu geladen werden.");
        }
    }

    private void watchLoop() {
        while (running.get()) {
            WatchKey key;
            try {
                key = watchService.take();
            } catch (InterruptedException | ClosedWatchServiceException e) {
                Thread.currentThread().interrupt();
                return;
            }

            for (WatchEvent<?> event : key.pollEvents()) {
                Object context = event.context();
                if (context instanceof Path changed) {
                    handleChangedFile(changed.toString());
                }
            }

            if (!key.reset()) {
                break;
            }
        }
    }

    private void handleChangedFile(String fileName) {
        long now = System.currentTimeMillis();

        if (fileName.equalsIgnoreCase("config.yml") && now - lastConfigReload > DEBOUNCE_MILLIS) {
            lastConfigReload = now;
            Bukkit.getScheduler().runTask(plugin, () -> {
                plugin.getConfigManager().load();
                plugin.getLogger().info("config.yml wurde geändert und automatisch neu geladen.");
            });
        } else if ((fileName.equalsIgnoreCase("messages_de.yml") || fileName.equalsIgnoreCase("messages_en.yml"))
                && now - lastMessagesReload > DEBOUNCE_MILLIS) {
            lastMessagesReload = now;
            Bukkit.getScheduler().runTask(plugin, () -> {
                plugin.getMessageManager().load();
                plugin.getLogger().info(fileName + " wurde geändert und automatisch neu geladen.");
            });
        } else if (fileName.equalsIgnoreCase("spieler.yml") && now - lastPlayerDataReload > DEBOUNCE_MILLIS) {
            lastPlayerDataReload = now;
            Bukkit.getScheduler().runTask(plugin, () -> {
                plugin.getPlayerDataManager().load();
                // Bewusst nur "fine": jedes normale Speichern durch das Plugin selbst löst diesen
                // Zweig ebenfalls aus (spieler.yml ändert sich ja laufend durch Morphs/Kills) -
                // das ist funktional korrekt (harmloses Neu-Einlesen), soll aber nicht bei jedem
                // Spieler-Kill die Konsole vollspammen.
                plugin.getLogger().fine("spieler.yml wurde geändert und automatisch neu geladen.");
            });
        }
    }

    public void stop() {
        running.set(false);
        try {
            if (watchService != null) {
                watchService.close();
            }
        } catch (IOException ignored) {
            // Server fährt ohnehin herunter.
        }
        if (watchThread != null) {
            watchThread.interrupt();
        }
    }
}
