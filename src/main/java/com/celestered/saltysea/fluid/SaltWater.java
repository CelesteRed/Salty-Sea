package com.celestered.saltysea.fluid;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.registry.SaltyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Small helpers shared by the fluid rules, worldgen, mixins and commands. */
public final class SaltWater {
    private SaltWater() {}

    public static boolean isSalt(Fluid fluid) {
        return fluid == SaltyFluids.SALT_WATER.get() || fluid == SaltyFluids.FLOWING_SALT_WATER.get();
    }

    public static boolean isSalt(FluidState state) {
        return isSalt(state.getType());
    }

    public static boolean isSaltBlock(BlockState state) {
        return state.is(SaltyFluids.SALT_WATER_BLOCK.get());
    }

    /** Plain {@code minecraft:water} or {@code flowing_water}, not salt water and not modded "water". */
    public static boolean isFresh(Fluid fluid) {
        return fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
    }

    /** The salt water block that matches a fresh water block level for level (0 = source ... 15). */
    public static BlockState saltBlockFor(BlockState freshWaterBlock) {
        return SaltyFluids.SALT_WATER_BLOCK.get().defaultBlockState()
                .setValue(LiquidBlock.LEVEL, freshWaterBlock.getValue(LiquidBlock.LEVEL));
    }

    /** The fresh water block that matches a salt water block (used by {@code /saltysea revert}). */
    public static BlockState freshBlockFor(BlockState saltWaterBlock) {
        return Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, saltWaterBlock.getValue(LiquidBlock.LEVEL));
    }

    /** Salt water fluid state with the same amount and falling flag as the given fresh water state. */
    public static FluidState saltStateFor(FluidState fresh) {
        if (fresh.isSource()) {
            return SaltyFluids.SALT_WATER.get().defaultFluidState();
        }
        FlowingFluid flowing = SaltyFluids.FLOWING_SALT_WATER.get();
        return flowing.getFlowing(fresh.getAmount(), fresh.getValue(FlowingFluid.FALLING));
    }

    /** Number of the 6 neighbours that hold salt water. */
    public static int saltNeighbours(LevelReader level, BlockPos pos) {
        int count = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.values()) {
            cursor.setWithOffset(pos, direction);
            if (isSalt(level.getFluidState(cursor))) {
                count++;
            }
        }
        return count;
    }

    /** True below the deep-salt line (default Y 0) in a deep-salt dimension (default only the overworld). */
    public static boolean isDeep(Level level, BlockPos pos) {
        return isDeep(level, pos.getY());
    }

    public static boolean isDeep(Level level, int y) {
        return SaltySeaConfig.DEEP_ENABLED.get()
                && y < SaltySeaConfig.DEEP_SALT_Y.get()
                && SaltySeaConfig.isDeepDimension(level.dimension());
    }

    /**
     * Whether fresh water coming out of a waterlogged block here counts as salt water anyway: below the
     * deep-salt line. (Blocks in the sea hold real salt water, see {@link SaltLogging}.)
     */
    public static boolean saltyContext(Level level, BlockPos pos) {
        return isDeep(level, pos);
    }
}
