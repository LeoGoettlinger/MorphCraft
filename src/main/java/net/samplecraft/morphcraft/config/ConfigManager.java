package net.samplecraft.morphcraft.config;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.disguise.AbilityIntensity;
import net.samplecraft.morphcraft.disguise.MobProfileRegistry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Kapselt sämtlichen Zugriff auf config.yml, inklusive des globalen RANDOM/KILL_UNLOCK-Modus,
 * der Blacklist, der beiden "Regler" (RANDOM-Mob-Intensität und globale Fähigkeits-Stärke) sowie
 * des allgemeinen Ein/Aus-Schalters.
 */
public class ConfigManager {

    private final MorphCraft plugin;
    private FileConfiguration config;
    private MorphMode mode;

    public ConfigManager(MorphCraft plugin) {
        this.plugin = plugin;
    }

    /** Lädt (bzw. lädt neu) config.yml von der Platte. Wird beim Start, bei Datei-Änderungen und bei /morphadmin reload aufgerufen. */
    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        String rawMode = config.getString("mode", "KILL_UNLOCK");
        try {
            this.mode = MorphMode.valueOf(rawMode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Ungültiger 'mode' in config.yml: '" + rawMode + "' - falle zurück auf KILL_UNLOCK.");
            this.mode = MorphMode.KILL_UNLOCK;
        }
    }

    public MorphMode getMode() {
        return mode;
    }

    /** Setzt den globalen Modus zur Laufzeit und schreibt ihn dauerhaft nach config.yml zurück. */
    public void setMode(MorphMode newMode) {
        this.mode = newMode;
        config.set("mode", newMode.name());
        plugin.saveConfig();
    }

    public boolean isPluginEnabled() {
        return config.getBoolean("general.enabled", true);
    }

    public String getPrefix() {
        return config.getString("general.prefix", "<dark_gray>[<gold>MorphCraft</gold>]</dark_gray> ");
    }

    public String getLanguage() {
        return config.getString("general.language", "de");
    }

    public List<String> getEnabledWorlds() {
        return config.getStringList("general.enabled-worlds");
    }

    public boolean isWorldAllowed(String worldName) {
        List<String> worlds = getEnabledWorlds();
        return worlds.isEmpty() || worlds.contains(worldName);
    }

    public long getAutosaveIntervalSeconds() {
        return Math.max(30L, config.getLong("general.autosave-interval-seconds", 300L));
    }

    public boolean isUnmorphOnDeath() {
        return config.getBoolean("general.unmorph-on-death", true);
    }

    public int getDefaultMorphCooldownSeconds() {
        return Math.max(0, config.getInt("general.default-morph-cooldown-seconds", 5));
    }

    public int getDefaultAbilityCooldownSeconds() {
        return Math.max(0, config.getInt("general.default-ability-cooldown-seconds", 8));
    }

    public int getDefaultRequiredKills() {
        return Math.max(1, config.getInt("general.default-required-kills", 1));
    }

    // ---- Blacklist -----------------------------------------------------------------------

    public Set<String> getBlacklist() {
        Set<String> result = new LinkedHashSet<>();
        for (String s : config.getStringList("blacklist")) {
            result.add(s.trim().toUpperCase(Locale.ROOT));
        }
        return result;
    }

    public boolean isBlacklisted(String mob) {
        return mob != null && getBlacklist().contains(mob.toUpperCase(Locale.ROOT));
    }

    // ---- RANDOM-Modus: "Wie krass sind die Mobs, die man bekommt"-Regler -----------------

    public AbilityIntensity getMaxMobIntensity() {
        String raw = config.getString("random-mode.max-mob-intensity", "MEDIUM");
        try {
            return AbilityIntensity.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Ungültige random-mode.max-mob-intensity: '" + raw + "' - falle zurück auf MEDIUM.");
            return AbilityIntensity.MEDIUM;
        }
    }

    /**
     * Berechnet den Kandidatenkreis für den RANDOM-Modus: alle aktivierten, nicht geblacklisteten
     * Mobs, deren Fähigkeits-Einstufung höchstens random-mode.max-mob-intensity entspricht.
     * Niedrige Stufen (z. B. ein Schwein) sind dabei IMMER enthalten, unabhängig vom Regler -
     * ein höherer Regler fügt nur zusätzliche, stärkere Möglichkeiten hinzu.
     */
    public List<String> getRandomModePool() {
        AbilityIntensity max = getMaxMobIntensity();
        return getConfiguredMobs().stream()
                .filter(this::isMobEnabled)
                .filter(mob -> MobProfileRegistry.get(mob).intensity().isAtMost(max))
                .sorted()
                .collect(Collectors.toList());
    }

    // ---- Globaler "Wie stark sind die Fähigkeiten"-Regler (gilt für RANDOM + KILL_UNLOCK) -

    public double getAbilityPowerMultiplier() {
        double value = config.getDouble("abilities.power-multiplier", 1.0);
        return Math.max(0.0, value);
    }

    // ---- Pro-Mob-Einstellungen -------------------------------------------------------------

    public Set<String> getConfiguredMobs() {
        ConfigurationSection section = config.getConfigurationSection("mobs");
        Set<String> result = new LinkedHashSet<>();
        if (section == null) {
            return result;
        }
        for (String key : section.getKeys(false)) {
            result.add(key.toUpperCase(Locale.ROOT));
        }
        return result;
    }

    public boolean isMobEnabled(String mob) {
        if (mob == null || isBlacklisted(mob)) {
            return false;
        }
        String path = "mobs." + mob.toUpperCase(Locale.ROOT) + ".enabled";
        return config.contains(path) && config.getBoolean(path, false);
    }

    public int getRequiredKills(String mob) {
        String path = "mobs." + mob.toUpperCase(Locale.ROOT) + ".required-kills";
        if (!config.contains(path)) {
            return getDefaultRequiredKills();
        }
        return Math.max(1, config.getInt(path, getDefaultRequiredKills()));
    }

    public double getHealthOverride(String mob) {
        String path = "mobs." + mob.toUpperCase(Locale.ROOT) + ".health-override";
        return config.getDouble(path, -1);
    }

    public int getAbilityCooldownSeconds(String mob) {
        String path = "mobs." + mob.toUpperCase(Locale.ROOT) + ".ability-cooldown-seconds";
        if (!config.contains(path)) {
            return getDefaultAbilityCooldownSeconds();
        }
        return Math.max(0, config.getInt(path, getDefaultAbilityCooldownSeconds()));
    }

    // ---- Verkleidung ------------------------------------------------------------------------

    public boolean isReplaceSounds() {
        return config.getBoolean("disguise.replace-sounds", true);
    }

    public boolean isViewSelfDisguise() {
        return config.getBoolean("disguise.view-self-disguise", true);
    }

    public boolean isModifyBoundingBox() {
        return config.getBoolean("disguise.modify-bounding-box", false);
    }

    public boolean isScaleToMobSize() {
        return config.getBoolean("disguise.scale-to-mob-size", true);
    }

    public boolean isHideNametag() {
        return config.getBoolean("disguise.hide-nametag", true);
    }

    public boolean isPacketEventsVersionCheckWarnOnly() {
        return config.getBoolean("packetevents-version-check.warn-only", true);
    }

    // ---- Zusatz-Commands ----------------------------------------------------------------

    public boolean isReadmeCommandEnabled() {
        return config.getBoolean("commands.readme-enabled", true);
    }

    public boolean isRulesCommandEnabled() {
        return config.getBoolean("commands.rules-enabled", true);
    }
}
