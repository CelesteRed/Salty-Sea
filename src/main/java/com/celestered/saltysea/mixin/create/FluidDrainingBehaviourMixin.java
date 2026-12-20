package com.celestered.saltysea.mixin.create;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyFluids;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.fluids.transfer.FluidDrainingBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A hose pulley emptying a salt-waterlogged block (or a waterlogged block below the deep line) pulls salt water. */
@Mixin(FluidDrainingBehaviour.class)
public abstract class FluidDrainingBehaviourMixin {
    @ModifyExpressionValue(method = "pullNext", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/material/Fluids;WATER:Lnet/minecraft/world/level/material/FlowingFluid;"))
    private FlowingFluid saltysea$saltWaterloggedGivesSalt(FlowingFluid original, @Local Level world, @Local(ordinal = 1) BlockPos currentPos) {
        if (SaltWater.isSalt(world.getFluidState(currentPos))
                || (SaltySeaConfig.SALTY_WATERLOGGED_PICKUP.get() && SaltWater.saltyContext(world, currentPos))) {
            return SaltyFluids.SALT_WATER.get();
        }
        return original;
    }
}
