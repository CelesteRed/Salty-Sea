package com.celestered.saltysea.mixin;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Kelp (vanilla, and Hybrid Aquatic's bull kelp, delesseria and sargassum) can be placed in salt water but doesn't
 * grow in it, by itself or with bone meal. With Flowing Fluids, Hybrid Aquatic's kelp otherwise grows into the
 * partly full top layer of the sea, where levelling the water breaks it into an item, over and over. With
 * {@code kelpGrows} on it only grows into full salt water, for the same reason.
 */
@Mixin({GrowingPlantHeadBlock.class, GrowingPlantBodyBlock.class})
public abstract class GrowingPlantMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/GrowingPlantHeadBlock;canGrowInto(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean saltysea$notIntoSaltWater(GrowingPlantHeadBlock plant, BlockState state, Operation<Boolean> original) {
        if (!original.call(plant, state)) {
            return false;
        }
        FluidState fluid = state.getFluidState();
        return !SaltWater.isSalt(fluid) || (SaltySeaConfig.KELP_GROWS.get() && fluid.isSource());
    }
}
