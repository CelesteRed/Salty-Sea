package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Under salt water the camera reports water, so underwater fog, Water Vision and shaders behave as in water. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @WrapOperation(method = "getFluidInCamera", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean saltysea$saltIsWaterForFog(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || (FluidTags.WATER.equals(tag) && SaltWater.isSalt(state));
    }
}
