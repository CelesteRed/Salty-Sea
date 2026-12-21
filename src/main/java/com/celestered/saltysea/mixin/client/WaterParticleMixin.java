package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.fluid.WaterBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Bubbles and current particles live while they are in water and pop outside it. In salt water they popped at
 * once (breathing bubbles, bubble columns, Tide's fish trails, whirlpools).
 */
@Mixin(targets = {
        "net.minecraft.client.particle.BubbleParticle",
        "net.minecraft.client.particle.BubbleColumnUpParticle",
        "net.minecraft.client.particle.WaterCurrentDownParticle"
})
public abstract class WaterParticleMixin {

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean saltysea$tag(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || WaterBridge.tag(state, tag);
    }
}
