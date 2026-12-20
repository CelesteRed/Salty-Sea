package com.celestered.saltysea.mixin.create;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyFluids;
import com.simibubi.create.content.fluids.OpenEndedPipe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * An open pipe end drawing from a waterlogged block below the deep line gets salt water. (Salt-waterlogged
 * blocks already hold salt water, so the pipe gets salt from them anyway.)
 */
@Mixin(OpenEndedPipe.class)
public abstract class OpenEndedPipeMixin {
    @Shadow private Level world;
    @Shadow private BlockPos outputPos;

    @ModifyVariable(method = "removeFluidFromSpace", at = @At("STORE"), ordinal = 0)
    private FluidState saltysea$waterloggedSeaBlockGivesSalt(FluidState fluidState) {
        if (world == null || outputPos == null || !SaltySeaConfig.SALTY_WATERLOGGED_PICKUP.get() || !SaltWater.isFresh(fluidState.getType())) {
            return fluidState;
        }
        BlockState state = world.getBlockState(outputPos);
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)
                && SaltWater.saltyContext(world, outputPos)) {
            return SaltyFluids.SALT_WATER.get().defaultFluidState();
        }
        return fluidState;
    }
}
