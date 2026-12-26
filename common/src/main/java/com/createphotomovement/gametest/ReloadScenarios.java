package com.createphotomovement.gametest;

import java.lang.reflect.Field;

import com.createphotomovement.content.kinetics.solarwindmill.SolarWindmillBearingBlockEntity;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Replays what happens to a block entity when its chunk is saved and loaded again.
 *
 * <p>
 * The block entity is saved, thrown away and rebuilt from its own tag. The network
 * figures before and after must match: almost every bug in this area showed up as
 * something being counted twice.
 */
public final class ReloadScenarios {

    private static final BlockPos BEARING = RegressionScenarios.BEARING;
    private static final BlockPos GENERATOR = new BlockPos(3, 2, 4);

    private ReloadScenarios() {
    }

    /** Saves one block entity and loads the tag into another. The NBT API differs per version. */
    @FunctionalInterface
    public interface SaveAndLoad {
        void copy(BlockEntity from, BlockEntity into);
    }

    /** Saving zeroes the capacity in the file, but must leave the running game alone. */
    public static void savingKeepsTheLiveCapacity(GameTestHelper helper, Block bearing, Block sail,
            SaveAndLoad nbt) {
        RegressionScenarios.sunnyDay(helper, SolarAssertions.MIDDAY);
        WindmillAssertions.buildWindmill(helper, BEARING, bearing, sail);
        helper.startSequence()
                .thenIdle(RegressionScenarios.SETTLE)
                .thenExecute(() -> WindmillAssertions.assemble(helper, BEARING))
                .thenIdle(RegressionScenarios.SETTLE)
                .thenExecute(() -> {
                    SolarWindmillBearingBlockEntity be = WindmillAssertions.bearingAt(helper, BEARING);
                    float before = (float) get(be, "capacity");
                    RegressionScenarios.check(before > 0, "The bearing knows of no capacity before saving");

                    BlockEntity loaded = blank(be);
                    nbt.copy(be, loaded);
                    float after = (float) get(be, "capacity");
                    RegressionScenarios.check(after == before,
                            "Saving changed the running windmill's capacity from " + before + " to " + after);
                    float saved = (float) get(loaded, "capacity");
                    RegressionScenarios.check(saved == 0,
                            "The saved file must not carry a capacity, but it has " + saved);
                })
                .thenSucceed();
    }

    /**
     * Reloads a running windmill that drives a machine.
     *
     * @param load  a block that needs stress, attached to the bearing's shaft
     * @param delay ticks until the contraption entity shows up. The warmup is 10 to 20
     *              ticks; entities can take far longer when a player walks up from afar
     */
    public static void reloadWindmill(GameTestHelper helper, Block bearing, Block sail, Block load, int delay,
            SaveAndLoad nbt) {
        RegressionScenarios.sunnyDay(helper, SolarAssertions.MIDDAY);
        WindmillAssertions.buildWindmill(helper, BEARING, bearing, sail);
        // The bearing faces north, so its shaft comes out to the south.
        helper.setBlock(BEARING.south(), load.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));

        float[] before = new float[3];
        Object[] entity = new Object[2];
        helper.startSequence()
                .thenIdle(RegressionScenarios.SETTLE)
                .thenExecute(() -> WindmillAssertions.assemble(helper, BEARING))
                .thenIdle(RegressionScenarios.SETTLE)
                .thenExecute(() -> {
                    SolarWindmillBearingBlockEntity old = WindmillAssertions.bearingAt(helper, BEARING);
                    KineticNetwork network = old.getOrCreateNetwork();
                    before[0] = old.getSpeed();
                    before[1] = network.calculateCapacity();
                    before[2] = network.calculateStress();
                    RegressionScenarios.check(before[0] != 0 && before[2] > 0,
                            "The windmill does not drive its load, so this test checks nothing");

                    // An entity without a controller is one that has not loaded yet. The old
                    // bearing has to let go of it first, or it would take the sails apart.
                    BlockEntity fresh = blank(old);
                    nbt.copy(old, fresh);
                    entity[0] = get(old, "movedContraption");
                    entity[1] = get(entity[0], "controllerPos");
                    set(entity[0], "controllerPos", null);
                    set(old, "movedContraption", null);
                    replace(helper, BEARING, fresh);
                })
                .thenIdle(delay)
                .thenExecute(() -> set(entity[0], "controllerPos", entity[1]))
                // Longer than Create's 60 ticks between two checks of a kinetic connection.
                .thenIdle(100)
                .thenExecute(() -> {
                    SolarWindmillBearingBlockEntity be = WindmillAssertions.bearingAt(helper, BEARING);
                    WindmillAssertions.assertRunning(helper, BEARING, "After reloading");
                    WindmillAssertions.assertSailCounts(helper, BEARING, 0, WindmillAssertions.SAIL_COUNT,
                            "After reloading");
                    RegressionScenarios.check(be.getSpeed() == before[0], "After reloading the windmill turns at "
                            + be.getSpeed() + " instead of " + before[0] + " RPM"
                            + WindmillAssertions.describeBearing(helper, BEARING));
                    KineticNetwork network = be.getOrCreateNetwork();
                    assertSame("capacity", before[1], network.calculateCapacity());
                    assertSame("load", before[2], network.calculateStress());
                })
                .thenSucceed();
    }

    /** Reloads a single solar generator. */
    public static void reloadCountsGeneratorOnce(GameTestHelper helper, Block generator, SaveAndLoad nbt) {
        RegressionScenarios.sunnyDay(helper, SolarAssertions.MIDDAY);
        BlockState state = generator.defaultBlockState();
        helper.setBlock(GENERATOR, state);
        float[] before = new float[1];
        helper.startSequence()
                .thenIdle(RegressionScenarios.SETTLE)
                .thenExecute(() -> {
                    KineticBlockEntity old = RegressionScenarios.kinetic(helper, GENERATOR);
                    before[0] = old.getOrCreateNetwork().calculateCapacity();
                    RegressionScenarios.check(before[0] > 0, "The generator provides nothing before the reload");
                    BlockEntity fresh = blank(old);
                    nbt.copy(old, fresh);
                    replace(helper, GENERATOR, fresh);
                })
                .thenIdle(RegressionScenarios.SETTLE)
                .thenExecute(() -> assertSame("capacity", before[0], RegressionScenarios.kinetic(helper, GENERATOR)
                        .getOrCreateNetwork().calculateCapacity()))
                .thenSucceed();
    }

    private static void assertSame(String what, float before, float after) {
        RegressionScenarios.check(Math.abs(before - after) < 0.01F, "Reloading changed the network's " + what
                + " from " + before + " to " + after + " SU -- something is counted twice or lost");
    }

    private static BlockEntity blank(BlockEntity original) {
        return original.getType().create(original.getBlockPos(), original.getBlockState());
    }

    private static void replace(GameTestHelper helper, BlockPos pos, BlockEntity fresh) {
        helper.getLevel().removeBlockEntity(helper.absolutePos(pos));
        helper.getLevel().setBlockEntity(fresh);
    }

    // Create keeps these fields protected. Only its own field names are looked up here,
    // never Minecraft's, which are renamed outside the development environment.

    private static Object get(Object owner, String name) {
        try {
            return field(owner, name).get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void set(Object owner, String name, Object value) {
        try {
            field(owner, name).set(owner, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field(Object owner, String name) {
        for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass())
            for (Field field : type.getDeclaredFields())
                if (field.getName().equals(name)) {
                    field.setAccessible(true);
                    return field;
                }
        throw new IllegalStateException(owner.getClass() + " has no field " + name);
    }
}
