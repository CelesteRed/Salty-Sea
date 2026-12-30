package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltLogging;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Keeps salt water salt when code writes to the chunk directly instead of through {@code Level.setBlock}
 * ({@link LevelMixin}). Server side only.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    @Shadow @Final Level level;

    @ModifyVariable(method = "setBlockState", at = @At("HEAD"), argsOnly = true)
    private BlockState saltysea$keepSaltWater(BlockState state, @Local(argsOnly = true) BlockPos pos) {
        if (level.isClientSide()) {
            return state;
        }
        return SaltLogging.onSetBlock((LevelChunk) (Object) this, pos, state);
    }
}
