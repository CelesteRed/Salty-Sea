package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Waterlogged blocks schedule their fluid tick as plain water. When the block holds salt water the tick
 * still runs, so salt water flows out of salt-waterlogged blocks like water flows out of waterlogged ones.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @WrapOperation(method = "tickFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/world/level/material/Fluid;)Z"))
    private boolean saltysea$saltWaterloggedTicks(FluidState state, Fluid fluid, Operation<Boolean> original) {
        return original.call(state, fluid) || (SaltWater.isFresh(fluid) && SaltWater.isSalt(state));
    }
}
