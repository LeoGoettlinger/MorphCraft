package net.samplecraft.morphcraft;

import net.samplecraft.morphcraft.commands.MorphAdminCommand;
import net.samplecraft.morphcraft.commands.MorphCommand;
import net.samplecraft.morphcraft.commands.MorphExecutor;
import net.samplecraft.morphcraft.commands.MorphMenuCommand;
import net.samplecraft.morphcraft.commands.ReadmeCommand;
import net.samplecraft.morphcraft.commands.RulesCommand;
import net.samplecraft.morphcraft.commands.UnmorphCommand;
import net.samplecraft.morphcraft.config.ConfigManager;
import net.samplecraft.morphcraft.data.PlayerDataManager;
import net.samplecraft.morphcraft.disguise.AbilityManager;
import net.samplecraft.morphcraft.disguise.DisguiseService;
import net.samplecraft.morphcraft.gui.MorphMenuListener;
import net.samplecraft.morphcraft.integration.LuckPermsHook;
import net.samplecraft.morphcraft.integration.MorphPlaceholders;
import net.samplecraft.morphcraft.listeners.AbilityTriggerListener;
import net.samplecraft.morphcraft.listeners.MorphCombatListener;
import net.samplecraft.morphcraft.listeners.PlayerDeathListener;
import net.samplecraft.morphcraft.listeners.PlayerJoinListener;
import net.samplecraft.morphcraft.listeners.PlayerQuitListener;
import net.samplecraft.morphcraft.util.FileWatchService;
import net.samplecraft.morphcraft.util.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.Locale;

/**
 * MorphCraft - serverseitiges Morph-Plugin (Autor: SampleCraft).
 *
 * Verwandelt Spieler rein serverseitig in Mobs (via LibsDisguises/PacketEvents-Packets, kein
 * Client-Mod nötig) und unterstützt zwei umschaltbare Modi: RANDOM und KILL_UNLOCK.
 */
public final class MorphCraft extends JavaPlugin {

    /** Bekannte, von PacketEvents/LibsDisguises zum Zeitpunkt der Erstellung offiziell gelistete MC-Versionen. */
    private static final List<String> KNOWN_SUPPORTED_MC_VERSIONS = List.of("26.1", "26.1.1", "26.1.2");

    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private DisguiseService disguiseService;
    private AbilityManager abilityManager;
    private MessageManager messageManager;
    private MorphExecutor morphExecutor;
    private LuckPermsHook luckPermsHook;
    private FileWatchService fileWatchService;
    private BukkitTask autosaveTask;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        configManager.load();

        this.messageManager = new MessageManager(this);
        messageManager.load();

        this.playerDataManager = new PlayerDataManager(this);
        playerDataManager.load();

        saveBundledInfoResources();

        this.disguiseService = new DisguiseService(this);
        this.abilityManager = new AbilityManager(this);
        this.morphExecutor = new MorphExecutor(this);

        checkDependencyVersion();

        this.luckPermsHook = new LuckPermsHook(this);
        luckPermsHook.detect();
        registerPlaceholderApiIfPresent();

        registerCommands();
        registerListeners();
        startAutosaveTask();

        this.fileWatchService = new FileWatchService(this);
        fileWatchService.start();

