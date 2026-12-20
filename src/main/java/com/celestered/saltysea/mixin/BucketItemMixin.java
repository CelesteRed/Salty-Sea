package com.celestered.saltysea.mixin;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltLogging;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyFluids;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Buckets and waterlogged blocks: a salt water bucket waterlogs a slab, stair or coral fan with salt water,
 * and bucketing a salt-waterlogged block gives salt water.
 *
 * <p>Flowing Fluids replaces bucket emptying with its own methods (merged into this class by its mixin);
 * priority 1500 applies this mixin after it, so the same rules reach those methods too.
 */
@Mixin(value = BucketItem.class, priority = 1500)
public abstract class BucketItemMixin {
    private static final String FF_EMPTY = "ff$emptyContents_AndGetRemainder";
    private static final String CAN_PLACE = "Lnet/minecraft/world/level/block/LiquidBlockContainer;canPlaceLiquid(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/Fluid;)Z";

    @WrapOperation(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BucketPickup;pickupBlock(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack saltysea$saltWaterloggedGivesSalt(BucketPickup pickup, Player player, LevelAccessor level, BlockPos pos,
                                                       BlockState state, Operation<ItemStack> original) {
        ItemStack result = original.call(pickup, player, level, pos, state);
        if (result.is(Items.WATER_BUCKET) && !(state.getBlock() instanceof LiquidBlock) && level instanceof Level realLevel
                && (SaltWater.isSalt(state.getFluidState())
                    || (SaltySeaConfig.SALTY_WATERLOGGED_PICKUP.get() && SaltWater.saltyContext(realLevel, pos)))) {
            return new ItemStack(SaltyFluids.SALT_WATER_BUCKET.get());
        }
        return result;
    }

    @WrapOperation(method = {"emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
            "canBlockContainFluid"}, at = @At(value = "INVOKE", target = CAN_PLACE))
    private boolean saltysea$saltCanWaterlog(LiquidBlockContainer container, Player player, BlockGetter level, BlockPos pos, BlockState state,
                                            Fluid fluid, Operation<Boolean> original) {
        if (SaltWater.isSalt(fluid) && SaltLogging.canHoldSalt(state)) {
            return original.call(container, player, level, pos, state, SaltLogging.freshEquivalent(fluid));
        }
        return original.call(container, player, level, pos, state, fluid);
    }

    @WrapOperation(method = "emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/LiquidBlockContainer;placeLiquid(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"))
    private boolean saltysea$saltWaterlogs(LiquidBlockContainer container, LevelAccessor level, BlockPos pos, BlockState state,
                                          FluidState fluid, Operation<Boolean> original) {
        if (SaltWater.isSalt(fluid) && SaltLogging.canHoldSalt(state)) {
            FluidState fresh = SaltLogging.freshEquivalent(fluid);
            return SaltLogging.placeAsSalt(pos, () -> original.call(container, level, pos, state, fresh));
        }
        return original.call(container, level, pos, state, fluid);
    }

    // ------------------------------------------------------------ Flowing Fluids' bucket code

    /**
     * Flowing Fluids only aims a bucket at the waterloggable block it hit when the bucket holds water; with salt
     * water it aims at the block in front. Aim at the waterloggable block instead when it can take water.
     */
    @ModifyVariable(method = FF_EMPTY, require = 0, at = @At("HEAD"), argsOnly = true)
    private BlockPos saltysea$ffSaltAimsLikeWater(BlockPos pos, @Local(argsOnly = true) Level level,
                                                 @Local(argsOnly = true) BlockHitResult hit) {
        if (hit == null || !SaltWater.isSalt(((BucketItem) (Object) this).content)
                || !pos.equals(hit.getBlockPos().relative(hit.getDirection()))) {
            return pos;
        }
        BlockPos hitPos = hit.getBlockPos();
        BlockState hitState = level.getBlockState(hitPos);
        if (hitState.getBlock() instanceof LiquidBlockContainer container && SaltLogging.canHoldSalt(hitState)
                && !SaltLogging.isSalty(hitState) && hitState.getFluidState().isEmpty()
                && container.canPlaceLiquid(null, level, hitPos, hitState, Fluids.WATER)) {
            return hitPos;
        }
        return pos;
    }

    @WrapOperation(method = FF_EMPTY, require = 0, at = @At(value = "INVOKE", target = CAN_PLACE))
    private boolean saltysea$ffSaltCanWaterlog(LiquidBlockContainer container, Player player, BlockGetter level, BlockPos pos, BlockState state,
                                              Fluid fluid, Operation<Boolean> original) {
        return saltysea$saltCanWaterlog(container, player, level, pos, state, fluid, original);
    }

    @WrapOperation(method = FF_EMPTY, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/LiquidBlockContainer;placeLiquid(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"))
    private boolean saltysea$ffSaltWaterlogs(LiquidBlockContainer container, LevelAccessor level, BlockPos pos, BlockState state,
                                            FluidState fluid, Operation<Boolean> original) {
        return saltysea$saltWaterlogs(container, level, pos, state, fluid, original);
    }
}
