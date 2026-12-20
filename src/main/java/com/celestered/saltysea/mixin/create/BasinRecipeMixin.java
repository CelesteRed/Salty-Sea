package com.celestered.saltysea.mixin.create;

import com.celestered.saltysea.recipe.EvaporatingRecipe;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On a superheated burner, the heated-only evaporation recipe steps aside for the faster superheated one. */
@Mixin(BasinRecipe.class)
public abstract class BasinRecipeMixin {
    @Inject(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z",
            at = @At("HEAD"), cancellable = true)
    private static void saltysea$superheatedUsesFasterEvaporation(BasinBlockEntity basin, Recipe<?> recipe, boolean test,
                                                                 CallbackInfoReturnable<Boolean> cir) {
        if (!(recipe instanceof EvaporatingRecipe evaporating)) {
            return;
        }
        // Through BlockEntity: compiling against BasinBlockEntity's own methods would need Ponder on the classpath.
        // Only a blaze burner can be superheated, so asking the burner below is enough.
        BlockEntity be = (BlockEntity) (Object) basin;
        Level level = be.getLevel();
        if (level != null
                && BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(be.getBlockPos().below())) == BlazeBurnerBlock.HeatLevel.SEETHING
                && evaporating.yieldsToSuperheated(level)) {
            cir.setReturnValue(false);
        }
    }
}
