package com.celestered.saltysea.mixin;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltLogging;
import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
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

    /** Salt water can run into any block water can run into (it is offered to the block as water). */
    @WrapOperation(method = "canHoldFluid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/LiquidBlockContainer;canPlaceLiquid(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/Fluid;)Z"))
    private boolean saltysea$saltCanWaterlog(LiquidBlockContainer container, Player player, BlockGetter level, BlockPos pos, BlockState state,
                                            Fluid fluid, Operation<Boolean> original) {
        if (SaltWater.isSalt(fluid) && SaltLogging.canHoldSalt(state)) {
            return original.call(container, player, level, pos, state, SaltLogging.freshEquivalent(fluid));
        }
        return original.call(container, player, level, pos, state, fluid);
    }

    /** ... and waterlogs it the way water would, with salt water. */
    @WrapOperation(method = "spreadTo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/LiquidBlockContainer;placeLiquid(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"))
    private boolean saltysea$saltWaterlogs(LiquidBlockContainer container, LevelAccessor level, BlockPos pos, BlockState state,
                                          FluidState fluid, Operation<Boolean> original) {
        if (SaltWater.isSalt(fluid) && SaltLogging.canHoldSalt(state)) {
            FluidState fresh = SaltLogging.freshEquivalent(fluid);
            return SaltLogging.placeAsSalt(pos, () -> original.call(container, level, pos, state, fresh));
        }
        return original.call(container, level, pos, state, fluid);
    }
}
