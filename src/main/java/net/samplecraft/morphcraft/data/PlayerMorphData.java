package net.samplecraft.morphcraft.data;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistenter Morph-Zustand eines einzelnen Spielers (ein Eintrag in spieler.yml).
 */
public class PlayerMorphData {

    private final UUID playerId;
    private String playerName;
    private String assignedMob;       // RANDOM-Modus: das eine zugewiesene Mob
    private final Set<String> unlockedMobs = new LinkedHashSet<>(); // KILL_UNLOCK-Modus
    private String currentDisguise;   // aktuell aktive Verkleidung, oder null
    // Fortschritt Richtung Freischaltung bei required-kills > 1 (Mob -> bisherige Kills).
    // Wird dauerhaft in spieler.yml gespeichert, damit ein Server-Neustart mitten in einer
    // Freischalt-Kette den Fortschritt nicht verwirft.
    private final Map<String, Integer> killProgress = new LinkedHashMap<>();
    // Admin-Testmodus (/morphadmin allmobs): schaltet vorübergehend ALLE Mobs frei, unabhängig
    // vom Server-Modus. Bewusst NICHT in spieler.yml persistiert (reine Session-/Debug-
    // Einstellung) - PlayerDataManager schreibt/liest dieses Feld absichtlich nicht mit.
    private boolean allMobsBypass;

    public PlayerMorphData(UUID playerId, String playerName) {
        this.playerId = playerId;
        this.playerName = playerName;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getAssignedMob() {
        return assignedMob;
    }

    public void setAssignedMob(String assignedMob) {
        this.assignedMob = assignedMob == null ? null : assignedMob.toUpperCase(Locale.ROOT);
    }

    public Set<String> getUnlockedMobs() {
        return unlockedMobs;
    }

    public boolean hasUnlocked(String mob) {
        return mob != null && unlockedMobs.contains(mob.toUpperCase(Locale.ROOT));
    }

    public void unlock(String mob) {
        if (mob != null && !mob.isBlank()) {
            unlockedMobs.add(mob.toUpperCase(Locale.ROOT));
            killProgress.remove(mob.toUpperCase(Locale.ROOT));
        }
    }

    public String getCurrentDisguise() {
        return currentDisguise;
    }

    public void setCurrentDisguise(String currentDisguise) {
        this.currentDisguise = currentDisguise == null ? null : currentDisguise.toUpperCase(Locale.ROOT);
    }

    public Map<String, Integer> getKillProgressMap() {
        return killProgress;
    }

    public int getKillProgress(String mob) {
        if (mob == null) {
            return 0;
        }
        return killProgress.getOrDefault(mob.toUpperCase(Locale.ROOT), 0);
    }

    /** Erhöht den Kill-Fortschritt für ein Mob um 1 und gibt den neuen Stand zurück. */
    public int incrementKillProgress(String mob) {
        if (mob == null || mob.isBlank()) {
            return 0;
        }
        String key = mob.toUpperCase(Locale.ROOT);
        int updated = killProgress.getOrDefault(key, 0) + 1;
        killProgress.put(key, updated);
        return updated;
    }

    public void setKillProgress(String mob, int value) {
        if (mob != null && !mob.isBlank()) {
            String key = mob.toUpperCase(Locale.ROOT);
            int progress = Math.max(0, value);
            if (progress == 0) {
                killProgress.remove(key);
            } else {
                killProgress.put(key, progress);
            }
        }
    }

    public boolean isAllMobsBypass() {
        return allMobsBypass;
    }

    public void setAllMobsBypass(boolean allMobsBypass) {
        this.allMobsBypass = allMobsBypass;
    }
}

