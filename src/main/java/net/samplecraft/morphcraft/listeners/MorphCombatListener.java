package net.samplecraft.morphcraft.listeners;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.disguise.MobProfileRegistry;
import net.samplecraft.morphcraft.disguise.MobProfileRegistry.MobProfile;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffect;

/**
 * Manche Mobs (Husk, Cave Spider, Bee, Wither Skeleton, ...) haben laut MobProfileRegistry keine
 * per Shift+Klick auslösbare aktive Fähigkeit, sondern lösen ihren Effekt automatisch beim
 * Zuschlagen aus (analog zum echten Vanilla-Verhalten dieser Mobs).
 */
public class MorphCombatListener implements Listener {

    private final MorphCraft plugin;

    public MorphCombatListener(MorphCraft plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!plugin.getConfigManager().isPluginEnabled()) {
            return;
        }
        if (!(event.getDamager() instanceof Player attacker)) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        if (!plugin.getDisguiseService().isMorphed(attacker)) {
            return;
        }

        String mob = plugin.getPlayerDataManager().getOrCreate(attacker).getCurrentDisguise();
        if (mob == null) {
            return;
        }

        MobProfile profile = MobProfileRegistry.get(mob);
        if (!profile.hasOnHitEffect()) {
            return;
        }

        victim.addPotionEffect(new PotionEffect(profile.onHitEffect(), profile.onHitDurationTicks(), profile.onHitAmplifier()));
    }
}
