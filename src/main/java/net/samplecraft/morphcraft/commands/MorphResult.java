package net.samplecraft.morphcraft.commands;

/** Ergebnis eines Morph-Versuchs, gemeinsam genutzt von /morph und dem /morphmenu-GUI. */
public enum MorphResult {
    SUCCESS,
    PLUGIN_DISABLED,
    WRONG_WORLD,
    NO_ASSIGNED_MOB,
    NOT_UNLOCKED,
    MOB_DISABLED,
    NO_PERMISSION,
    ON_COOLDOWN,
    UNKNOWN_MOB
}
