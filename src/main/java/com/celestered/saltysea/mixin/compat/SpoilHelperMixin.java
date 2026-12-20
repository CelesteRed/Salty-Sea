package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.curing.Curing;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mrbysco.spoiled.recipe.SpoilRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Spoiled: salt-cured food takes {@code spoilTimeMultiplier} times longer to spoil. Spoiled re-reads the
 * spoil time every update, so food that had already started spoiling keeps its progress and only the time
 * left gets longer.
 */
@Pseudo
@Mixin(targets = "com.mrbysco.spoiled.util.SpoilHelper")
public abstract class SpoilHelperMixin {
    @WrapOperation(method = "updateSpoilingStack", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mrbysco/spoiled/recipe/SpoilRecipe;getSpoilTime()I"))
    private static int saltysea$curedFoodSpoilsSlower(SpoilRecipe recipe, Operation<Integer> original, @Local(argsOnly = true) ItemStack stack) {
        int time = original.call(recipe);
        if (Curing.isCured(stack)) {
            return (int) Math.min(Integer.MAX_VALUE, Math.round(time * SaltySeaConfig.CURING_SPOIL_TIME_MULTIPLIER.get()));
        }
        return time;
    }
}
