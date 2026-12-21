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
 * Alex's Mobs in salt water: the spawn rules of its sea mobs (orca, cachalot whale, sharks, lobster, giant squid,
 * comb jelly, blobfish...) and the AI that looks for water to swim, dive, jump and hunt in.
 */
@Pseudo
@Mixin(targets = {
        "com.github.alexthe666.alexsmobs.block.BlockTriopsEggs",
        "com.github.alexthe666.alexsmobs.entity.EntityAlligatorSnappingTurtle",
        "com.github.alexthe666.alexsmobs.entity.EntityBlobfish",
        "com.github.alexthe666.alexsmobs.entity.EntityBoneSerpent",
        "com.github.alexthe666.alexsmobs.entity.EntityCachalotWhale",
        "com.github.alexthe666.alexsmobs.entity.EntityCatfish",
        "com.github.alexthe666.alexsmobs.entity.EntityCombJelly",
        "com.github.alexthe666.alexsmobs.entity.EntityCosmicCod",
        "com.github.alexthe666.alexsmobs.entity.EntityDevilsHolePupfish",
        "com.github.alexthe666.alexsmobs.entity.EntityFlyingFish$GlideGoal",
        "com.github.alexthe666.alexsmobs.entity.EntityFrilledShark",
        "com.github.alexthe666.alexsmobs.entity.EntityFroststalker",
        "com.github.alexthe666.alexsmobs.entity.EntityGiantSquid",
        "com.github.alexthe666.alexsmobs.entity.EntityGiantSquid$AIDeepwaterSwimming",
        "com.github.alexthe666.alexsmobs.entity.EntityGust",
        "com.github.alexthe666.alexsmobs.entity.EntityHammerheadShark",
        "com.github.alexthe666.alexsmobs.entity.EntityHammerheadShark$CirclePreyGoal",
        "com.github.alexthe666.alexsmobs.entity.EntityLaviathan",
        "com.github.alexthe666.alexsmobs.entity.EntityLobster",
        "com.github.alexthe666.alexsmobs.entity.EntityMantisShrimp$FollowOwner",
        "com.github.alexthe666.alexsmobs.entity.EntityMimicOctopus",
        "com.github.alexthe666.alexsmobs.entity.EntityMimicOctopus$AISwim",
        "com.github.alexthe666.alexsmobs.entity.EntityOrca",
        "com.github.alexthe666.alexsmobs.entity.EntitySeaBear$AvoidCircleAI",
        "com.github.alexthe666.alexsmobs.entity.EntitySkelewag",
        "com.github.alexthe666.alexsmobs.entity.EntityStradpole$StradpoleAISwim",
        "com.github.alexthe666.alexsmobs.entity.EntityTerrapin",
        "com.github.alexthe666.alexsmobs.entity.EntityTiger",
        "com.github.alexthe666.alexsmobs.entity.EntityTriops$LayEggGoal",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAIFindWater",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAIFindWaterLava",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAIHerdPanic",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAILeaveWater",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAILeaveWaterLava",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAIRandomSwimming",
        "com.github.alexthe666.alexsmobs.entity.ai.AnimalAISwimBottom",
        "com.github.alexthe666.alexsmobs.entity.ai.BoneSerpentAIFindLava",
        "com.github.alexthe666.alexsmobs.entity.ai.BoneSerpentAIJump",
        "com.github.alexthe666.alexsmobs.entity.ai.BoneSerpentAIMeleeJump",
        "com.github.alexthe666.alexsmobs.entity.ai.BoneSerpentNodeProcessor",
        "com.github.alexthe666.alexsmobs.entity.ai.BottomFeederAIWander",
        "com.github.alexthe666.alexsmobs.entity.ai.CrocodileAIRandomSwimming",
        "com.github.alexthe666.alexsmobs.entity.ai.KangarooAIMelee",
        "com.github.alexthe666.alexsmobs.entity.ai.LavaAndWaterAIRandomSwimming",
        "com.github.alexthe666.alexsmobs.entity.ai.MantisShrimpAIBreakBlocks",
        "com.github.alexthe666.alexsmobs.entity.ai.OrcaAIJump",
        "com.github.alexthe666.alexsmobs.entity.ai.OrcaAIMeleeJump",
        "com.github.alexthe666.alexsmobs.entity.ai.PlatypusAIDigForItems",
        "com.github.alexthe666.alexsmobs.entity.ai.RaccoonAIWash",
        "com.github.alexthe666.alexsmobs.entity.ai.SealAIDiveForItems",
        "com.github.alexthe666.alexsmobs.entity.ai.SemiAquaticAIRandomSwimming",
        "com.github.alexthe666.alexsmobs.entity.ai.ShoebillAIFish",
        "com.github.alexthe666.alexsmobs.entity.ai.SnowLeopardAIMelee",
        "com.github.alexthe666.alexsmobs.entity.ai.TameableAIFollowOwnerWater",
        "com.github.alexthe666.alexsmobs.entity.ai.WarpedToadAIRandomSwimming",
        "com.github.alexthe666.alexsmobs.event.ServerEvents"
})
public abstract class AlexsMobsWaterMixin {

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
