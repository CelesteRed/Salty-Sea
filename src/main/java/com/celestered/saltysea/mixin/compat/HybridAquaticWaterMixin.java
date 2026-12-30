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
 * Hybrid Aquatic in salt water: the spawn rules of its fish, squid, octopuses, crabs and minibosses
 * ({@code isWaterAt}), its sea plants, clams, mussels, vents, buoys and bubble columns surviving and growing
 * (except its kelps, which don't grow: {@code GrowingPlantMixin}), and its AI goals. Its freshwater floating
 * plants (jungle lily pad, water hyacinth, water lettuce, cattails) stay fresh-water-only, like vanilla lily pads.
 */
@Pseudo
@Mixin(targets = {
        "dev.hybridlabs.aquatic.block.AeratedSandBlock",
        "dev.hybridlabs.aquatic.block.BaseAnemoneBlock",
        "dev.hybridlabs.aquatic.block.BellBuoyBlock",
        "dev.hybridlabs.aquatic.block.BoneWormsBlock",
        "dev.hybridlabs.aquatic.block.BubbleGeyserBlock",
        "dev.hybridlabs.aquatic.block.BubbleNetBlock",
        "dev.hybridlabs.aquatic.block.BubbleNetBlock$Companion",
        "dev.hybridlabs.aquatic.block.BullKelpBlock",
        "dev.hybridlabs.aquatic.block.BuoyBlock",
        "dev.hybridlabs.aquatic.block.ClamBlock",
        "dev.hybridlabs.aquatic.block.DecorativeBubbleColumnBlock",
        "dev.hybridlabs.aquatic.block.DecorativeBubbleColumnBlock$Companion",
        "dev.hybridlabs.aquatic.block.DelesseriaBlock",
        "dev.hybridlabs.aquatic.block.DepthChargeBlock",
        "dev.hybridlabs.aquatic.block.FloatingSargassumBlock",
        "dev.hybridlabs.aquatic.block.GiantClamBlock",
        "dev.hybridlabs.aquatic.block.GiantThermalVentBlock",
        "dev.hybridlabs.aquatic.block.GrassySandBlock",
        "dev.hybridlabs.aquatic.block.LivingSpongeBlock",
        "dev.hybridlabs.aquatic.block.MessageInABottleBlock",
        "dev.hybridlabs.aquatic.block.MusselBlock",
        "dev.hybridlabs.aquatic.block.OysterBlock",
        "dev.hybridlabs.aquatic.block.RaftBlock",
        "dev.hybridlabs.aquatic.block.RedAlgaeBlock",
        "dev.hybridlabs.aquatic.block.SargassumBlock",
        "dev.hybridlabs.aquatic.block.SeaLettuceBlock",
        "dev.hybridlabs.aquatic.block.ShortRedAlgaeBlock",
        "dev.hybridlabs.aquatic.block.TallRedAlgaeBlock",
        "dev.hybridlabs.aquatic.block.TallSeaLettuceBlock",
        "dev.hybridlabs.aquatic.block.ThermalVentBlock",
        "dev.hybridlabs.aquatic.block.TubeWormBlock",
        "dev.hybridlabs.aquatic.entity.ai.goal.ShrimpCleanGoal",
        "dev.hybridlabs.aquatic.entity.ai.goal.UrchinEatKelpGoal",
        "dev.hybridlabs.aquatic.entity.base.HAMinibossEntity$Companion",
        "dev.hybridlabs.aquatic.entity.base.HAMinionEntity$Companion",
        "dev.hybridlabs.aquatic.entity.cephalopod.ColossalSquidEntity$Companion",
        "dev.hybridlabs.aquatic.entity.cephalopod.FireflySquidEntity$Companion",
        "dev.hybridlabs.aquatic.entity.cephalopod.GiantSquidEntity$Companion",
        "dev.hybridlabs.aquatic.entity.cephalopod.NautilusEntity$Companion",
        "dev.hybridlabs.aquatic.entity.cephalopod.UmbrellaOctopusEntity$Companion",
        "dev.hybridlabs.aquatic.entity.crustacean.HorseshoeCrabEntity$Companion",
        "dev.hybridlabs.aquatic.entity.crustacean.SpiderCrabEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.CarpEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.ClownfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.DragonfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.FlashlightFishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.FlyingFishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.GardenEelEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.HagfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.OarfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.OceanSunfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.ParrotfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.PupfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.SeadragonEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.SeahorseEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.SquirrelfishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.TetraEntity$Companion",
        "dev.hybridlabs.aquatic.entity.fish.TripodFishEntity$Companion",
        "dev.hybridlabs.aquatic.entity.miniboss.HypnautilusEntity$Companion$HypnautilusSyncedMovementGoal",
        "dev.hybridlabs.aquatic.world.UnderwaterExplosionDamageCalculator"
})
public abstract class HybridAquaticWaterMixin {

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
