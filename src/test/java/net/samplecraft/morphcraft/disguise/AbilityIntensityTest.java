package net.samplecraft.morphcraft.disguise;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilityIntensityTest {

    @Test
    void intensityLimitIsInclusiveAndOrdered() {
        assertTrue(AbilityIntensity.LOW.isAtMost(AbilityIntensity.LOW));
        assertTrue(AbilityIntensity.MEDIUM.isAtMost(AbilityIntensity.HIGH));
        assertTrue(AbilityIntensity.EXTREME.isAtMost(AbilityIntensity.EXTREME));
        assertFalse(AbilityIntensity.HIGH.isAtMost(AbilityIntensity.MEDIUM));
    }
}
