package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltLogging;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Function;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gives every block that can hold water (vanilla or modded) the {@code salty} property. */
@Mixin(Block.class)
public abstract class BlockMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/StateDefinition$Builder;create(Ljava/util/function/Function;Lnet/minecraft/world/level/block/state/StateDefinition$Factory;)Lnet/minecraft/world/level/block/state/StateDefinition;"))
    private StateDefinition<Block, BlockState> saltysea$addSaltyProperty(StateDefinition.Builder<Block, BlockState> builder,
                                                                       Function<Block, BlockState> defaultState,
                                                                       StateDefinition.Factory<Block, BlockState> factory,
                                                                       Operation<StateDefinition<Block, BlockState>> original) {
        if (SaltLogging.wantsProperty((Block) (Object) this, ((StateDefinitionBuilderAccessor) builder).saltysea$properties())) {
            builder.add(SaltLogging.SALTY);
        }
        return original.call(builder, defaultState, factory);
    }
}
