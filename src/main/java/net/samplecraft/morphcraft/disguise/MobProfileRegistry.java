package net.samplecraft.morphcraft.disguise;

import org.bukkit.potion.PotionEffectType;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static net.samplecraft.morphcraft.disguise.AbilityIntensity.EXTREME;
import static net.samplecraft.morphcraft.disguise.AbilityIntensity.HIGH;
import static net.samplecraft.morphcraft.disguise.AbilityIntensity.LOW;
import static net.samplecraft.morphcraft.disguise.AbilityIntensity.MEDIUM;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.CHARGE_KNOCKBACK;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.EXPLODE;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.FIREBALL_LARGE;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.FIREBALL_SMALL;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.LASER_BEAM;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.LEVITATE_TARGET;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.MINING_FATIGUE_PULSE;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.NONE;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.POISON_BURST_SELF;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.POISON_TARGET;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SHOOT_ARROW;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SHOOT_ARROW_POISON;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SHOOT_ARROW_SLOWNESS;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SNOWBALL;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SONIC_BOOM;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SPIT;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.SUMMON_FANGS;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.TELEPORT;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.WEB_SHOT;
import static net.samplecraft.morphcraft.disguise.ActiveAbility.WITHER_SKULL;
import static org.bukkit.potion.PotionEffectType.FIRE_RESISTANCE;
import static org.bukkit.potion.PotionEffectType.HUNGER;
import static org.bukkit.potion.PotionEffectType.JUMP_BOOST;
import static org.bukkit.potion.PotionEffectType.NIGHT_VISION;
import static org.bukkit.potion.PotionEffectType.POISON;
import static org.bukkit.potion.PotionEffectType.REGENERATION;
import static org.bukkit.potion.PotionEffectType.WITHER;

/**
 * Zentrales, einmaliges Nachschlagewerk: welche Fähigkeiten/Attribute gehören zu welchem Mob.
 *
 * Deckt den regulären 26.1.2-Mob-Bestand ab (Java Edition). Sehr neue Mobs aus Drops NACH
 * 26.1.2 (z. B. der "Sulfur Cube" aus "Chaos Cubed") sind absichtlich NICHT enthalten, da sie
 * zum Zielzeitpunkt dieses Plugins kein Teil von 26.1.2 sind bzw. LibsDisguises sie zum Zeitpunkt
 * der Erstellung dieses Plugins möglicherweise noch nicht als DisguiseType unterstützt.
 *
 * Einstufung der Fähigkeits-Intensität (siehe AbilityIntensity):
 * LOW    = rein passiv/kosmetisch, kein spürbarer Kampf-/Fähigkeitsvorteil
 * MEDIUM = spürbare aktive Fähigkeit ODER moderater Kampf-/On-Hit-Bonus
 * HIGH   = starke aktive Fähigkeit ODER deutliche Kampf-Boni
 * EXTREME = boss-artig, standardmäßig in config.yml deaktiviert (Admin muss aktiv zustimmen)
 *
 * Server-Admins können jederzeit weitere, hier fehlende (z. B. künftig von LibsDisguises neu
 * unterstützte) Mobs in config.yml unter "mobs:" ergänzen - ohne Eintrag hier bedeutet das
 * lediglich "keine besonderen Fähigkeiten/Attribute", der Mob bleibt aber ganz normal morphbar.
 */
public final class MobProfileRegistry {

    private static final Map<String, MobProfile> PROFILES = new ConcurrentHashMap<>();

