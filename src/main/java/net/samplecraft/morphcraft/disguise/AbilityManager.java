package net.samplecraft.morphcraft.disguise;

import net.samplecraft.morphcraft.MorphCraft;
import net.samplecraft.morphcraft.config.ConfigManager;
import net.samplecraft.morphcraft.disguise.MobProfileRegistry.MobProfile;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.LlamaSpit;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.WitherSkull;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Setzt/entfernt passive Fähigkeiten (Attribute + PotionEffects, je nach MobProfileRegistry)
 * beim Morphen/Entmorphen und behandelt aktive Fähigkeiten (Shift + Linksklick).
 *
 * Bewusste Design-Entscheidung: Bewegungsgeschwindigkeit, Angriffsschaden, Rückstoß-Resistenz,
 * Fallschaden-Immunität und Wasser-Beweglichkeit laufen über echte Attribute (org.bukkit.attribute),
 * nicht über PotionEffects - das ist präziser, kollidiert nicht mit echten Tränken des Spielers und
 * verursacht keinen Partikel-/Symbol-Spam im Inventar. Dinge, die es nur als PotionEffect gibt
 * (Wasseratmung, Feuerresistenz, Nachtsicht, Regeneration, Sprunghöhe für einen zweibeinigen
 * Spieler) bleiben PotionEffects.
 */
public class AbilityManager {

    private static final NamespacedKey KEY_SPEED = new NamespacedKey("morphcraft", "speed");
    private static final NamespacedKey KEY_ATTACK = new NamespacedKey("morphcraft", "attack");
    private static final NamespacedKey KEY_KNOCKBACK_RES = new NamespacedKey("morphcraft", "knockback_resistance");
    private static final NamespacedKey KEY_FALL_MULT = new NamespacedKey("morphcraft", "fall_damage_multiplier");
    private static final NamespacedKey KEY_SAFE_FALL = new NamespacedKey("morphcraft", "safe_fall_distance");
    private static final NamespacedKey KEY_WATER_EFF = new NamespacedKey("morphcraft", "water_movement_efficiency");
    private static final NamespacedKey KEY_FLY_SPEED = new NamespacedKey("morphcraft", "flying_speed");
    private static final NamespacedKey KEY_HEALTH_OVERRIDE = new NamespacedKey("morphcraft", "health_override");

    private static final PotionEffectType[] MANAGED_POTION_EFFECTS = {
            PotionEffectType.WATER_BREATHING, PotionEffectType.FIRE_RESISTANCE, PotionEffectType.NIGHT_VISION,
            PotionEffectType.REGENERATION, PotionEffectType.JUMP_BOOST
    };

    private static final double ABILITY_RANGE = 24.0;
    private static final double ENDERMAN_TELEPORT_DISTANCE = 8.0;
    private static final double CHARGE_RADIUS = 2.2;

    private final MorphCraft plugin;
    private final ConfigManager configManager;
    private final Map<UUID, Long> lastAbilityUse = new ConcurrentHashMap<>();
    // Merkt sich, wessen Flugfähigkeit WIR gesetzt haben - damit removePassive() nicht versehentlich
    // eine Flugberechtigung wegnimmt, die z. B. ein anderes Plugin (Kit, Fly-Command, ...) unabhängig
    // von MorphCraft gewährt hat.
    private final java.util.Set<UUID> flightGrantedByUs = java.util.concurrent.ConcurrentHashMap.newKeySet();
    // Existing vanilla/plugin potion effects are preserved while MorphCraft temporarily
    // overrides managed effects, then restored with their elapsed duration deducted.
    private final Map<UUID, Map<PotionEffectType, TimedPotionEffect>> originalPotionEffects = new ConcurrentHashMap<>();

