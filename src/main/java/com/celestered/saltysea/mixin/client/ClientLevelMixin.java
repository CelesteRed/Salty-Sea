package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.fluid.SaltLogging;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The client shows a block you place before the server answers. Salt that guess the way the server will, so
 * seagrass or a slab placed in the sea holds salt water from the first frame instead of flashing fresh water (or
 * dry). Only guesses: blocks the server sends are already right and are left alone.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Shadow @Final private BlockStatePredictionHandler blockStatePredictionHandler;

    @ModifyVariable(method = "setBlock", at = @At("HEAD"), argsOnly = true)
    private BlockState saltysea$predictSalt(BlockState state, @Local(argsOnly = true) BlockPos pos) {
        return blockStatePredictionHandler.isPredicting() ? SaltLogging.onSetBlock((ClientLevel) (Object) this, pos, state) : state;
    }
}
