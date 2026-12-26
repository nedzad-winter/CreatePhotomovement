package com.createphotomovement.gametest;

import com.createphotomovement.AllBlocks;
import com.createphotomovement.CreatePhotomovement;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Regression tests on NeoForge 1.21.1. The scenarios are in {@link RegressionScenarios} and
 * {@link ReloadScenarios} and are the same on all three targets.
 */
@GameTestHolder(CreatePhotomovement.MOD_ID)
@PrefixGameTestTemplate(false)
public class RegressionGameTests {

    private static final String PLATFORM = "solar_platform";

    private static final ReloadScenarios.SaveAndLoad NBT = (from, into) -> {
        var registries = from.getLevel().registryAccess();
        into.loadWithComponents(from.saveWithFullMetadata(registries), registries);
    };

    @GameTest(template = PLATFORM, batch = "regression_stress")
    public static void bearingJudgesStressByTheWholeNetwork(GameTestHelper helper) {
        RegressionScenarios.bearingJudgesStressByTheWholeNetwork(helper, AllBlocks.SOLAR_WINDMILL_BEARING.get(),
                AllBlocks.SOLAR_SAIL.get());
    }

    @GameTest(template = PLATFORM, batch = "regression_save")
    public static void savingKeepsTheLiveCapacity(GameTestHelper helper) {
        ReloadScenarios.savingKeepsTheLiveCapacity(helper, AllBlocks.SOLAR_WINDMILL_BEARING.get(),
                AllBlocks.SOLAR_SAIL.get(), NBT);
    }

    @GameTest(template = PLATFORM, batch = "regression_reload", timeoutTicks = 300)
    public static void reloadCountsWindmillAndLoadOnce(GameTestHelper helper) {
        ReloadScenarios.reloadWindmill(helper, AllBlocks.SOLAR_WINDMILL_BEARING.get(),
                AllBlocks.SOLAR_SAIL.get(), load(), 3, NBT);
    }

    @GameTest(template = PLATFORM, batch = "regression_late", timeoutTicks = 300)
    public static void startsWhenTheSailsLoadLate(GameTestHelper helper) {
        ReloadScenarios.reloadWindmill(helper, AllBlocks.SOLAR_WINDMILL_BEARING.get(),
                AllBlocks.SOLAR_SAIL.get(), load(), 40, NBT);
    }

    @GameTest(template = PLATFORM, batch = "regression_reload_vertical")
    public static void reloadCountsVerticalGeneratorOnce(GameTestHelper helper) {
        ReloadScenarios.reloadCountsGeneratorOnce(helper, AllBlocks.SOLAR_GENERATOR.get(), NBT);
    }

    @GameTest(template = PLATFORM, batch = "regression_reload_horizontal")
    public static void reloadCountsHorizontalGeneratorOnce(GameTestHelper helper) {
        ReloadScenarios.reloadCountsGeneratorOnce(helper, AllBlocks.HORIZONTAL_SOLAR_GENERATOR.get(), NBT);
    }

    @GameTest(template = PLATFORM, batch = "regression_turn_basic")
    public static void turningTheBasicPanelCountsAtOnce(GameTestHelper helper) {
        RegressionScenarios.turningThePanelCountsAtOnce(helper, AllBlocks.HORIZONTAL_SOLAR_GENERATOR.get());
    }

    @GameTest(template = PLATFORM, batch = "regression_turn_advanced")
    public static void turningTheAdvancedPanelCountsAtOnce(GameTestHelper helper) {
        RegressionScenarios.turningThePanelCountsAtOnce(helper, AllBlocks.HORZ_ADV_SOLAR_GENERATOR.get());
    }

    @GameTest(template = PLATFORM, batch = "regression_driven")
    public static void drivenGeneratorStaysQuiet(GameTestHelper helper) {
        RegressionScenarios.drivenGeneratorStaysQuiet(helper, AllBlocks.SOLAR_GENERATOR.get(),
                AllBlocks.ADV_SOLAR_GENERATOR.get());
    }

    @GameTest(template = PLATFORM, batch = "regression_pick")
    public static void pickingASailKeepsItsColour(GameTestHelper helper) {
        Block sail = AllBlocks.ORANGE_SOLAR_SAIL.get();
        BlockState state = sail.defaultBlockState();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 4));
        helper.getLevel().setBlockAndUpdate(pos, state);
        RegressionScenarios.assertPicksItself(sail, sail.getCloneItemStack(state, null, helper.getLevel(), pos, null));
        helper.succeed();
    }

    /** Any machine that needs stress and has its shaft at the back. */
    private static Block load() {
        return com.simibubi.create.AllBlocks.MECHANICAL_DRILL.get();
    }
}
