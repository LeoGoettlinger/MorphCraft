package net.samplecraft.morphcraft.config;

/**
 * Globaler Betriebsmodus von MorphCraft, umschaltbar über config.yml (mode: ...)
 * oder zur Laufzeit per /morphadmin setmode.
 */
public enum MorphMode {
    /** Jeder Spieler bekommt beim ersten Join ein zufälliges Mob aus dem Pool zugewiesen und kann sich nur in dieses morphen. */
    RANDOM,
    /** Spieler schalten Mobs frei, indem sie einen Mob dieses Typs töten, und können zwischen allen freigeschalteten wechseln. */
    KILL_UNLOCK
}
