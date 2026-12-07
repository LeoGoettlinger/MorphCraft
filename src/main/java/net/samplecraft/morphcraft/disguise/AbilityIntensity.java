package net.samplecraft.morphcraft.disguise;

/**
 * Grobe Einstufung, wie stark/spielentscheidend die Fähigkeit eines Mobs ist.
 * Wird genutzt, um im RANDOM-Modus per config.yml (random-mode.max-ability-intensity)
 * zu steuern, wie "krass" zufällig zugewiesene Mobs maximal sein dürfen.
 */
public enum AbilityIntensity {
    LOW,
    MEDIUM,
    HIGH,
    EXTREME;

    public boolean isAtMost(AbilityIntensity max) {
        return this.ordinal() <= max.ordinal();
    }
}
