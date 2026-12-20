package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Natural spawning: the {@code IN_WATER} placement (fish, squid, dolphins, guardians, drowned...) accepts salt
 * water. {@code SpawnPlacementTypes} is an interface, so the check is widened where it is called.
 */
@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsMixin {
    @WrapOperation(method = "isSpawnPositionOk", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/SpawnPlacementType;isSpawnPositionOk(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntityType;)Z"))
    private static boolean saltysea$inWaterAcceptsSalt(SpawnPlacementType type, LevelReader level, BlockPos pos, EntityType<?> entityType,
                                                      Operation<Boolean> original) {
        if (original.call(type, level, pos, entityType)) {
            return true;
        }
        if (type != SpawnPlacementTypes.IN_WATER || entityType == null || !level.getWorldBorder().isWithinBounds(pos)) {
            return false;
        }
        BlockPos above = pos.above();
        return SaltWater.isSalt(level.getFluidState(pos)) && !level.getBlockState(above).isRedstoneConductor(level, above);
    }
}
