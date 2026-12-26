package com.createphotomovement.content.kinetics.solargenerator;

import com.createphotomovement.infrastructure.config.PMConfigs;
import com.createphotomovement.logic.SolarGeneratorOutput;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class SolarGeneratorBlockEntity extends GeneratingKineticBlockEntity {

    private boolean firstTick = true;
    /** The generated speed the network was last told about. */
    private float lastAppliedSpeed;

    public SolarGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Speed multiplier over the basic generator. Overridden by the advanced variant. */
    protected int speedMultiplier() {
        return SolarGeneratorOutput.BASIC_MULTIPLIER;
    }

    @Override
    public float getGeneratedSpeed() {
        if (!canGeneratePower())
            return 0;
        boolean raining = level != null && level.isRainingAt(worldPosition.above());
        return SolarGeneratorOutput.generatedSpeed(PMConfigs.server().generationSpeed.get(), speedMultiplier(),
                raining);
    }

    @Override
    public float calculateAddedStressCapacity() {
        float capacity = PMConfigs.server().stressCapacity.get();
        // Saved with the block; on load the network subtracts it from the saved total.
        // Left at 0, the generator would be counted twice after every reload.
        this.lastCapacityProvided = capacity;
        return capacity;
    }

    protected boolean canGeneratePower() {
        if (level == null)
            return false;

        BlockPos abovePos = worldPosition.above();

        int skyLight = level.getBrightness(LightLayer.SKY, abovePos);
        int currentSkyLight = skyLight - level.getSkyDarken();
        if (currentSkyLight < SolarGeneratorOutput.MIN_SKY_LIGHT)
            return false;

        // Snow and carpets let sky light through but still sit on the panel.
        BlockState aboveState = level.getBlockState(abovePos);
        Block aboveBlock = aboveState.getBlock();
        if (aboveBlock instanceof SnowLayerBlock)
            return false;
        if (aboveBlock instanceof CarpetBlock)
            return false;
        if (aboveBlock == Blocks.MOSS_CARPET)
            return false;
        if (aboveBlock == Blocks.SNOW)
            return false;

        // Light-transmitting blocks such as glass do NOT block generation; only a
        // genuinely blocked view of the sky does.
        return level.canSeeSky(abovePos);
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

        // Right after placement or chunk load the kinetic network has not seen this
        // block yet, so push an update even when nothing appears to have changed.
        // Not in onLoad(): that runs before Create has subtracted the saved capacity from
        // the network, and joining it early makes the generator count twice.
        if (firstTick) {
            firstTick = false;
            updateGeneratedRotation();
            notifyUpdate();
            return;
        }

        // Compares speeds rather than merely "generating yes/no": rain halves the
        // speed without ever flipping canGeneratePower().
        if (needsRotationUpdate())
            updateGeneratedRotation();
    }
}
