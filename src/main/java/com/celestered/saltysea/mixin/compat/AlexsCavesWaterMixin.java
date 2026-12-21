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
 * Alex's Caves in salt water. The Abyssal Chasm is below Y 0, where all water is salt, so without this its
 * creatures (deep ones, hullbreaker, lanternfish, sea pigs, tripodfish, trilocaris, gossamer worms, mine
 * guardians) could not spawn or wander, and its tube worms, mussels, ocean flora and vents broke or stopped.
 */
@Pseudo
@Mixin(targets = {
        "com.github.alexmodguy.alexscaves.server.block.GeothermalVentBlock",
        "com.github.alexmodguy.alexscaves.server.block.LicorootVineBlock",
        "com.github.alexmodguy.alexscaves.server.block.MusselBlock",
        "com.github.alexmodguy.alexscaves.server.block.OceanFloraBlock",
        "com.github.alexmodguy.alexscaves.server.block.PingPongSpongeBlock",
        "com.github.alexmodguy.alexscaves.server.block.TubeWormBlock",
        "com.github.alexmodguy.alexscaves.server.entity.ai.AnimalRandomlySwimGoal",
        "com.github.alexmodguy.alexscaves.server.entity.ai.DeepOneWanderGoal",
        "com.github.alexmodguy.alexscaves.server.entity.item.AlexsCavesBoatEntity",
        "com.github.alexmodguy.alexscaves.server.entity.item.AlexsCavesChestBoatEntity",
        "com.github.alexmodguy.alexscaves.server.entity.item.DepthChargeEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.DeepOneBaseEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.GossamerWormEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.HullbreakerEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.LanternfishEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.LanternfishEntity$SwimInSchoolGoal",
        "com.github.alexmodguy.alexscaves.server.entity.living.LuxtructosaurusEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.MineGuardianEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.RadgillEntity$WanderGoal",
        "com.github.alexmodguy.alexscaves.server.entity.living.SeaPigEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.SeaPigEntity$WanderGoal",
        "com.github.alexmodguy.alexscaves.server.entity.living.SweetishFishEntity$WanderGoal",
        "com.github.alexmodguy.alexscaves.server.entity.living.TremorsaurusEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.TrilocarisEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.TrilocarisEntity$WanderGoal",
        "com.github.alexmodguy.alexscaves.server.entity.living.TripodfishEntity",
        "com.github.alexmodguy.alexscaves.server.entity.living.TripodfishEntity$WanderGoal",
        "com.github.alexmodguy.alexscaves.server.item.MagicConchItem",
        "com.github.alexmodguy.alexscaves.server.item.MarineSnowItem"
})
public abstract class AlexsCavesWaterMixin {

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
