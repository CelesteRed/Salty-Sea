package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.fluid.SaltLogging;
import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Flowing Fluids moves fluid into waterloggable blocks through one helper. Salt water flowing into a
 * waterloggable block waterlogs it with salt water there too (and isn't lost: Flowing Fluids has already
 * taken it from where it came from).
 */
@Pseudo
@Mixin(targets = "traben.flowing_fluids.FFFluidUtils")
public abstract class FlowingFluidsUtilsMixin {
    @WrapOperation(method = "setFluidStateAtPosToNewAmount", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/LiquidBlockContainer;placeLiquid(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"))
    private static boolean saltysea$saltWaterlogs(LiquidBlockContainer container, LevelAccessor level, BlockPos pos, BlockState state,
                                                 FluidState fluid, Operation<Boolean> original) {
        if (SaltWater.isSalt(fluid) && SaltLogging.canHoldSalt(state)) {
            FluidState fresh = SaltLogging.freshEquivalent(fluid);
            return SaltLogging.placeAsSalt(pos, () -> original.call(container, level, pos, state, fresh));
        }
        return original.call(container, level, pos, state, fluid);
    }
}
