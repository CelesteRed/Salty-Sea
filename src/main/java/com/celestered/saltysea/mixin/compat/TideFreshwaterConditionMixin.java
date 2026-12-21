package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.fluid.SaltWater;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.conditions.types.FreshwaterCondition;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The other half of {@link TideSaltwaterConditionMixin}: fresh water catches freshwater fish, salt water doesn't. */
@Mixin(FreshwaterCondition.class)
public abstract class TideFreshwaterConditionMixin {
    @ModifyReturnValue(method = "test", at = @At("RETURN"))
    private boolean saltysea$freshWaterIsFreshwater(boolean original, @Local(argsOnly = true) FishingContext context) {
        if (context.hook() == null || context.level() == null || !"water".equals(context.medium())) {
            return original;
        }
        FluidState fluid = context.level().getFluidState(context.blockPos());
        if (SaltWater.isSalt(fluid)) {
            return false;
        }
        return SaltWater.isFresh(fluid.getType()) ? true : original;
    }
}
