package com.celestered.saltysea.mixin;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyFluids;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Bucketing a waterlogged coral fan, sea pickle or shipwreck stair in the sea gives salt water, not fresh water. */
@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
    @WrapOperation(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BucketPickup;pickupBlock(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack saltysea$waterloggedSeaBlockGivesSalt(BucketPickup pickup, Player player, LevelAccessor level, BlockPos pos,
                                                           BlockState state, Operation<ItemStack> original) {
        ItemStack result = original.call(pickup, player, level, pos, state);
        if (result.is(Items.WATER_BUCKET) && !(state.getBlock() instanceof LiquidBlock) && level instanceof Level realLevel
                && SaltySeaConfig.SALTY_WATERLOGGED_PICKUP.get() && SaltWater.saltyContext(realLevel, pos)) {
            return new ItemStack(SaltyFluids.SALT_WATER_BUCKET.get());
        }
        return result;
    }
}
