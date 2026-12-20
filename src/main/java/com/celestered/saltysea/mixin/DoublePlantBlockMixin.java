package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Breaking the top of salt-waterlogged tall seagrass leaves salt water where the bottom was, not air.
 * (Vanilla puts water back only for water; the water it puts back becomes salt water in {@code SaltLogging}.)
 */
@Mixin(DoublePlantBlock.class)
public abstract class DoublePlantBlockMixin {
    @WrapOperation(method = "preventDropFromBottomPart", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/world/level/material/Fluid;)Z"))
    private static boolean saltysea$saltRefills(FluidState state, Fluid fluid, Operation<Boolean> original) {
        return original.call(state, fluid) || (fluid == Fluids.WATER && SaltWater.isSalt(state) && state.isSource());
    }
}
