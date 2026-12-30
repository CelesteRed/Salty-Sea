package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltWater;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Counts as water" for ocean life, and only inside this list of vanilla classes: spawning of fish, squid,
 * dolphins, guardians, drowned and turtles, their AI and pathing, floating items and XP, fishing, conduits,
 * boats, and sea plants (kelp, seagrass, sea pickles, coral, bubble columns), which can be placed in salt water
 * and then hold salt water ({@code SaltLogging}). Kelp doesn't grow there ({@link GrowingPlantMixin}). Machines,
 * bottles, farmland and recipes are not in the list, so they keep refusing salt water.
 */
@Mixin(targets = {
        "net.minecraft.world.entity.animal.WaterAnimal",
        "net.minecraft.world.entity.animal.TropicalFish",
        "net.minecraft.world.entity.animal.Turtle",
        "net.minecraft.world.entity.animal.Turtle$TurtleGoHomeGoal",
        "net.minecraft.world.entity.animal.Turtle$TurtleGoToWaterGoal",
        "net.minecraft.world.entity.animal.Turtle$TurtlePathNavigation",
        "net.minecraft.world.entity.animal.Dolphin$DolphinSwimToTreasureGoal",
        "net.minecraft.world.entity.animal.Squid$SquidFleeGoal",
        "net.minecraft.world.entity.GlowSquid",
        "net.minecraft.world.entity.monster.Drowned",
        "net.minecraft.world.entity.monster.Drowned$DrownedGoToWaterGoal",
        "net.minecraft.world.entity.monster.Guardian",
        "net.minecraft.world.entity.monster.EnderMan",
        "net.minecraft.world.entity.monster.breeze.LongJump",
        "net.minecraft.world.entity.ai.behavior.TryFindWater",
        "net.minecraft.world.entity.ai.behavior.TryFindLand",
        "net.minecraft.world.entity.ai.behavior.TryFindLandNearWater",
        "net.minecraft.world.entity.ai.behavior.AnimalPanic",
        "net.minecraft.world.entity.ai.goal.PanicGoal",
        "net.minecraft.world.entity.ai.goal.TryFindWaterGoal",
        "net.minecraft.world.entity.ai.goal.DolphinJumpGoal",
        "net.minecraft.world.entity.ai.util.GoalUtils",
        "net.minecraft.world.level.pathfinder.SwimNodeEvaluator",
        "net.minecraft.world.level.pathfinder.WalkNodeEvaluator",
        "net.minecraft.world.entity.ExperienceOrb",
        "net.minecraft.world.entity.projectile.FishingHook",
        "net.minecraft.world.entity.vehicle.Boat",
        "net.minecraft.world.level.block.SpreadingSnowyDirtBlock",
        "net.minecraft.world.level.block.entity.ConduitBlockEntity",
        "net.minecraft.world.level.block.KelpBlock",
        "net.minecraft.world.level.block.SeagrassBlock",
        "net.minecraft.world.level.block.TallSeagrassBlock",
        "net.minecraft.world.level.block.DoublePlantBlock",
        "net.minecraft.world.level.block.SeaPickleBlock",
        "net.minecraft.world.level.block.BaseCoralPlantTypeBlock",
        "net.minecraft.world.level.block.BubbleColumnBlock"
})
public abstract class OceanLifeMixin {

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean saltysea$saltCountsAsWaterTag(FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || (FluidTags.WATER.equals(tag) && SaltWater.isSalt(state));
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean saltysea$saltCountsAsWaterBlock(BlockState state, Block block, Operation<Boolean> original) {
        return original.call(state, block) || (block == Blocks.WATER && SaltWater.isSaltBlock(state));
    }

    @WrapOperation(method = "*", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;isWaterAt(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean saltysea$saltCountsAsWaterAt(Level level, BlockPos pos, Operation<Boolean> original) {
        return original.call(level, pos) || SaltWater.isSalt(level.getFluidState(pos));
    }
}
