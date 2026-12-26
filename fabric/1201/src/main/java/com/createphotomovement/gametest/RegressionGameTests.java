package com.createphotomovement.gametest;

import com.createphotomovement.AllBlocks;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Regression tests on Fabric 1.20.1. The scenarios are in {@link RegressionScenarios} and
 * {@link ReloadScenarios} and are the same on all three targets.
 */
public class RegressionGameTests implements FabricGameTest {

    private static final ReloadScenarios.SaveAndLoad NBT = (from, into) -> into.load(from.saveWithFullMetadata());

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_stress")
    public void bearingJudgesStressByTheWholeNetwork(GameTestHelper helper) {
        RegressionScenarios.bearingJudgesStressByTheWholeNetwork(helper, AllBlocks.SOLAR_WINDMILL_BEARING,
                AllBlocks.SOLAR_SAIL);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_save")
    public void savingKeepsTheLiveCapacity(GameTestHelper helper) {
        ReloadScenarios.savingKeepsTheLiveCapacity(helper, AllBlocks.SOLAR_WINDMILL_BEARING,
                AllBlocks.SOLAR_SAIL, NBT);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_reload", timeoutTicks = 300)
    public void reloadCountsWindmillAndLoadOnce(GameTestHelper helper) {
        ReloadScenarios.reloadWindmill(helper, AllBlocks.SOLAR_WINDMILL_BEARING,
                AllBlocks.SOLAR_SAIL, load(), 3, NBT);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_late", timeoutTicks = 300)
    public void startsWhenTheSailsLoadLate(GameTestHelper helper) {
        ReloadScenarios.reloadWindmill(helper, AllBlocks.SOLAR_WINDMILL_BEARING,
                AllBlocks.SOLAR_SAIL, load(), 40, NBT);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_reload_vertical")
    public void reloadCountsVerticalGeneratorOnce(GameTestHelper helper) {
        ReloadScenarios.reloadCountsGeneratorOnce(helper, AllBlocks.SOLAR_GENERATOR, NBT);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_reload_horizontal")
    public void reloadCountsHorizontalGeneratorOnce(GameTestHelper helper) {
        ReloadScenarios.reloadCountsGeneratorOnce(helper, AllBlocks.HORIZONTAL_SOLAR_GENERATOR, NBT);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_turn_basic")
    public void turningTheBasicPanelCountsAtOnce(GameTestHelper helper) {
        RegressionScenarios.turningThePanelCountsAtOnce(helper, AllBlocks.HORIZONTAL_SOLAR_GENERATOR);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_turn_advanced")
    public void turningTheAdvancedPanelCountsAtOnce(GameTestHelper helper) {
        RegressionScenarios.turningThePanelCountsAtOnce(helper, AllBlocks.HORZ_ADV_SOLAR_GENERATOR);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_driven")
    public void drivenGeneratorStaysQuiet(GameTestHelper helper) {
        RegressionScenarios.drivenGeneratorStaysQuiet(helper, AllBlocks.SOLAR_GENERATOR,
                AllBlocks.ADV_SOLAR_GENERATOR);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "regression_pick")
    public void pickingASailKeepsItsColour(GameTestHelper helper) {
        Block sail = AllBlocks.ORANGE_SOLAR_SAIL;
        BlockState state = sail.defaultBlockState();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 4));
        helper.getLevel().setBlockAndUpdate(pos, state);
        RegressionScenarios.assertPicksItself(sail, sail.getCloneItemStack(helper.getLevel(), pos, state));
        helper.succeed();
    }

    /** Any machine that needs stress and has its shaft at the back. */
    private static Block load() {
        return com.simibubi.create.AllBlocks.MECHANICAL_DRILL.get();
    }
}