    static {
        // ---- Passiv, rein kosmetisch bzw. nur leichte Bewegungs-/Umgebungsvorteile --------
        register("PIG", LOW, NONE, p -> {});
        register("COW", LOW, NONE, p -> {});
        register("MOOSHROOM", LOW, NONE, p -> {});
        register("SHEEP", LOW, NONE, p -> {});
        register("VILLAGER", LOW, NONE, p -> {});
        register("WANDERING_TRADER", LOW, NONE, p -> {});
        register("SNIFFER", LOW, NONE, p -> p.speed(0.1));
        register("PANDA", LOW, NONE, p -> {});
        register("ZOMBIE", LOW, NONE, p -> {});
        register("ZOMBIE_VILLAGER", LOW, NONE, p -> {});
        register("CHICKEN", LOW, NONE, MobProfile::fallImmune);
        register("ARMADILLO", LOW, NONE, p -> p.knockbackResistance(0.15));
        register("CAT", LOW, NONE, p -> p.speed(0.2));
        register("FOX", LOW, NONE, p -> p.speed(0.25).effect(NIGHT_VISION));
        register("WOLF", LOW, NONE, p -> p.speed(0.2));
        register("OCELOT", LOW, NONE, p -> p.speed(0.3));
        register("RABBIT", LOW, NONE, p -> p.effect(JUMP_BOOST));
        register("FROG", LOW, NONE, p -> p.effect(JUMP_BOOST));
        register("SLIME", LOW, NONE, p -> p.effect(JUMP_BOOST));
        register("BAT", LOW, NONE, MobProfile::flight);
        register("PARROT", LOW, NONE, MobProfile::flight);
        register("ALLAY", LOW, NONE, p -> p.flight().speed(0.1));
        register("AXOLOTL", LOW, NONE, p -> p.aquatic().effect(REGENERATION));
        register("HORSE", LOW, NONE, p -> p.speed(0.3));
        register("DONKEY", LOW, NONE, p -> p.speed(0.2));
        register("MULE", LOW, NONE, p -> p.speed(0.25));
        register("SKELETON_HORSE", LOW, NONE, p -> p.speed(0.3));
        register("CAMEL", LOW, NONE, p -> p.speed(0.25).effect(JUMP_BOOST));
        register("TURTLE", LOW, NONE, p -> p.aquatic().knockbackResistance(0.1));
        register("COD", LOW, NONE, MobProfile::aquatic);
        register("SALMON", LOW, NONE, MobProfile::aquatic);
        register("TROPICAL_FISH", LOW, NONE, MobProfile::aquatic);
        register("SQUID", LOW, NONE, MobProfile::aquatic);
        register("GLOW_SQUID", LOW, NONE, MobProfile::aquatic);
        register("TADPOLE", LOW, NONE, MobProfile::aquatic);
        register("DOLPHIN", LOW, NONE, MobProfile::aquatic);
        register("DROWNED", LOW, NONE, MobProfile::aquatic);
        register("STRIDER", LOW, NONE, p -> p.effect(FIRE_RESISTANCE));
        register("SILVERFISH", LOW, NONE, p -> p.speed(0.3));
        register("ENDERMITE", LOW, NONE, p -> p.speed(0.25));
        register("PIGLIN", LOW, NONE, p -> p.speed(0.1));

        // ---- Spürbare aktive Fähigkeit ODER moderater Kampf-/On-Hit-Bonus -----------------
        register("POLAR_BEAR", MEDIUM, NONE, p -> p.aquatic().attack(2.0));
        register("IRON_GOLEM", MEDIUM, NONE, p -> p.attack(4.0).knockbackResistance(0.4));
        register("PUFFERFISH", MEDIUM, POISON_BURST_SELF, MobProfile::aquatic);
        register("BEE", MEDIUM, NONE, p -> p.flight().onHit(POISON, 0, 100));
        register("HUSK", MEDIUM, NONE, p -> p.onHit(HUNGER, 0, 200));
        register("SNOW_GOLEM", MEDIUM, SNOWBALL, p -> {});
        register("LLAMA", MEDIUM, SPIT, p -> p.speed(0.15));
        register("TRADER_LLAMA", MEDIUM, SPIT, p -> p.speed(0.15));
        register("GOAT", MEDIUM, CHARGE_KNOCKBACK, p -> p.effect(JUMP_BOOST));
        register("SPIDER", MEDIUM, WEB_SHOT, p -> p.speed(0.1));
        register("CAVE_SPIDER", MEDIUM, WEB_SHOT, p -> p.speed(0.15).onHit(POISON, 0, 100));
        register("ZOMBIFIED_PIGLIN", MEDIUM, NONE, p -> p.attack(3.0));
        register("VINDICATOR", MEDIUM, NONE, p -> p.attack(3.0));
        register("PILLAGER", MEDIUM, SHOOT_ARROW, p -> {});
        register("VEX", MEDIUM, NONE, MobProfile::flight);
        register("SKELETON", MEDIUM, SHOOT_ARROW, p -> {});
        register("STRAY", MEDIUM, SHOOT_ARROW_SLOWNESS, p -> {});
        register("MAGMA_CUBE", MEDIUM, NONE, p -> p.effect(JUMP_BOOST).effect(FIRE_RESISTANCE));
        register("PHANTOM", MEDIUM, NONE, MobProfile::flight);
        register("BOGGED", MEDIUM, SHOOT_ARROW_POISON, p -> {});

        // ---- Starke aktive Fähigkeit / deutliche Kampf-Boni --------------------------------
        register("CREEPER", HIGH, EXPLODE, p -> {});
        register("BLAZE", HIGH, FIREBALL_SMALL, p -> p.flight().effect(FIRE_RESISTANCE));
        register("GHAST", HIGH, FIREBALL_LARGE, p -> p.flight().effect(FIRE_RESISTANCE));
        register("ENDERMAN", HIGH, TELEPORT, p -> p.attack(2.0));
        register("SHULKER", HIGH, LEVITATE_TARGET, p -> p.knockbackResistance(0.3));
        register("EVOKER", HIGH, SUMMON_FANGS, p -> {});
        register("WITCH", HIGH, POISON_TARGET, p -> {});
        register("HOGLIN", HIGH, CHARGE_KNOCKBACK, p -> p.attack(3.0));
        register("ZOGLIN", HIGH, CHARGE_KNOCKBACK, p -> p.attack(3.0));
        register("RAVAGER", HIGH, CHARGE_KNOCKBACK, p -> p.attack(4.0).knockbackResistance(0.5));
        register("PIGLIN_BRUTE", HIGH, NONE, p -> p.attack(5.0).knockbackResistance(0.2));
        register("GUARDIAN", HIGH, LASER_BEAM, MobProfile::aquatic);
        register("ELDER_GUARDIAN", HIGH, MINING_FATIGUE_PULSE, MobProfile::aquatic);
        register("WITHER_SKELETON", HIGH, NONE, p -> p.attack(4.0).onHit(WITHER, 0, 100));

        // ---- Boss-artig - standardmäßig in config.yml deaktiviert (enabled: false) ---------
        register("WARDEN", EXTREME, SONIC_BOOM, p -> p.attack(6.0).knockbackResistance(0.6));
        register("WITHER", EXTREME, WITHER_SKULL, p -> p.flight().attack(4.0));
        register("ENDER_DRAGON", EXTREME, FIREBALL_LARGE, p -> p.flight().attack(6.0));
        register("GIANT", EXTREME, CHARGE_KNOCKBACK, p -> p.attack(8.0).knockbackResistance(0.5));
    }

