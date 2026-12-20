package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltLogging;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.fluid.SaltyStateAccess;
import com.celestered.saltysea.registry.SaltyFluids;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A {@code salty=true} state that holds water holds salt water: its cached fluid state is salt water, so
 * every {@code getFluidState()} (physics, rendering, buckets, breaking the block) sees salt water.
 *
 * <p>Everything else about the block is unchanged by salt, so when a state asks its block anything (shape,
 * collision, update, rotation, ticks, use, drops) it hands over its {@code salty=false} twin. Blocks never
 * see a salty state that way, which matters for mods that look states up in tables built from their own
 * properties. Whatever new state a block returns from the twin is salted again when it is set in the world
 * ({@code SaltLogging.onSetBlock}).
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin implements SaltyStateAccess {
    @Shadow private FluidState fluidState;

    @Unique private boolean saltysea$canHoldSalt;
    @Unique private boolean saltysea$salty;
    @Unique private BlockState saltysea$twin;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void saltysea$readSalty(Block owner, Reference2ObjectArrayMap<Property<?>, Comparable<?>> values, MapCodec<BlockState> codec,
                                    CallbackInfo ci) {
        // (Some mods build stand-in states with no values at all, e.g. Ponder's placement helper.)
        Comparable<?> salty = values == null ? null : values.get(SaltLogging.SALTY);
        saltysea$canHoldSalt = salty != null;
        saltysea$salty = Boolean.TRUE.equals(salty);
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase;asState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState saltysea$askWithTwin(BlockState state) {
        if (!saltysea$salty) {
            return state;
        }
        BlockState twin = saltysea$twin;
        if (twin == null) {
            twin = saltysea$twin = state.setValue(SaltLogging.SALTY, false);
        }
        return twin;
    }

    /**
     * A new state a block works out from the twin (shape update, rotation, mirroring) keeps the salt while it
     * still holds water. Without this, a salty block set or moved where there is no salt water around (a
     * command, a structure, a contraption) would come out fresh.
     */
    @ModifyReturnValue(method = {
            "updateShape(Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
            "rotate(Lnet/minecraft/world/level/block/Rotation;)Lnet/minecraft/world/level/block/state/BlockState;",
            "mirror(Lnet/minecraft/world/level/block/Mirror;)Lnet/minecraft/world/level/block/state/BlockState;"},
            at = @At("RETURN"))
    private BlockState saltysea$keepSalt(BlockState result) {
        if (saltysea$salty && result != null && SaltLogging.holdsFreshWater(result)) {
            return SaltLogging.salted(result);
        }
        return result;
    }

    @Inject(method = "initCache", at = @At("TAIL"))
    private void saltysea$saltyFluid(CallbackInfo ci) {
        if (saltysea$salty && SaltyFluids.SALT_WATER.isBound() && SaltWater.isFresh(fluidState.getType())) {
            fluidState = SaltWater.saltStateFor(fluidState);
        }
    }

    /**
     * Also on every read: ModernFix builds block state caches lazily and may fill in the fluid without running
     * {@code initCache}. Keeps the salt in the cache field once worked out.
     */
    @ModifyReturnValue(method = "getFluidState", at = @At("RETURN"))
    private FluidState saltysea$saltyFluidOnRead(FluidState fluid) {
        if (!saltysea$salty || !SaltWater.isFresh(fluid.getType()) || !SaltyFluids.SALT_WATER.isBound()) {
            return fluid;
        }
        FluidState salt = SaltWater.saltStateFor(fluid);
        fluidState = salt;
        return salt;
    }

    @Override
    public boolean saltysea$canHoldSalt() {
        return saltysea$canHoldSalt;
    }

    @Override
    public boolean saltysea$isSalty() {
        return saltysea$salty;
    }
}
