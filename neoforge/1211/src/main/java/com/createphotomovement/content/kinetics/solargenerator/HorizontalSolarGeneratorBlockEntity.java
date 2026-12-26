package com.createphotomovement.content.kinetics.solargenerator;

import com.createphotomovement.infrastructure.config.PMConfigs;
import com.createphotomovement.logic.HorizontalSolarOutput;
import com.createphotomovement.logic.SolarGeneratorOutput;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class HorizontalSolarGeneratorBlockEntity extends GeneratingKineticBlockEntity {

    private float currentStressCapacity;
    private int updateTimer;
    private boolean firstTick = true;
    /** The generated speed the network was last told about. */
    private float lastAppliedSpeed;
    /** The direction the capacity was last worked out for. */
    private Direction lastFacing;

    public HorizontalSolarGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.currentStressCapacity = PMConfigs.server().stressCapacity.get();
        this.updateTimer = 0;
    }

    @Override
    public float getGeneratedSpeed() {
        // Check power generation conditions directly (works on both client and server)
        if (!canGeneratePower()) {
            return 0;
        }
        boolean raining = level != null && level.isRainingAt(
                worldPosition.relative(getBlockState().getValue(HorizontalSolarGeneratorBlock.HORIZONTAL_FACING)));
        return SolarGeneratorOutput.generatedSpeed(PMConfigs.server().generationSpeed.get(), speedMultiplier(),
                raining);
    }

    /** Speed multiplier over the basic generator. Overridden by the advanced variant. */
    protected int speedMultiplier() {
        return SolarGeneratorOutput.BASIC_MULTIPLIER;
    }

    @Override
    public float calculateAddedStressCapacity() {
        float capacity = currentStressCapacity;
        this.lastCapacityProvided = capacity; // Vital for correct Network Delta updates
        return capacity;
    }

    /**
     * Whether the network has to be told about a new speed.
     *
     * <p>
     * Being turned faster by another source is a normal state, not a pending
     * change. Treating it as one rebuilt the speed and sent a packet every tick.
     */
    private boolean needsRotationUpdate() {
        return SolarGeneratorOutput.needsRotationUpdate(speed, getGeneratedSpeed(), lastAppliedSpeed, hasSource());
    }

    @Override
    public void updateGeneratedRotation() {
        super.updateGeneratedRotation();
        lastAppliedSpeed = getGeneratedSpeed();
    }

    @Override
    public void tick() {
        super.tick();

        if (level == null || level.isClientSide)
            return;

        // Immediate update on first tick (handles placement)
        // Not in onLoad(): that runs before Create has subtracted the saved capacity from
        // the network, and joining it early makes the generator count twice.
        if (firstTick) {
            firstTick = false;
            updateStressCapacity();
            // Force network update even if capacity didn't change
            updateGeneratedRotation();
            notifyUpdate();
            return;
        }

        // Per-tick poll: react instantly when canGeneratePower() flips
        // (front-face obstruction). Otherwise the 200-tick cycle below would
        // delay shaft start/stop by up to 10 seconds.
        if (needsRotationUpdate())
            updateGeneratedRotation();

        // Check every 10 seconds (200 ticks), and right away after a turn with the
        // wrench: the output depends on where the panel looks. Asked here instead of in
        // the block's onPlace(), which runs before this block entity knows its new state.
        boolean turned = getBlockState().getValue(HorizontalSolarGeneratorBlock.HORIZONTAL_FACING) != lastFacing;
        if (turned || updateTimer++ >= 200) {
            updateTimer = 0;
            updateStressCapacity();
        }
    }

    private void updateStressCapacity() {
        lastFacing = getBlockState().getValue(HorizontalSolarGeneratorBlock.HORIZONTAL_FACING);

        // First check strict generation conditions (Light level 12 or higher, no
        // obstructions)
        if (!canGeneratePower()) {
            if (currentStressCapacity != 0) {
                currentStressCapacity = 0;
                updateGeneratedRotation();
                notifyUpdate();
            }
            return;
        }

        BlockState state = getBlockState();
        Direction facing = state.getValue(HorizontalSolarGeneratorBlock.HORIZONTAL_FACING);

        float newCapacity = HorizontalSolarOutput.stressCapacity(SolarFacings.of(facing), level.getDayTime(),
                PMConfigs.server().stressCapacity.get(), hasDistantObstruction(facing));

        if (Math.abs(newCapacity - currentStressCapacity) > 0.01f) {
            currentStressCapacity = newCapacity;
            updateGeneratedRotation();
            notifyUpdate();
        }
    }

    /**
     * Whether a solid block stands in the panel's line of sight, between
     * {@link HorizontalSolarOutput#OBSTRUCTION_SCAN_FROM} and
     * {@link HorizontalSolarOutput#OBSTRUCTION_SCAN_TO} blocks away. The block
     * directly in front is handled by {@link #canGeneratePower()} instead.
     */
    private boolean hasDistantObstruction(Direction facing) {
        for (int i = HorizontalSolarOutput.OBSTRUCTION_SCAN_FROM; i <= HorizontalSolarOutput.OBSTRUCTION_SCAN_TO; i++) {
            BlockPos checkPos = worldPosition.relative(facing, i);
            BlockState checkState = level.getBlockState(checkPos);
            if (checkState.getLightBlock(level, checkPos) > 0)
                return true;
        }
        return false;
    }

    protected boolean canGeneratePower() {
        if (level == null)
            return false;

        BlockState state = getBlockState();
        Direction facing = state.getValue(HorizontalSolarGeneratorBlock.HORIZONTAL_FACING);
        BlockPos frontPos = worldPosition.relative(facing);

        // Check if skylight can reach the block
        int skyLight = level.getBrightness(LightLayer.SKY, frontPos);
        int currentSkyLight = skyLight - level.getSkyDarken();
        if (currentSkyLight < SolarGeneratorOutput.MIN_SKY_LIGHT) {
            return false;
        }

        BlockState frontState = level.getBlockState(frontPos);

        // if the block right next to the solar face the generator does not produce
        // anything
        // only for solid blocks
        if (frontState.getLightBlock(level, frontPos) > 0) {
            return false;
        }

        return true;
    }

    @Override
    protected void write(CompoundTag compound, net.minecraft.core.HolderLookup.Provider registries,
            boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        if (clientPacket) {
            compound.putFloat("CurrentStressCapacity", currentStressCapacity);
        }
    }

    @Override
    protected void read(CompoundTag compound, net.minecraft.core.HolderLookup.Provider registries,
            boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        if (clientPacket) {
            currentStressCapacity = compound.getFloat("CurrentStressCapacity");
        }
        // Server: currentStressCapacity stays at 0/Default.
        // super.read() restores lastCapacityProvided (e.g. 200).
    }
}
