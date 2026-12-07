package net.samplecraft.morphcraft.data;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerMorphDataTest {

    @Test
    void mobNamesAreNormalizedAndUnlockClearsProgress() {
        PlayerMorphData data = new PlayerMorphData(UUID.randomUUID(), "Player");
        data.setAssignedMob("pig");
        data.setCurrentDisguise("cow");
        data.setKillProgress("zombie", 2);

        data.unlock("zombie");

        assertEquals("PIG", data.getAssignedMob());
        assertEquals("COW", data.getCurrentDisguise());
        assertTrue(data.hasUnlocked("Zombie"));
        assertEquals(0, data.getKillProgress("zombie"));
    }

    @Test
    void killProgressRejectsNullAndBlankNamesAndNeverStoresNegativeValues() {
        PlayerMorphData data = new PlayerMorphData(UUID.randomUUID(), "Player");

        assertEquals(0, data.incrementKillProgress(null));
        assertEquals(0, data.incrementKillProgress("  "));
        data.setKillProgress("PIG", -4);
        assertEquals(0, data.getKillProgress("pig"));
        assertFalse(data.getKillProgressMap().containsKey("PIG"));
    }

    @Test
    void clearingDisguiseAndAssignmentAcceptsNull() {
        PlayerMorphData data = new PlayerMorphData(UUID.randomUUID(), "Player");
        data.setAssignedMob("PIG");
        data.setCurrentDisguise("PIG");

        data.setAssignedMob(null);
        data.setCurrentDisguise(null);

        assertNull(data.getAssignedMob());
        assertNull(data.getCurrentDisguise());
    }
}
