package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import com.celestered.saltysea.compat.deepseas.SaltyAware;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create Deep Seas ballast vent: remembers whether the water it is submerged in is salt water. */
@Pseudo
@Mixin(targets = "com.maxenonyme.createsubmarine.submarine.block.entity.BallastVentBlockEntity")
public abstract class BallastVentMixin implements SaltyAware {
    @Unique
    private boolean saltysea$salty;

    @Override
    public boolean saltysea$isSalty() {
        return saltysea$salty;
    }

    @Inject(method = "isAnyOpenFaceSubmerged", at = @At("HEAD"), require = 0)
    private void saltysea$resetSalty(CallbackInfoReturnable<Boolean> cir) {
        saltysea$salty = false;
    }

    @WrapOperation(method = "isSubmerged", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean saltysea$noteSalt(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        boolean result = original.call(state, tag);
        if (result && SaltWater.isSalt(state)) {
            saltysea$salty = true;
        }
        return result;
    }
}
