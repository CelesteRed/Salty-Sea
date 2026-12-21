package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.fluid.WaterBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tide: casting into salt water. Tide's own bobber only accepts {@code FluidTags.WATER} as its water medium (it
 * ignores its {@code tide:types/water_fishing} tag), so in the sea it sank like in air and nothing bit. Also its
 * fish spawn rule and amphibious fish looking for water. Which fish you catch: see TideSaltwaterConditionMixin.
 */
@Pseudo
@Mixin(targets = {
        "com.li64.tide.data.fishing.mediums.WaterMedium",
        "com.li64.tide.registries.entities.fish.TideFishEntity",
        "com.li64.tide.registries.entities.fish.AmphibiousFish$AmphibiousFishGoToWaterGoal"
})
public abstract class TideWaterMixin {

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean saltysea$tag(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || WaterBridge.tag(state, tag);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean saltysea$block(BlockState state, Block block, Operation<Boolean> original) {
        return original.call(state, block) || WaterBridge.block(state, block);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/world/level/material/Fluid;)Z"))
    private static boolean saltysea$fluid(FluidState state, Fluid fluid, Operation<Boolean> original) {
        return original.call(state, fluid) || WaterBridge.fluid(state, fluid);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean saltysea$waterAtLevel(Level level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || WaterBridge.at(level, pos);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean saltysea$waterAtServerLevel(ServerLevel level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || WaterBridge.at(level, pos);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean saltysea$waterAtLevelReader(LevelReader level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || WaterBridge.at(level, pos);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelAccessor;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean saltysea$waterAtLevelAccessor(LevelAccessor level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || WaterBridge.at(level, pos);
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/ServerLevelAccessor;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean saltysea$waterAtServerLevelAccessor(ServerLevelAccessor level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || WaterBridge.at(level, pos);
    }
}
