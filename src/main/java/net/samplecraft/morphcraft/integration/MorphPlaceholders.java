package net.samplecraft.morphcraft.integration;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.data.PlayerMorphData;
import net.samplecraft.morphcraft.disguise.AbilityManager;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Stellt PlaceholderAPI-Platzhalter bereit (nutzbar in Scoreboards, TAB-Listen, Chat-Formaten, ...):
 *
 * %morphcraft_mode%              - aktueller globaler Modus (RANDOM/KILL_UNLOCK)
 * %morphcraft_is_morphed%        - true/false
 * %morphcraft_current_mob%       - aktuell aktive Verkleidung, oder "-"
 * %morphcraft_assigned_mob%      - im RANDOM-Modus zugewiesenes Mob, oder "-"
 * %morphcraft_unlocked_count%    - Anzahl freigeschalteter Mobs (KILL_UNLOCK-Modus)
 * %morphcraft_unlocked_list%     - kommagetrennte Liste freigeschalteter Mobs
 * %morphcraft_has_ability%       - true/false, ob das aktuelle Mob eine aktive Fähigkeit hat
 * %morphcraft_ability_cooldown%  - verbleibende Sekunden bis die aktive Fähigkeit wieder nutzbar ist
 * %morphcraft_morph_cooldown%    - verbleibende Sekunden bis /morph wieder nutzbar ist
 * %morphcraft_max_mob_intensity% - aktuell konfigurierte random-mode.max-mob-intensity
 * %morphcraft_power_multiplier%  - aktuell konfigurierter abilities.power-multiplier
 */
public class MorphPlaceholders extends PlaceholderExpansion {

    private final MorphCraft plugin;

    public MorphPlaceholders(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "morphcraft";
    }

    @Override
    public String getAuthor() {
        return "SampleCraft";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) {
            return "";
        }
        PlayerMorphData data = plugin.getPlayerDataManager().get(player.getUniqueId());
        String currentMob = data != null ? data.getCurrentDisguise() : null;

        return switch (params.toLowerCase(Locale.ROOT)) {
            case "mode" -> plugin.getConfigManager().getMode().name();
            case "is_morphed" -> String.valueOf(plugin.getDisguiseService().isMorphed(player));
            case "current_mob" -> currentMob != null ? currentMob : "-";
            case "assigned_mob" -> data != null && data.getAssignedMob() != null ? data.getAssignedMob() : "-";
            case "unlocked_count" -> String.valueOf(data != null ? data.getUnlockedMobs().size() : 0);
            case "unlocked_list" -> data != null && !data.getUnlockedMobs().isEmpty()
                    ? String.join(", ", data.getUnlockedMobs()) : "-";
            case "has_ability" -> String.valueOf(currentMob != null && AbilityManager.hasActiveAbility(currentMob));
            case "ability_cooldown" -> currentMob != null
                    ? String.valueOf(plugin.getAbilityManager().getRemainingCooldownSeconds(player, currentMob)) : "0";
            case "morph_cooldown" -> String.valueOf(plugin.getMorphExecutor().remainingCooldownSeconds(player));
            case "max_mob_intensity" -> plugin.getConfigManager().getMaxMobIntensity().name();
            case "power_multiplier" -> String.valueOf(plugin.getConfigManager().getAbilityPowerMultiplier());
            default -> null;
        };
    }
}
