package com.createphotomovement.gametest;

import com.createphotomovement.content.kinetics.solarwindmill.SolarWindmillBearingBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Whole scenarios for bugs that were fixed on all three targets at once.
 *
 * <p>
 * Unlike the other helpers these contain the complete sequence, so the three test
 * classes only add their loader's annotation and name the blocks. Reloading is in
 * {@link ReloadScenarios}.
 */
public final class RegressionScenarios {

    static final BlockPos BEARING = new BlockPos(3, 4, 4);
    private static final BlockPos PANEL = new BlockPos(3, 2, 4);

    /** Longer than the longest warmup (20 ticks on 1.20.1). */
    static final int SETTLE = 25;

    /** Shortly after dawn: east-facing panels near their peak, west-facing at the floor. */
    private static final long MORNING = 100L;

    private RegressionScenarios() {
    }

    static void sunnyDay(GameTestHelper helper, long dayTime) {
        SolarAssertions.setDayTime(helper, dayTime);
        SolarAssertions.setClear(helper);
    }

    static void check(boolean condition, String message) {
        if (!condition)
            throw new GameTestAssertException(message);
    }

    static KineticBlockEntity kinetic(GameTestHelper helper, BlockPos pos) {
        return (KineticBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    /**
     * Whether the bearing is overstressed depends on the network, not on itself.
     *
     * <p>
     * It used to compare the load of the whole network with its own capacity only, and
     * stopped next to other generators that had plenty to spare.
     */
    public static void bearingJudgesStressByTheWholeNetwork(GameTestHelper helper, Block bearing, Block sail) {
        sunnyDay(helper, SolarAssertions.MIDDAY);
        WindmillAssertions.buildWindmill(helper, BEARING, bearing, sail);
        helper.startSequence()
                .thenIdle(SETTLE)
                .thenExecute(() -> WindmillAssertions.assemble(helper, BEARING))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    SolarWindmillBearingBlockEntity be = WindmillAssertions.bearingAt(helper, BEARING);
                    float own = WindmillAssertions.networkCapacityAt(helper, BEARING);
                    check(own > 0, "The windmill provides no capacity at all");

                    be.updateFromNetwork(own * 10, own * 5, 5);
                    check(!be.isOverStressed() && be.getSpeed() != 0,
                            "The network has twice the capacity it needs, but the bearing stopped");
                    be.updateFromNetwork(own * 10, own * 11, 5);
                    check(be.isOverStressed(), "The network is overloaded, but the bearing did not notice");
                    be.updateFromNetwork(own, 0, 1);
                })
                .thenSucceed();
    }

    /** A turned panel must not keep the output of its old direction. */
    public static void turningThePanelCountsAtOnce(GameTestHelper helper, Block panel) {
        sunnyDay(helper, MORNING);
        helper.setBlock(PANEL, panel.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        float[] east = new float[1];
        helper.startSequence()
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    east[0] = SolarAssertions.stressCapacityAt(helper, PANEL);
                    // The same call Create's wrench ends in.
                    BlockPos absolute = helper.absolutePos(PANEL);
                    BlockState west = helper.getLevel().getBlockState(absolute)
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
                    KineticBlockEntity.switchToBlockState(helper.getLevel(), absolute, west);
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    float west = SolarAssertions.stressCapacityAt(helper, PANEL);
                    check(east[0] > west * 2, "In the morning a panel turned from east to west must lose most of"
                            + " its output at once, but it went from " + east[0] + " to " + west + " SU/RPM");
                })
                .thenSucceed();
    }

    /**
     * A generator that is merely turned by a faster one has nothing to report.
     *
     * <p>
     * Every update marks the chunk as changed, which makes the updates visible here
     * without looking into the network code.
     */
    public static void drivenGeneratorStaysQuiet(GameTestHelper helper, Block slow, Block fast) {
        sunnyDay(helper, SolarAssertions.MIDDAY);
        BlockPos other = PANEL.east();
        helper.setBlock(PANEL, fast.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(other, slow.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.startSequence()
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    KineticBlockEntity driven = kinetic(helper, other);
                    check(Math.abs(driven.getTheoreticalSpeed()) > Math.abs(driven.getGeneratedSpeed()),
                            "The slow generator is not being driven, so this test checks nothing");
                    float expected = SolarAssertions.stressCapacityAt(helper, PANEL)
                            * Math.abs(SolarAssertions.generatedSpeedAt(helper, PANEL))
                            + SolarAssertions.stressCapacityAt(helper, other)
                                    * Math.abs(SolarAssertions.generatedSpeedAt(helper, other));
                    float actual = driven.getOrCreateNetwork().calculateCapacity();
                    check(Math.abs(actual - expected) < 0.01F,
                            "Both generators must count: expected " + expected + " SU but got " + actual);
                    chunk(helper, other).setUnsaved(false);
                })
                .thenIdle(5)
                .thenExecute(() -> check(!chunk(helper, other).isUnsaved(),
                        "The driven generator keeps updating although nothing changes"))
                .thenSucceed();
    }

    private static LevelChunk chunk(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getChunkAt(helper.absolutePos(pos));
    }

    /** Asking a block for its item is the loader's part; the expectation is not. */
    public static void assertPicksItself(Block sail, ItemStack picked) {
        check(picked.is(sail.asItem()), "Picking " + sail + " gave " + picked);
    }
}
