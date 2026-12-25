package com.createphotomovement.logic;

/**
 * Rotation speed of the vertical solar generators.
 *
 * <p>
 * Whether the generator can see the sky at all is a world question and stays in
 * the block entity; this class only answers "given that it can generate, how
 * fast".
 */
public final class SolarGeneratorOutput {

    /** The basic generator runs at the configured speed. */
    public static final int BASIC_MULTIPLIER = 1;

    /** The brass-cased advanced generator runs at double. */
    public static final int ADVANCED_MULTIPLIER = 2;

    /**
     * Effective sky light a panel needs before it generates anything.
     *
     * <p>
     * Compared against {@code getBrightness(SKY, pos) - getSkyDarken()}, which
     * is what makes the generator stop at dusk rather than at midnight.
     */
    public static final int MIN_SKY_LIGHT = 12;

    private SolarGeneratorOutput() {
    }

    /**
     * @param configuredSpeed {@code PMConfigs.server().generationSpeed}, in RPM
     * @param multiplier      {@link #BASIC_MULTIPLIER} or
     *                        {@link #ADVANCED_MULTIPLIER}
     * @param rainingOnPanel  whether it is raining on the block the panel faces
     * @return generated speed in RPM
     */
    public static float generatedSpeed(int configuredSpeed, int multiplier, boolean rainingOnPanel) {
        float speed = (float) configuredSpeed * multiplier;
        if (rainingOnPanel)
            speed = speed / 2;
        return speed;
    }

    /**
     * Whether a generator has to push its speed into the kinetic network.
     *
     * @param speed       the speed the shaft currently turns at
     * @param generated   the speed the generator produces by itself
     * @param lastApplied the generated speed at the last push
     * @param driven      whether another source turns the shaft
     */
    public static boolean needsRotationUpdate(float speed, float generated, float lastApplied, boolean driven) {
        if (generated != lastApplied)
            return true;
        if (!driven)
            return speed != generated;
        // A stronger source sets the pace, and that is fine. Only a generator that has
        // become the faster one takes over.
        return Math.abs(generated) > Math.abs(speed);
    }
}
