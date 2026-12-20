package com.celestered.saltysea.fluid;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.registry.SaltyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.InteractionInformation;

/**
 * Block-level rules between salt water, fresh water and lava. NeoForge runs these from
 * {@code LiquidBlock.onPlace} and {@code neighborChanged}, for the block at {@code pos} against its
 * neighbours above and on the four sides ({@code relativePos}).
 */
public final class SaltFluidRules {
    private SaltFluidRules() {}

    public static void register() {
        // Lava with salt water above or beside it: the lava turns to obsidian and the salt water boils away.
        FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new InteractionInformation(
                (level, pos, relativePos, state) -> lavaRuleOn() && SaltWater.isSalt(level.getFluidState(relativePos)),
                (level, pos, relativePos, state) -> lavaMeetsSalt(level, pos, relativePos)));

        // Salt water with lava above or beside it: same result.
        FluidInteractionRegistry.addInteraction(SaltyFluids.SALT_WATER_TYPE.get(), new InteractionInformation(
                (level, pos, relativePos, state) -> lavaRuleOn() && level.getFluidState(relativePos).is(FluidTags.LAVA),
                (level, pos, relativePos, state) -> lavaMeetsSalt(level, relativePos, pos)));

        // Fresh water turns salty below the deep-salt line, or when enough of its neighbours are salt water.
        FluidInteractionRegistry.addInteraction(NeoForgeMod.WATER_TYPE.value(), new InteractionInformation(
                SaltFluidRules::freshWaterShouldTurnSalty,
                (level, pos, relativePos, state) -> level.setBlockAndUpdate(pos, SaltWater.saltStateFor(state).createLegacyBlock())));
    }

    private static boolean lavaRuleOn() {
        return SaltySeaConfig.LAVA_MODE.get() == SaltySeaConfig.LavaMode.OBSIDIAN_EVAPORATE;
    }

    private static void lavaMeetsSalt(Level level, BlockPos lavaPos, BlockPos saltPos) {
        level.setBlockAndUpdate(lavaPos, Blocks.OBSIDIAN.defaultBlockState());
        if (SaltWater.isSaltBlock(level.getBlockState(saltPos))) {
            level.setBlockAndUpdate(saltPos, Blocks.AIR.defaultBlockState());
        }
        level.levelEvent(LevelEvent.LAVA_FIZZ, lavaPos, 0);
        level.levelEvent(LevelEvent.LAVA_FIZZ, saltPos, 0);
    }

    private static boolean freshWaterShouldTurnSalty(Level level, BlockPos pos, BlockPos relativePos, FluidState state) {
        // NeoForge asks once per neighbour direction; the first one asked is the block above.
        // Only answer then, so the (6-neighbour) check runs once per update instead of five times.
        if (relativePos.getY() <= pos.getY() || level.isClientSide()) {
            return false;
        }
        if (!SaltWater.isFresh(state.getType())) {
            return false;
        }
        BlockState block = level.getBlockState(pos);
        if (!block.is(Blocks.WATER)) {
            return false;
        }
        if (SaltWater.isDeep(level, pos)) {
            return true;
        }
        int threshold = SaltySeaConfig.FRESH_TO_SALT_NEIGHBOURS.get();
        return threshold > 0 && SaltWater.saltNeighbours(level, pos) >= threshold;
    }
}
