package net.samplecraft.morphcraft.disguise;

/**
 * Mechanische "Bauart" der per Shift + Linksklick auslösbaren aktiven Fähigkeit.
 * Mehrere Mobs teilen sich bewusst dieselbe Mechanik (z. B. alle Ladeangriffe), nur mit
 * anderen Werten - das hält die tatsächliche Implementierung klein und wartbar.
 */
public enum ActiveAbility {
    NONE,
    TELEPORT,               // Enderman
    EXPLODE,                // Creeper
    FIREBALL_SMALL,         // Blaze
    FIREBALL_LARGE,         // Ghast
    SHOOT_ARROW,            // Skeleton, Pillager
    SHOOT_ARROW_SLOWNESS,   // Stray
    SHOOT_ARROW_POISON,     // Bogged
    CHARGE_KNOCKBACK,       // Goat, Hoglin, Zoglin, Ravager, Breeze
    LEVITATE_TARGET,        // Shulker
    POISON_TARGET,          // Witch
    MINING_FATIGUE_PULSE,   // Elder Guardian
    WEB_SHOT,               // Spider
    SUMMON_FANGS,           // Evoker
    LASER_BEAM,             // Guardian
    SONIC_BOOM,             // Warden
    WITHER_SKULL,           // Wither
    SPIT,                   // Llama, Trader Llama
    SNOWBALL,               // Snow Golem
    POISON_BURST_SELF       // Pufferfish, Bee
}
