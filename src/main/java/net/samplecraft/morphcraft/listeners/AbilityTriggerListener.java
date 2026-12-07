package net.samplecraft.morphcraft.listeners;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.disguise.AbilityManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Map;

/**
 * Löst die aktive Fähigkeit des aktuellen Morphs per Shift + Linksklick (Schlagen/Interagieren) aus,
 * analog zum Shift+Klick-Prinzip des bekannten iChun-Mod-Vorbilds. Gibt bei aktivem Cooldown eine
 * Actionbar-Rückmeldung mit verbleibender Wartezeit (vorher: stilles Nichtstun ohne Feedback).
 */
public class AbilityTriggerListener implements Listener {

    private final MorphCraft plugin;

    public AbilityTriggerListener(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!plugin.getConfigManager().isPluginEnabled()) {
            return;
        }
        Player player = event.getPlayer();

        if (!player.isSneaking()) {
            return;
        }
        if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) {
            return;
        }
        if (!plugin.getDisguiseService().isMorphed(player)) {
            return;
        }

        String currentDisguise = plugin.getPlayerDataManager().getOrCreate(player).getCurrentDisguise();
        if (currentDisguise == null || !AbilityManager.hasActiveAbility(currentDisguise)) {
            return;
        }

        long remaining = plugin.getAbilityManager().getRemainingCooldownSeconds(player, currentDisguise);
        if (remaining > 0 && !player.hasPermission("morphcraft.bypasscooldown")) {
            plugin.getMessageManager().sendActionBar(player, "ability.cooldown", Map.of("seconds", String.valueOf(remaining)));
            return;
        }

        plugin.getAbilityManager().triggerActive(player, currentDisguise);
    }
}
