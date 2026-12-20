package com.celestered.saltysea.fluid;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.registry.SaltyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Salt water. Extends {@link WaterFluid} on purpose: mods that patch {@code WaterFluid} for physics
 * (Flowing Fluids, TT20, Sable, Subtle Effects) then treat salt water like water physically.
 * It is not in {@code #minecraft:water} and has its own {@link FluidType}, so nothing uses it as a water resource.
 */
public abstract class SaltWaterFluid extends WaterFluid {

    @Override
    public Fluid getFlowing() {
        return SaltyFluids.FLOWING_SALT_WATER.get();
    }

    @Override
    public Fluid getSource() {
        return SaltyFluids.SALT_WATER.get();
    }

    @Override
    public Item getBucket() {
        return SaltyFluids.SALT_WATER_BUCKET.get();
    }

    @Override
    public BlockState createLegacyBlock(FluidState state) {
        return SaltyFluids.SALT_WATER_BLOCK.get().defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == SaltyFluids.SALT_WATER.get() || fluid == SaltyFluids.FLOWING_SALT_WATER.get();
    }

    @Override
    public FluidType getFluidType() {
        return SaltyFluids.SALT_WATER_TYPE.get();
    }

    @Override
    protected boolean canConvertToSource(Level level) {
        return SaltySeaConfig.SOURCE_CONVERSION.get();
    }

    @Override
    public boolean canConvertToSource(FluidState state, Level level, BlockPos pos) {
        return SaltySeaConfig.SOURCE_CONVERSION.get();
    }

    /**
     * Vanilla water lets anything that isn't water flow down into it. Salt water also refuses fresh water
     * (the two never overwrite each other) and lava (lava meeting salt water is handled by
     * {@link SaltFluidRules}: obsidian, and the salt water boils away).
     */
    @Override
    public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
        return direction == Direction.DOWN
                && !fluid.is(FluidTags.WATER)
                && !fluid.is(FluidTags.LAVA)
                && !SaltWater.isSalt(fluid);
    }

    public static class Flowing extends SaltWaterFluid {
        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }

    public static class Source extends SaltWaterFluid {
        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }
}
