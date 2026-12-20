package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltWater;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Salt water never flows down into fresh water and replaces it (salt water refuses fresh water the same way). */
@Mixin(WaterFluid.class)
public abstract class WaterFluidMixin {
    @Inject(method = "canBeReplacedWith", at = @At("RETURN"), cancellable = true)
    private void saltysea$saltDoesNotReplaceFresh(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction,
                                                  CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && SaltWater.isSalt(fluid)) {
            cir.setReturnValue(false);
        }
    }
}
