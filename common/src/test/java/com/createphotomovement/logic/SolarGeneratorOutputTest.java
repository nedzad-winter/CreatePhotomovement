package com.createphotomovement.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Speed of the vertical solar generators.
 *
 * <p>
 * Note what is <em>not</em> covered here: whether the generator runs at all at
 * night, under a carpet or under glass depends on sky light and block states,
 * which only exist in a running world. Those cases are the job of the game
 * tests. This class is reached only once the block entity has already decided
 * that generation is possible.
 */
class SolarGeneratorOutputTest {

    /** The default from PMServer. */
    private static final int CONFIGURED_SPEED = 16;

    @Test
    @DisplayName("basic generator runs at the configured speed on a clear day")
    void basicClear() {
        assertEquals(16f,
                SolarGeneratorOutput.generatedSpeed(CONFIGURED_SPEED, SolarGeneratorOutput.BASIC_MULTIPLIER, false),
                1e-6);
    }

    @Test
    @DisplayName("rain halves the basic generator")
    void basicRain() {
        assertEquals(8f,
                SolarGeneratorOutput.generatedSpeed(CONFIGURED_SPEED, SolarGeneratorOutput.BASIC_MULTIPLIER, true),
                1e-6);
    }

    @Test
    @DisplayName("advanced generator doubles the basic one under the same conditions")
    void advancedDoublesBasic() {
        float basic = SolarGeneratorOutput.generatedSpeed(CONFIGURED_SPEED, SolarGeneratorOutput.BASIC_MULTIPLIER,
                false);
        float advanced = SolarGeneratorOutput.generatedSpeed(CONFIGURED_SPEED,
                SolarGeneratorOutput.ADVANCED_MULTIPLIER, false);

        assertEquals(32f, advanced, 1e-6);
        assertEquals(2f * basic, advanced, 1e-6);
    }

    @Test
    @DisplayName("the advanced generator is halved by rain just like the basic one")
    void advancedRain() {
        float basicRain = SolarGeneratorOutput.generatedSpeed(CONFIGURED_SPEED,
                SolarGeneratorOutput.BASIC_MULTIPLIER, true);
        float advancedRain = SolarGeneratorOutput.generatedSpeed(CONFIGURED_SPEED,
                SolarGeneratorOutput.ADVANCED_MULTIPLIER, true);

        assertEquals(16f, advancedRain, 1e-6);
        assertEquals(2f * basicRain, advancedRain, 1e-6);
    }

    @Test
    @DisplayName("the rain penalty is applied after the variant multiplier, not before")
    void rainAppliesAfterMultiplier() {
        // Both orderings happen to agree for a factor of two, so pin the order with a
        // configured speed that would round differently if it were applied first.
        assertEquals(2.5f,
                SolarGeneratorOutput.generatedSpeed(5, SolarGeneratorOutput.BASIC_MULTIPLIER, true), 1e-6);
        assertEquals(5f,
                SolarGeneratorOutput.generatedSpeed(5, SolarGeneratorOutput.ADVANCED_MULTIPLIER, true), 1e-6);
    }

    @Test
    @DisplayName("a configured speed of zero produces nothing, rain or shine")
    void zeroConfiguredSpeed() {
        assertEquals(0f, SolarGeneratorOutput.generatedSpeed(0, SolarGeneratorOutput.BASIC_MULTIPLIER, false), 1e-6);
        assertEquals(0f, SolarGeneratorOutput.generatedSpeed(0, SolarGeneratorOutput.ADVANCED_MULTIPLIER, true), 1e-6);
    }

    @Test
    @DisplayName("the sky light threshold matches the README")
    void skyLightThreshold() {
        assertEquals(12, SolarGeneratorOutput.MIN_SKY_LIGHT);
    }

    @Test
    void drivenByAFasterSourceNeedsNoUpdate() {
        assertFalse(SolarGeneratorOutput.needsRotationUpdate(32, 16, 16, true));
        // At night, turned by something else.
        assertFalse(SolarGeneratorOutput.needsRotationUpdate(32, 0, 0, true));
        assertFalse(SolarGeneratorOutput.needsRotationUpdate(-32, 16, 16, true));
    }

    @Test
    void everyRealChangeNeedsAnUpdate() {
        // Rain halves the speed, with and without another source.
        assertTrue(SolarGeneratorOutput.needsRotationUpdate(16, 8, 16, false));
        assertTrue(SolarGeneratorOutput.needsRotationUpdate(32, 8, 16, true));
        // The stronger source slowed down or disappeared.
        assertTrue(SolarGeneratorOutput.needsRotationUpdate(8, 16, 16, true));
        assertTrue(SolarGeneratorOutput.needsRotationUpdate(0, 16, 16, false));
    }

    @Test
    void steadyStateNeedsNoUpdate() {
        assertFalse(SolarGeneratorOutput.needsRotationUpdate(16, 16, 16, false));
        assertFalse(SolarGeneratorOutput.needsRotationUpdate(0, 0, 0, false));
    }
}