        getLogger().info("MorphCraft aktiviert - aktueller Modus: " + configManager.getMode()
                + " | Plugin aktiv: " + configManager.isPluginEnabled());
    }

    @Override
    public void onDisable() {
        if (fileWatchService != null) {
            fileWatchService.stop();
        }
        if (autosaveTask != null) {
            autosaveTask.cancel();
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (disguiseService != null && disguiseService.isMorphed(player)) {
                disguiseService.unmorph(player);
            }
            if (abilityManager != null) {
                abilityManager.removePassive(player);
            }
        }

        if (playerDataManager != null) {
            playerDataManager.shutdown();
        }

        getLogger().info("MorphCraft deaktiviert.");
    }

    /**
     * Legt die README-Datei (für Admins, die den Plugin-Ordner durchsuchen) sowie die
     * MiniMessage-formatierten tutorial.yml/rules.yml (Quelle für /readme und /rules) im
     * Datenordner an, falls sie noch nicht existieren. Bereits vorhandene, ggf. vom Admin
     * angepasste Dateien werden NICHT überschrieben.
     */
    private void saveBundledInfoResources() {
        saveIfMissing("readme.txt");
        saveIfMissing("tutorial.yml");
        saveIfMissing("rules.yml");
    }

    private void saveIfMissing(String fileName) {
        var file = new java.io.File(getDataFolder(), fileName);
        if (!file.exists()) {
            try {
                saveResource(fileName, false);
            } catch (IllegalArgumentException ex) {
                getLogger().warning("Gebündelte Datei '" + fileName + "' fehlt im Plugin-Jar.");
            }
        }
    }

    private void checkDependencyVersion() {
        Plugin libsDisguises = getServer().getPluginManager().getPlugin("LibsDisguises");
        if (libsDisguises == null) {
            getLogger().severe("LibsDisguises wurde nicht gefunden! MorphCraft benötigt LibsDisguises "
                    + "(inkl. PacketEvents als dessen Abhängigkeit) zwingend, um Spieler serverseitig zu "
                    + "verkleiden. Bitte beide Plugins installieren und den Server neu starten.");
            return;
        }

        String serverVersion = Bukkit.getBukkitVersion().toLowerCase(Locale.ROOT);
        boolean looksSupported = KNOWN_SUPPORTED_MC_VERSIONS.stream()
                .anyMatch(v -> serverVersion.contains(v.toLowerCase(Locale.ROOT)));

        if (!looksSupported && configManager.isPacketEventsVersionCheckWarnOnly()) {
            getLogger().warning("Serverversion '" + Bukkit.getBukkitVersion() + "' wurde nicht in der Liste "
                    + "bekannter, offiziell unterstützter Versionen erkannt (" + KNOWN_SUPPORTED_MC_VERSIONS
                    + "). MorphCraft startet trotzdem - bitte bei Problemen zuerst prüfen, ob eine neuere "
                    + "LibsDisguises/PacketEvents-Version verfügbar ist.");
        }
    }

    private void registerPlaceholderApiIfPresent() {
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") == null) {
            getLogger().info("PlaceholderAPI nicht gefunden - %morphcraft_*%-Platzhalter sind nicht verfügbar.");
            return;
        }
        boolean registered = new MorphPlaceholders(this).register();
        if (registered) {
            getLogger().info("PlaceholderAPI erkannt - %morphcraft_*%-Platzhalter wurden registriert.");
        } else {
            getLogger().warning("PlaceholderAPI erkannt, Registrierung der %morphcraft_*%-Platzhalter ist aber fehlgeschlagen.");
        }
    }

    private void registerCommands() {
        setExecutor("morph", new MorphCommand(this));
        setExecutor("unmorph", new UnmorphCommand(this));
        setExecutor("morphmenu", new MorphMenuCommand(this));
        setExecutor("morphadmin", new MorphAdminCommand(this));
        setExecutor("readme", new ReadmeCommand(this));
        setExecutor("rules", new RulesCommand(this));
    }

    private void setExecutor(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Befehl '" + name + "' konnte nicht registriert werden (fehlt er in plugin.yml?).");
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void registerListeners() {
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerJoinListener(this), this);
        pm.registerEvents(new PlayerQuitListener(this), this);
        pm.registerEvents(new PlayerDeathListener(this), this);
        pm.registerEvents(new MorphMenuListener(this), this);
        pm.registerEvents(new AbilityTriggerListener(this), this);
        pm.registerEvents(new MorphCombatListener(this), this);
    }

    private void startAutosaveTask() {
        long intervalTicks = configManager.getAutosaveIntervalSeconds() * 20L;
        // Bewusst SYNCHRON (nicht runTaskTimerAsynchronously): playerDataManager.save() baut
        // zuerst einen Snapshot der spieler.yml-Daten (schnelle In-Memory-Arbeit, kein I/O) und
        // reicht danach nur den eigentlichen Datei-Schreibvorgang intern an einen Hintergrund-
        // Thread weiter. Würde bereits das Snapshot-Bauen async laufen, könnte es sich mit
        // Main-Thread-Änderungen (z. B. ein Spieler tötet in genau diesem Moment ein Mob) über-
        // schneiden, da PlayerMorphData intern normale (nicht threadsichere) Set/Map nutzt.
        this.autosaveTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            playerDataManager.save();
            getLogger().fine("Autosave: spieler.yml gespeichert.");
        }, intervalTicks, intervalTicks);
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }

    public DisguiseService getDisguiseService() {
        return disguiseService;
    }

    public AbilityManager getAbilityManager() {
        return abilityManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public MorphExecutor getMorphExecutor() {
        return morphExecutor;
    }

    public LuckPermsHook getLuckPermsHook() {
        return luckPermsHook;
    }
}
