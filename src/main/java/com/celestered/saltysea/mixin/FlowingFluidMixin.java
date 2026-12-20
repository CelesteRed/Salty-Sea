package com.celestered.saltysea.mixin;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Deep salt at runtime: fresh water that ticks below the deep-salt line becomes salt water at the same level.
 * (Placement and neighbour changes are handled by the fluid interaction in {@code SaltFluidRules}.)
 * Priority 100 runs this before Flowing Fluids' own tick hook.
 */
@Mixin(value = FlowingFluid.class, priority = 100)
public abstract class FlowingFluidMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void saltysea$deepWaterTurnsSalty(Level level, BlockPos pos, FluidState state, CallbackInfo ci) {
        if (level.isClientSide() || !SaltWater.isFresh(state.getType()) || !SaltySeaConfig.DEEP_RUNTIME.get()
                || !SaltWater.isDeep(level, pos) || !level.getBlockState(pos).is(Blocks.WATER)) {
            return;
        }
        level.setBlockAndUpdate(pos, SaltWater.saltStateFor(state).createLegacyBlock());
        ci.cancel();
    }
}
