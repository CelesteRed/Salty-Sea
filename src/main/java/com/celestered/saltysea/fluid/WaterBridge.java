package com.celestered.saltysea.fluid;

import com.celestered.saltysea.registry.SaltyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * "Salt water counts as water", for the water checks the ocean-life mixins wrap (vanilla and mod mobs,
 * fishing, sea plants). Each method answers only the salt half: callers OR it with the original result.
 */
public final class WaterBridge {
    private WaterBridge() {}

    /** {@code state.is(FluidTags.WATER)}. */
    public static boolean tag(FluidState state, TagKey<Fluid> tag) {
        return FluidTags.WATER.equals(tag) && SaltWater.isSalt(state);
    }

    /** {@code state.is(Blocks.WATER)}. */
    public static boolean block(BlockState state, Block block) {
        return block == Blocks.WATER && SaltWater.isSaltBlock(state);
    }

    /** {@code state.is(Fluids.WATER)} (a source) or {@code state.is(Fluids.FLOWING_WATER)}. */
    public static boolean fluid(FluidState state, Fluid fluid) {
        Fluid type = state.getType();
        return (fluid == Fluids.WATER && type == SaltyFluids.SALT_WATER.get())
                || (fluid == Fluids.FLOWING_WATER && type == SaltyFluids.FLOWING_SALT_WATER.get());
    }

    /** {@code level.isWaterAt(pos)}. */
    public static boolean at(LevelReader level, BlockPos pos) {
        return SaltWater.isSalt(level.getFluidState(pos));
    }
}
