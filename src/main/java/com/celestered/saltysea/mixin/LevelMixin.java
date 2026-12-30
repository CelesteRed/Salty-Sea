package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltLogging;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Salts a block before {@code Level.setBlock} starts. Vanilla only tells clients and neighbours about a change
 * if the block in the world afterwards is exactly the one it was asked to set, so salting it later, in the chunk
 * ({@link LevelChunkMixin}, which still covers code that writes to the chunk directly), skipped both: grown kelp
 * stayed invisible and the tip below it never turned into a stem.
 */
@Mixin(Level.class)
public abstract class LevelMixin {
    @ModifyVariable(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), argsOnly = true)
    private BlockState saltysea$saltFirst(BlockState state, @Local(argsOnly = true) BlockPos pos) {
        Level level = (Level) (Object) this;
        return level.isClientSide() ? state : SaltLogging.onSetBlock(level, pos, state);
    }
}
