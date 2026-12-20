package com.celestered.saltysea.fluid;

import com.celestered.saltysea.SaltySeaConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Salt water's own fluid type. Deliberately not {@code NeoForgeMod.WATER_TYPE}: sharing it would make
 * tanks and tooltips call it "Water" and let it hydrate farmland.
 */
public class SaltWaterFluidType extends FluidType {

    public SaltWaterFluidType() {
        super(Properties.create()
                .descriptionId("fluid_type.saltysea.salt_water")
                .canSwim(true)
                .canDrown(true)
                .supportsBoating(true)
                .canPushEntity(true)
                .canExtinguish(true)
                .canHydrate(false)
                .canConvertToSource(false)
                .fallDistanceModifier(0F)
                .motionScale(0.014D)
                .pathType(PathType.WATER)
                .adjacentPathType(PathType.WATER_BORDER)
                .density(1025)
                .viscosity(1000)
                .temperature(300)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH));
    }

    @Override
    public boolean canConvertToSource(FluidState state, LevelReader reader, BlockPos pos) {
        return SaltySeaConfig.SOURCE_CONVERSION.get();
    }

    @Override
    public boolean canConvertToSource(FluidStack stack) {
        return SaltySeaConfig.SOURCE_CONVERSION.get();
    }

    /**
     * Corals (they live in the sea), and concrete powder if {@code concreteHardens} is on. Never farmland,
     * sugar cane or sponges.
     */
    @Override
    public boolean canHydrate(FluidState state, BlockGetter getter, BlockPos pos, BlockState source, BlockPos sourcePos) {
        if (source.is(net.minecraft.tags.BlockTags.CORAL_BLOCKS) || source.is(net.minecraft.tags.BlockTags.CORALS)
                || source.is(net.minecraft.tags.BlockTags.WALL_CORALS)
                || source.getBlock() instanceof net.minecraft.world.level.block.CoralBlock
                || source.getBlock() instanceof net.minecraft.world.level.block.BaseCoralPlantTypeBlock) {
            return true;
        }
        return SaltySeaConfig.CONCRETE_HARDENS.get() && source.getBlock() instanceof ConcretePowderBlock;
    }

    /** Boils away in the Nether like water does. */
    @Override
    public boolean isVaporizedOnPlacement(Level level, BlockPos pos, FluidStack stack) {
        return level.dimensionType().ultraWarm();
    }
}
