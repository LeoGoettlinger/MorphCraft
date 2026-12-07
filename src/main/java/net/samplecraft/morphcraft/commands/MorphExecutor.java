package net.samplecraft.morphcraft.commands;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.MorphMode;
import net.samplecraft.morphcraft.data.PlayerMorphData;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zentrale, wiederverwendbare Morph-Logik. Sowohl /morph als auch das /morphmenu-GUI rufen
 * ausschließlich diese Klasse auf, damit Berechtigungs-, Cooldown- und Zustandsprüfungen
 * an genau einer Stelle gepflegt werden.
 */
public class MorphExecutor {

    private final MorphCraft plugin;
    private final Map<UUID, Long> morphCooldowns = new ConcurrentHashMap<>();

    public MorphExecutor(MorphCraft plugin) {
        this.plugin = plugin;
    }

    /** Liefert den Mob-Namen, der bei einem /morph-Aufruf aktuell als Ziel gelten würde (für Nachrichten/GUI). */
    public String resolvedTargetMob(Player player, String rawMob) {
        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(player);
        if (data.isAllMobsBypass() && rawMob != null && !rawMob.isBlank()) {
            return rawMob.toUpperCase(Locale.ROOT);
        }
        if (plugin.getConfigManager().getMode() == MorphMode.RANDOM) {
            return data.getAssignedMob();
        }
        return rawMob == null ? null : rawMob.toUpperCase(Locale.ROOT);
    }

    public MorphResult attemptMorph(Player player, String rawMob) {
        if (!plugin.getConfigManager().isPluginEnabled()) {
            return MorphResult.PLUGIN_DISABLED;
        }
        if (!plugin.getConfigManager().isWorldAllowed(player.getWorld().getName())) {
            return MorphResult.WRONG_WORLD;
        }

        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(player);
        MorphMode mode = plugin.getConfigManager().getMode();
        boolean bypass = data.isAllMobsBypass();
        String targetMob;

        if (bypass && rawMob != null && !rawMob.isBlank()) {
            // /morphadmin allmobs aktiv: freie Mob-Wahl unabhängig vom Server-Modus.
            targetMob = rawMob.toUpperCase(Locale.ROOT);
        } else if (mode == MorphMode.RANDOM) {
            targetMob = data.getAssignedMob();
            if (targetMob == null) {
                return MorphResult.NO_ASSIGNED_MOB;
            }
        } else {
            if (rawMob == null || rawMob.isBlank()) {
                return MorphResult.UNKNOWN_MOB;
            }
            targetMob = rawMob.toUpperCase(Locale.ROOT);
            if (!bypass && !isLegitimatelyUnlocked(player, data, targetMob)) {
                return MorphResult.NOT_UNLOCKED;
            }
        }

        if (!plugin.getConfigManager().isMobEnabled(targetMob)) {
            return MorphResult.MOB_DISABLED;
        }
        if (!canMorphInto(player, targetMob, bypass)) {
            return MorphResult.NO_PERMISSION;
        }
        if (!player.hasPermission("morphcraft.bypasscooldown") && remainingCooldownSeconds(player) > 0) {
            return MorphResult.ON_COOLDOWN;
        }

        // Sauberer Übergang: erst alle Boni/Effekte des BISHERIGEN Morphs entfernen (falls
        // vorhanden), dann die neuen anwenden. Verhindert, dass sich Attribut-Modifikatoren
        // mehrerer Mobs beim direkten Mob-zu-Mob-Wechsel (ohne zwischenzeitliches /unmorph)
        // aufaddieren.
        plugin.getAbilityManager().removePassive(player);

        boolean success = plugin.getDisguiseService().morph(player, targetMob);
        if (!success) {
            return MorphResult.UNKNOWN_MOB;
        }

        plugin.getAbilityManager().applyPassive(player, targetMob);
        plugin.getAbilityManager().playTransitionEffect(player);
        double healthOverride = plugin.getConfigManager().getHealthOverride(targetMob);
        if (healthOverride > 0) {
            plugin.getAbilityManager().applyHealthOverride(player, healthOverride);
        }
        plugin.getPlayerDataManager().setCurrentDisguise(player.getUniqueId(), targetMob);
        morphCooldowns.put(player.getUniqueId(), System.currentTimeMillis());

        plugin.getMessageManager().sendActionBar(player, "morph.success-actionbar", Map.of("mob", targetMob));
        return MorphResult.SUCCESS;
    }

    public void unmorph(Player player) {
        plugin.getDisguiseService().unmorph(player);
        plugin.getAbilityManager().removePassive(player);
        plugin.getAbilityManager().playTransitionEffect(player);
        plugin.getPlayerDataManager().setCurrentDisguise(player.getUniqueId(), null);
        plugin.getMessageManager().sendActionBar(player, "unmorph.success-actionbar", Map.of());
    }

    /**
     * Prüft, ob ein Mob für den Spieler nach den NORMALEN Regeln (ohne /morphadmin
     * allmobs-Bypass) zugänglich wäre. Wird von /morphadmin allmobs beim Deaktivieren genutzt,
     * um eine nur per Bypass erreichte, nicht mehr legitime Verkleidung zu beenden.
     */
    public boolean isLegitimatelyUnlocked(Player player, PlayerMorphData data, String mob) {
        if (plugin.getConfigManager().getMode() == MorphMode.RANDOM) {
            return mob.equalsIgnoreCase(data.getAssignedMob());
        }
        boolean unlockBypass = player.hasPermission("morphcraft.bypasskill." + mob.toLowerCase(Locale.ROOT))
                || player.hasPermission("morphcraft.bypasskill.*");
        return unlockBypass || data.hasUnlocked(mob);
    }

    /** Entmorpht den Spieler, falls seine aktuelle Verkleidung nur durch den allmobs-Bypass zustande kam. */
    public void revertIfNoLongerLegitimate(Player player) {
        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(player);
        String current = data.getCurrentDisguise();
        if (current != null && !isLegitimatelyUnlocked(player, data, current)) {
            unmorph(player);
        }
    }

    public long remainingCooldownSeconds(Player player) {
        Long last = morphCooldowns.get(player.getUniqueId());
        if (last == null) {
            return 0;
        }
        long cooldownMillis = plugin.getConfigManager().getDefaultMorphCooldownSeconds() * 1000L;
        long remaining = cooldownMillis - (System.currentTimeMillis() - last);
        return remaining <= 0 ? 0 : (long) Math.ceil(remaining / 1000.0);
    }

    private boolean canMorphInto(Player player, String mob, boolean bypass) {
        if (bypass || player.isOp()) {
            return true;
        }
        String node = "morphcraft.into." + mob.toLowerCase(Locale.ROOT);
        return player.hasPermission(node) || player.hasPermission("morphcraft.into.*");
    }
}