    private MobProfileRegistry() {
    }

    private static void register(String mob, AbilityIntensity intensity, ActiveAbility ability,
                                  Consumer<MobProfile> customizer) {
        MobProfile profile = new MobProfile(intensity, ability);
        customizer.accept(profile);
        PROFILES.put(mob.toUpperCase(Locale.ROOT), profile);
    }

    /** Liefert das Profil für einen Mob, oder ein neutrales Standardprofil (keine Boni), falls unbekannt. */
    public static MobProfile get(String mob) {
        if (mob == null) {
            return MobProfile.NEUTRAL;
        }
        return PROFILES.getOrDefault(mob.toUpperCase(Locale.ROOT), MobProfile.NEUTRAL);
    }

    public static boolean isKnown(String mob) {
        return mob != null && PROFILES.containsKey(mob.toUpperCase(Locale.ROOT));
    }

    public static Set<String> knownMobs() {
        return Set.copyOf(PROFILES.keySet());
    }

    /**
     * Fähigkeits-/Attribut-Profil eines einzelnen Mob-Typs. Wird per Fluent-Builder in der
     * statischen Registry oben zusammengestellt und danach nur noch gelesen.
     */
    public static final class MobProfile {

        static final MobProfile NEUTRAL = new MobProfile(LOW, NONE);

        private final AbilityIntensity intensity;
        private final ActiveAbility activeAbility;
        private boolean flight;
        private double speedBonus;
        private double attackBonus;
        private double knockbackResistanceBonus;
        private boolean fallImmune;
        private boolean aquatic;
        private final Set<PotionEffectType> extraEffects = EnumSet.noneOf(PotionEffectType.class);
        private PotionEffectType onHitEffect;
        private int onHitAmplifier;
        private int onHitDurationTicks;

        private MobProfile(AbilityIntensity intensity, ActiveAbility activeAbility) {
            this.intensity = intensity;
            this.activeAbility = activeAbility;
        }

        MobProfile flight() {
            this.flight = true;
            return this;
        }

        MobProfile speed(double bonusFraction) {
            this.speedBonus = bonusFraction;
            return this;
        }

        MobProfile attack(double flatBonus) {
            this.attackBonus = flatBonus;
            return this;
        }

        MobProfile knockbackResistance(double amount) {
            this.knockbackResistanceBonus = amount;
            return this;
        }

        MobProfile fallImmune() {
            this.fallImmune = true;
            return this;
        }

        MobProfile aquatic() {
            this.aquatic = true;
            return this;
        }

        MobProfile effect(PotionEffectType type) {
            if (type != null) {
                this.extraEffects.add(type);
            }
            return this;
        }

        MobProfile onHit(PotionEffectType type, int amplifier, int durationTicks) {
            this.onHitEffect = type;
            this.onHitAmplifier = amplifier;
            this.onHitDurationTicks = durationTicks;
            return this;
        }

        public AbilityIntensity intensity() {
            return intensity;
        }

        public ActiveAbility activeAbility() {
            return activeAbility;
        }

        public boolean isFlight() {
            return flight;
        }

        public double speedBonus() {
            return speedBonus;
        }

        public double attackBonus() {
            return attackBonus;
        }

        public double knockbackResistanceBonus() {
            return knockbackResistanceBonus;
        }

        public boolean isFallImmune() {
            return fallImmune;
        }

        public boolean isAquatic() {
            return aquatic;
        }

        public Set<PotionEffectType> extraEffects() {
            return extraEffects;
        }

        public PotionEffectType onHitEffect() {
            return onHitEffect;
        }

        public int onHitAmplifier() {
            return onHitAmplifier;
        }

        public int onHitDurationTicks() {
            return onHitDurationTicks;
        }

        public boolean hasOnHitEffect() {
            return onHitEffect != null;
        }
    }
}
