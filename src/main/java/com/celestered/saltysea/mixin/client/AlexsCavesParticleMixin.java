package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.fluid.WaterBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Alex's Caves tube worm and tremor particles in salt water.
 */
@Pseudo
@Mixin(targets = {
        "com.github.alexmodguy.alexscaves.client.particle.TubeWormParticle",
        "com.github.alexmodguy.alexscaves.client.particle.WaterTremorParticle"
})
public abstract class AlexsCavesParticleMixin {

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean saltysea$tag(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || WaterBridge.tag(state, tag);
    }
}
