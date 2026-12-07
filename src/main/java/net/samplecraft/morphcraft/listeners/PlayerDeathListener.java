package net.samplecraft.morphcraft.listeners;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.MorphMode;
import net.samplecraft.morphcraft.data.PlayerMorphData;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.HashMap;
import java.util.Map;

public class PlayerDeathListener implements Listener {

    private final MorphCraft plugin;

    public PlayerDeathListener(MorphCraft plugin) {
        this.plugin = plugin;
    }

    /** KILL_UNLOCK-Modus: schaltet den getöteten Mob-Typ für den Spieler-Killer frei. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMobDeath(EntityDeathEvent event) {
        if (plugin.getConfigManager().getMode() != MorphMode.KILL_UNLOCK) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim instanceof Player) {
            return; // Spieler-Tode werden separat in onPlayerDeath behandelt.
        }
        Player killer = victim.getKiller();
        if (killer == null) {
            return;
        }

        String mob = victim.getType().name();
        if (!plugin.getConfigManager().isMobEnabled(mob)) {
            return;
        }

        PlayerMorphData data = plugin.getPlayerDataManager().getOrCreate(killer);
        if (data.hasUnlocked(mob)) {
            return;
        }

        int required = plugin.getConfigManager().getRequiredKills(mob);
        int soFar = data.incrementKillProgress(mob);
        if (soFar < required) {
            plugin.getPlayerDataManager().save();
            return;
        }

        plugin.getPlayerDataManager().unlockMob(killer.getUniqueId(), mob);
        plugin.getMessageManager().send(killer, "kill-unlock.unlocked", Map.of("mob", mob));
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        String activeDisguise = plugin.getPlayerDataManager().getOrCreate(victim).getCurrentDisguise();

        if (activeDisguise != null) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("victim", victim.getName());
            placeholders.put("killer", victim.getKiller() != null ? victim.getKiller().getName() : "-");
            placeholders.put("killerMob", activeDisguise);
            // Ersetzt die vanilla Death-Message durch unsere morph-bezogene Variante (broadcast).
            event.deathMessage(plugin.getMessageManager().get("death.message-default", placeholders));
        }

        if (plugin.getConfigManager().isUnmorphOnDeath() && plugin.getDisguiseService().isMorphed(victim)) {
            plugin.getDisguiseService().unmorph(victim);
            plugin.getAbilityManager().removePassive(victim);
            plugin.getPlayerDataManager().setCurrentDisguise(victim.getUniqueId(), null);
        }
    }
}