    public AbilityManager(MorphCraft plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public static boolean hasActiveAbility(String mob) {
        return MobProfileRegistry.get(mob).activeAbility() != ActiveAbility.NONE;
    }

    private double power() {
        return Math.max(0.0, configManager.getAbilityPowerMultiplier());
    }

    // =====================================================================================
    // Passive
    // =====================================================================================

    public void applyPassive(Player player, String mob) {
        originalPotionEffects.computeIfAbsent(player.getUniqueId(), ignored -> {
            Map<PotionEffectType, TimedPotionEffect> snapshot = new java.util.HashMap<>();
            for (PotionEffectType type : MANAGED_POTION_EFFECTS) {
                PotionEffect current = player.getPotionEffect(type);
                if (current != null) {
                    snapshot.put(type, new TimedPotionEffect(current, System.currentTimeMillis()));
                }
            }
            return snapshot;
        });
        MobProfile profile = MobProfileRegistry.get(mob);
        double power = power();

        if (profile.isFlight()) {
            player.setAllowFlight(true);
            flightGrantedByUs.add(player.getUniqueId());
            addModifier(player, Attribute.GENERIC_FLYING_SPEED, KEY_FLY_SPEED, 0.02, AttributeModifier.Operation.ADD_NUMBER);
        }
        if (profile.speedBonus() > 0) {
            addModifier(player, Attribute.GENERIC_MOVEMENT_SPEED, KEY_SPEED,
                    profile.speedBonus() * power, AttributeModifier.Operation.ADD_SCALAR);
        }
        if (profile.attackBonus() > 0) {
            addModifier(player, Attribute.GENERIC_ATTACK_DAMAGE, KEY_ATTACK,
                    profile.attackBonus() * power, AttributeModifier.Operation.ADD_NUMBER);
        }
        if (profile.knockbackResistanceBonus() > 0) {
            double amount = Math.min(1.0, profile.knockbackResistanceBonus() * power);
            addModifier(player, Attribute.GENERIC_KNOCKBACK_RESISTANCE, KEY_KNOCKBACK_RES,
                    amount, AttributeModifier.Operation.ADD_NUMBER);
        }
        if (profile.isFallImmune()) {
            addModifier(player, Attribute.GENERIC_FALL_DAMAGE_MULTIPLIER, KEY_FALL_MULT,
                    -1.0, AttributeModifier.Operation.ADD_SCALAR);
            addModifier(player, Attribute.GENERIC_SAFE_FALL_DISTANCE, KEY_SAFE_FALL,
                    1000, AttributeModifier.Operation.ADD_NUMBER);
        }
        if (profile.isAquatic()) {
            addModifier(player, Attribute.GENERIC_WATER_MOVEMENT_EFFICIENCY, KEY_WATER_EFF,
                    1.0, AttributeModifier.Operation.ADD_NUMBER);
            player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, Integer.MAX_VALUE, 0, true, false, true));
        }
        for (PotionEffectType type : profile.extraEffects()) {
            int amplifier = scaledAmplifier(defaultAmplifierFor(type), power);
            player.addPotionEffect(new PotionEffect(type, Integer.MAX_VALUE, amplifier, true, false, true));
        }
    }

    /**
     * Setzt health-override additiv über einen eigenen AttributeModifier statt die Basis direkt
     * zu überschreiben (setBaseValue) - dadurch kollidiert MorphCraft nicht mit anderen Plugins
     * oder Effekten, die ebenfalls die MAX_HEALTH-Basis verändern; beim Entfernen bekommt der
     * Spieler exakt seinen vorherigen Wert zurück, egal was der war.
     */
    public void applyHealthOverride(Player player, double overrideValue) {
        AttributeInstance instance = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (instance == null || overrideValue <= 0) {
            return;
        }
        instance.removeModifier(KEY_HEALTH_OVERRIDE);
        double delta = overrideValue - instance.getValue();
        instance.addModifier(new AttributeModifier(KEY_HEALTH_OVERRIDE, delta, AttributeModifier.Operation.ADD_NUMBER));
        if (player.getHealth() > instance.getValue()) {
            player.setHealth(instance.getValue());
        }
    }

    public void removeHealthOverride(Player player) {
        AttributeInstance instance = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (instance != null) {
            instance.removeModifier(KEY_HEALTH_OVERRIDE);
        }
    }

    public void removePassive(Player player) {
        boolean creativeOrSpectator = player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR;
        if (!creativeOrSpectator && flightGrantedByUs.remove(player.getUniqueId())) {
            player.setAllowFlight(false);
            player.setFlying(false);
        }

        removeModifier(player, Attribute.GENERIC_FLYING_SPEED, KEY_FLY_SPEED);
        removeModifier(player, Attribute.GENERIC_MOVEMENT_SPEED, KEY_SPEED);
        removeModifier(player, Attribute.GENERIC_ATTACK_DAMAGE, KEY_ATTACK);
        removeModifier(player, Attribute.GENERIC_KNOCKBACK_RESISTANCE, KEY_KNOCKBACK_RES);
        removeModifier(player, Attribute.GENERIC_FALL_DAMAGE_MULTIPLIER, KEY_FALL_MULT);
        removeModifier(player, Attribute.GENERIC_SAFE_FALL_DISTANCE, KEY_SAFE_FALL);
        removeModifier(player, Attribute.GENERIC_WATER_MOVEMENT_EFFICIENCY, KEY_WATER_EFF);
        removeHealthOverride(player);

        Map<PotionEffectType, TimedPotionEffect> previousEffects = originalPotionEffects.remove(player.getUniqueId());
        if (previousEffects != null) {
            for (PotionEffectType type : MANAGED_POTION_EFFECTS) {
                player.removePotionEffect(type);
                TimedPotionEffect previous = previousEffects.get(type);
                if (previous != null) {
                    PotionEffect original = previous.effect();
                    int remainingTicks = original.getDuration();
                    if (remainingTicks != Integer.MAX_VALUE) {
                        long elapsedTicks = Math.max(0L, (System.currentTimeMillis() - previous.capturedAtMillis()) / 50L);
                        remainingTicks = (int) Math.max(0L, remainingTicks - elapsedTicks);
                    }
                    if (remainingTicks > 0) {
                        player.addPotionEffect(new PotionEffect(type, remainingTicks, original.getAmplifier(),
                                original.isAmbient(), original.hasParticles(), original.hasIcon()));
                    }
                }
            }
        }
    }

    private record TimedPotionEffect(PotionEffect effect, long capturedAtMillis) {}

    /** Kleiner Partikel-/Sound-Übergang beim Morphen bzw. Entmorphen (rein kosmetisch). */
    public void playTransitionEffect(Player player) {
        Location loc = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.POOF, loc, 25, 0.4, 0.6, 0.4, 0.02);
        player.getWorld().playSound(loc, Sound.ENTITY_EVOKER_CAST_SPELL, 0.6f, 1.4f);
    }

    private int defaultAmplifierFor(PotionEffectType type) {
        return type.equals(PotionEffectType.JUMP_BOOST) ? 1 : 0;
    }

    private int scaledAmplifier(int base, double power) {
        return Math.max(0, (int) Math.round(base * power));
    }

    private void addModifier(Player player, Attribute attribute, NamespacedKey key, double amount, AttributeModifier.Operation op) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(key);
        instance.addModifier(new AttributeModifier(key, amount, op));
    }

    private void removeModifier(Player player, Attribute attribute, NamespacedKey key) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(key);
        }
    }

    // =====================================================================================
    // Aktive Fähigkeiten (Shift + Linksklick)
    // =====================================================================================

    public boolean triggerActive(Player player, String mob) {
        MobProfile profile = MobProfileRegistry.get(mob);
        ActiveAbility ability = profile.activeAbility();
        if (ability == ActiveAbility.NONE) {
            return false;
        }
        if (!player.hasPermission("morphcraft.bypasscooldown") && isOnCooldown(player, mob)) {
            return false;
        }

        double power = power();
        switch (ability) {
            case TELEPORT -> teleportEnderman(player);
            case EXPLODE -> explodeCreeper(player, power);
            case FIREBALL_SMALL -> shootFireball(player, false);
            case FIREBALL_LARGE -> shootFireball(player, true);
            case SHOOT_ARROW -> shootArrow(player, null, 0);
            case SHOOT_ARROW_SLOWNESS -> shootArrow(player, PotionEffectType.SLOWNESS, 1);
            case SHOOT_ARROW_POISON -> shootArrow(player, PotionEffectType.POISON, 0);
            case CHARGE_KNOCKBACK -> chargeKnockback(player, power);
            case LEVITATE_TARGET -> applyEffectToLookTarget(player, PotionEffectType.LEVITATION, 1, 60);
            case POISON_TARGET -> applyEffectToLookTarget(player, PotionEffectType.POISON, 0, 100);
            case MINING_FATIGUE_PULSE -> pulseNearby(player, PotionEffectType.MINING_FATIGUE, 1, 100, power);
            case WEB_SHOT -> webShot(player);
            case SUMMON_FANGS -> summonFangs(player);
            case LASER_BEAM -> laserBeam(player, power);
            case SONIC_BOOM -> sonicBoom(player, power);
            case WITHER_SKULL -> shootWitherSkull(player);
            case SPIT -> shootSpit(player);
            case SNOWBALL -> shootSnowball(player);
            case POISON_BURST_SELF -> pulseNearby(player, PotionEffectType.POISON, 0, 100, power);
            case NONE -> {
                return false;
            }
        }

        lastAbilityUse.put(player.getUniqueId(), System.currentTimeMillis());
        return true;
    }

    private boolean isOnCooldown(Player player, String mob) {
        return getRemainingCooldownSeconds(player, mob) > 0;
    }

    public long getRemainingCooldownSeconds(Player player, String mob) {
        Long last = lastAbilityUse.get(player.getUniqueId());
        if (last == null) {
            return 0;
        }
        double effectiveCooldown = configManager.getAbilityCooldownSeconds(mob) / Math.max(0.1, power());
        long cooldownMillis = (long) (effectiveCooldown * 1000L);
        long remaining = cooldownMillis - (System.currentTimeMillis() - last);
        return remaining <= 0 ? 0 : (long) Math.ceil(remaining / 1000.0);
    }

    public void clearCooldown(Player player) {
        lastAbilityUse.remove(player.getUniqueId());
    }

    // ---- Einzelne Fähigkeits-Implementierungen -----------------------------------------

    private void teleportEnderman(Player player) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();
        Location safe = scanForwardSafeLocation(eye, direction, ENDERMAN_TELEPORT_DISTANCE);

        player.getWorld().spawnParticle(Particle.PORTAL, player.getLocation(), 40, 0.3, 0.5, 0.3, 0.1);
        player.teleport(safe);
        player.getWorld().spawnParticle(Particle.PORTAL, safe, 40, 0.3, 0.5, 0.3, 0.1);
        player.getWorld().playSound(safe, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
    }

    /**
     * Tastet sich in kleinen Schritten von "from" in "direction" bis maximal "maxDistance" vor
     * und gibt die letzte begehbare Position (frei bei Fuß- UND Kopfhöhe) VOR der ersten
     * Blockade zurück. Sobald ein solider Block erkannt wird, bricht die Suche sofort ab, statt
     * "dahinter" weiterzusuchen - genau das verhinderte vorher ein Teleportieren durch dünne
     * Wände (die Ziel-Suche lief früher rückwärts vom Fernpunkt aus und fand dabei manchmal
     * eine offene Stelle direkt hinter einer Wand).
     */
    private Location scanForwardSafeLocation(Location from, Vector direction, double maxDistance) {
        Location lastSafe = from.clone();
        double step = 0.5;

        for (double travelled = step; travelled <= maxDistance; travelled += step) {
            Location cursor = from.clone().add(direction.clone().multiply(travelled));
            boolean feetSolid = cursor.getBlock().getType().isSolid();
            boolean headSolid = cursor.clone().add(0, 1, 0).getBlock().getType().isSolid();

            if (feetSolid || headSolid) {
                break; // Blockade erreicht - NICHT weitersuchen, letzte freie Stelle davor gilt.
            }
            lastSafe = cursor;
        }

        lastSafe.setYaw(from.getYaw());
        lastSafe.setPitch(from.getPitch());
        return lastSafe;
    }

    private void explodeCreeper(Player player, double power) {
        boolean blockDamage = plugin.getConfig().getBoolean("mobs.CREEPER.explosion-block-damage", false);
        float basePower = 2.5f;
        float scaledPower = (float) Math.min(6.0, basePower * power);
        player.getWorld().createExplosion(player.getLocation(), scaledPower, false, blockDamage, player);
    }

    private void shootFireball(Player player, boolean large) {
        Location origin = player.getEyeLocation();
        Vector direction = origin.getDirection();

        Fireball fireball = large
                ? player.getWorld().spawn(origin, LargeFireball.class)
                : player.getWorld().spawn(origin, SmallFireball.class);
        fireball.setShooter(player);
        fireball.setDirection(direction);
        fireball.setVelocity(direction.multiply(1.2));
        fireball.setIsIncendiary(large);
    }

    private void shootArrow(Player player, PotionEffectType tippedEffect, int amplifier) {
        Location origin = player.getEyeLocation();
        Arrow arrow = player.getWorld().spawnArrow(origin, origin.getDirection(), 2.2f, 6f);
        arrow.setShooter(player);
        if (tippedEffect != null) {
            arrow.addCustomEffect(new PotionEffect(tippedEffect, 100, amplifier), true);
        }
    }

    private void chargeKnockback(Player player, double power) {
        Vector direction = player.getLocation().getDirection().setY(0).normalize();
        double dashStrength = Math.min(1.8, 1.2 * Math.max(0.5, power));

        if (!isLavaAhead(player, direction, 2.5)) {
            double verticalBoost = Math.min(0.3, 0.15 * Math.max(0.5, power));
            player.setVelocity(direction.clone().multiply(dashStrength).setY(verticalBoost));
        }
        // Bei Lava direkt voraus: kein Vorwärts-Dash (Spieler wird nicht hineingeschleudert),
        // die Fläche-Wirkung auf nahe Gegner unten passiert trotzdem noch.
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1f, 1f);

        for (Entity nearby : player.getNearbyEntities(CHARGE_RADIUS, CHARGE_RADIUS, CHARGE_RADIUS)) {
            if (nearby instanceof LivingEntity living && !nearby.equals(player)) {
                living.damage(3.0 * power, player);
                Vector knock = living.getLocation().toVector().subtract(player.getLocation().toVector())
                        .normalize().setY(0.3).multiply(1.4 * power);
                living.setVelocity(living.getVelocity().add(knock));
            }
        }
    }

    /** Verhindert, dass Ladeangriffe (Goat/Hoglin/Ravager/...) den Spieler direkt in Lava schleudern. */
    private boolean isLavaAhead(Player player, Vector direction, double checkDistance) {
        Location check = player.getLocation().add(direction.clone().multiply(checkDistance));
        return check.getBlock().getType() == Material.LAVA
                || check.clone().add(0, -1, 0).getBlock().getType() == Material.LAVA;
    }

    private void applyEffectToLookTarget(Player player, PotionEffectType type, int amplifier, int durationTicks) {
        LivingEntity target = getLookTarget(player);
        if (target != null) {
            target.addPotionEffect(new PotionEffect(type, durationTicks, amplifier));
            target.getWorld().spawnParticle(Particle.WITCH, target.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.02);
        }
    }

    private void pulseNearby(Player player, PotionEffectType type, int amplifier, int durationTicks, double power) {
        int scaledAmplifier = Math.max(0, (int) Math.round(amplifier * power));
        player.getWorld().spawnParticle(Particle.POOF, player.getLocation(), 30, 1.0, 0.6, 1.0, 0.03);
        for (Entity nearby : player.getNearbyEntities(4, 3, 4)) {
            if (nearby instanceof Player other && !other.equals(player)) {
                other.addPotionEffect(new PotionEffect(type, durationTicks, scaledAmplifier));
            }
        }
    }

    private void webShot(Player player) {
        LivingEntity entityTarget = getLookTarget(player);
        Location target = entityTarget != null ? entityTarget.getLocation() : rayTraceBlockLocation(player);
        if (target == null) {
            return;
        }
        if (target.getBlock().getType() == Material.AIR) {
            target.getBlock().setType(Material.COBWEB);
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (target.getBlock().getType() == Material.COBWEB) {
                    target.getBlock().setType(Material.AIR);
                }
            }, 20L * 8);
        }
    }

    private void summonFangs(Player player) {
        Location origin = player.getLocation();
        Vector direction = origin.getDirection().setY(0).normalize();
        for (int i = 1; i <= 4; i++) {
            Location fangLoc = origin.clone().add(direction.clone().multiply(i * 1.5));
            fangLoc.setY(fangLoc.getWorld().getHighestBlockYAt(fangLoc) + 1);
            EvokerFangs fangs = player.getWorld().spawn(fangLoc, EvokerFangs.class);
            fangs.setOwner(player);
        }
    }

    private void laserBeam(Player player, double power) {
        LivingEntity target = getLookTarget(player);
        if (target == null) {
            return;
        }
        Location start = player.getEyeLocation();
        Location end = target.getLocation().add(0, target.getHeight() / 2.0, 0);
        Vector step = end.toVector().subtract(start.toVector()).normalize().multiply(0.5);
        Location cursor = start.clone();
        double distance = start.distance(end);
        for (double travelled = 0; travelled < distance; travelled += 0.5) {
            player.getWorld().spawnParticle(Particle.END_ROD, cursor, 1, 0, 0, 0, 0);
            cursor.add(step);
        }
        target.damage(4.0 * power, player);
        player.getWorld().playSound(start, Sound.ENTITY_GUARDIAN_ATTACK, 1f, 1f);
    }

    private void sonicBoom(Player player, double power) {
        Location start = player.getEyeLocation();
        Vector direction = start.getDirection();
        player.getWorld().spawnParticle(Particle.SONIC_BOOM, start.clone().add(direction), 1, 0, 0, 0, 0);
        player.getWorld().playSound(start, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.5f, 1f);

        RayTraceResult trace = player.getWorld().rayTraceEntities(start, direction, ABILITY_RANGE,
                entity -> entity instanceof LivingEntity && !entity.equals(player));
        if (trace != null && trace.getHitEntity() instanceof LivingEntity target) {
            target.damage(7.0 * power, player);
            Vector knock = direction.clone().setY(0.4).multiply(2.2 * power);
            target.setVelocity(target.getVelocity().add(knock));
        }
    }

    private void shootWitherSkull(Player player) {
        Location origin = player.getEyeLocation();
        WitherSkull skull = player.getWorld().spawn(origin, WitherSkull.class);
        skull.setShooter(player);
        skull.setDirection(origin.getDirection());
        skull.setVelocity(origin.getDirection().multiply(1.3));
    }

    private void shootSpit(Player player) {
        Location origin = player.getEyeLocation();
        LlamaSpit spit = player.getWorld().spawn(origin, LlamaSpit.class);
        spit.setShooter(player);
        spit.setVelocity(origin.getDirection().multiply(1.4));
    }

    private void shootSnowball(Player player) {
        Location origin = player.getEyeLocation();
        Snowball snowball = player.getWorld().spawn(origin, Snowball.class);
        snowball.setShooter(player);
        snowball.setVelocity(origin.getDirection().multiply(1.4));
    }

    private LivingEntity getLookTarget(Player player) {
        RayTraceResult trace = player.getWorld().rayTraceEntities(player.getEyeLocation(),
                player.getEyeLocation().getDirection(), ABILITY_RANGE,
                entity -> entity instanceof LivingEntity && !entity.equals(player));
        if (trace != null && trace.getHitEntity() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    private Location rayTraceBlockLocation(Player player) {
        RayTraceResult trace = player.getWorld().rayTraceBlocks(player.getEyeLocation(),
                player.getEyeLocation().getDirection(), ABILITY_RANGE);
        return trace != null && trace.getHitPosition() != null
                ? trace.getHitPosition().toLocation(player.getWorld())
                : null;
    }
}
