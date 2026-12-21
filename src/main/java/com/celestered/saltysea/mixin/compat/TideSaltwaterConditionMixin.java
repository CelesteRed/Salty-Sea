package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.fluid.SaltWater;
import com.li64.tide.data.fishing.FishingContext;
import com.li64.tide.data.fishing.conditions.types.SaltwaterCondition;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tide: a bobber in salt water catches saltwater fish and one in fresh water catches freshwater fish. Tide
 * decides by its biome tag {@code tide:is_saltwater}, which misses salt water outside it (Hybrid Aquatic
 * trenches, coasts) and counts fresh island ponds in ocean biomes as sea. Without a bobber (journal, commands)
 * or in any other fluid, Tide's biome rule stays.
 */
@Mixin(SaltwaterCondition.class)
public abstract class TideSaltwaterConditionMixin {
    @ModifyReturnValue(method = "test", at = @At("RETURN"))
    private boolean saltysea$saltWaterIsSaltwater(boolean original, @Local(argsOnly = true) FishingContext context) {
        if (context.hook() == null || context.level() == null || !"water".equals(context.medium())) {
            return original;
        }
        FluidState fluid = context.level().getFluidState(context.blockPos());
        if (SaltWater.isSalt(fluid)) {
            return true;
        }
        return SaltWater.isFresh(fluid.getType()) ? false : original;
    }
}
