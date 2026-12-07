package net.samplecraft.morphcraft.disguise;

import org.junit.jupiter.api.Test;
import org.bukkit.potion.PotionEffectType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobProfileRegistryTest {

    @Test
    void profileRegistryLoadsAndContainsKnownMobs() {
        assertTrue(MobProfileRegistry.isKnown("pig"));
        assertTrue(MobProfileRegistry.isKnown("WARDEN"));
        assertFalse(MobProfileRegistry.isKnown("not_a_real_mob"));
        assertEquals(AbilityIntensity.LOW, MobProfileRegistry.get("pig").intensity());
        assertEquals(AbilityIntensity.EXTREME, MobProfileRegistry.get("warden").intensity());
    }

    @Test
    void unregisteredMobsReceiveNeutralProfile() {
        assertEquals(AbilityIntensity.LOW, MobProfileRegistry.get("future_mob").intensity());
        assertEquals(ActiveAbility.NONE, MobProfileRegistry.get(null).activeAbility());
    }

    @Test
    void profileEffectsCannotMutateSharedRegistryState() {
        var effects = MobProfileRegistry.get("fox").extraEffects();
        assertTrue(effects.contains(PotionEffectType.NIGHT_VISION));
        assertThrows(UnsupportedOperationException.class, () -> effects.clear());
        assertTrue(MobProfileRegistry.get("fox").extraEffects().contains(PotionEffectType.NIGHT_VISION));
    }
}
