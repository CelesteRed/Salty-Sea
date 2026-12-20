package com.celestered.saltysea.mixin;

import com.celestered.saltysea.fluid.SaltLogging;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Walls keep their shapes in tables built from their own properties, so a salty wall state has no entry.
 * Look the shape up for the unsalted twin (salt water doesn't change a wall's shape). Block states already
 * ask with the twin; this covers code that asks the wall block directly.
 */
@Mixin(WallBlock.class)
public abstract class WallBlockMixin {
    @ModifyArg(method = {"getShape", "getCollisionShape"}, at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object saltysea$unsaltedShape(Object state) {
        return state instanceof BlockState blockState && SaltLogging.isSalty(blockState) ? SaltLogging.unsalted(blockState) : state;
    }
}
