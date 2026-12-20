package com.celestered.saltysea.mixin;

import com.celestered.saltysea.registry.SaltyFluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * For entities, salt water is water: swimming, drowning, splashing, fire, floating items, the underwater view,
 * fish breathing and every mod that asks {@code isEyeInFluid(FluidTags.WATER)} (Origins Merlings, Apoli
 * conditions). NeoForge maps these three tag methods to {@code WATER_TYPE}; this adds salt water's type.
 * The tag is compared by value because Apoli builds its own {@code TagKey} from JSON.
 */
@Mixin(Entity.class)
public abstract class EntityWaterBridgeMixin {

    @Inject(method = "updateFluidHeightAndDoFluidPushing(Lnet/minecraft/tags/TagKey;D)Z", at = @At("RETURN"), cancellable = true)
    private void saltysea$touchingSaltIsTouchingWater(TagKey<Fluid> tag, double motionScale, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && FluidTags.WATER.equals(tag)
                && ((Entity) (Object) this).isInFluidType(SaltyFluids.SALT_WATER_TYPE.get())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isEyeInFluid", at = @At("RETURN"), cancellable = true)
    private void saltysea$eyeInSaltIsEyeInWater(TagKey<Fluid> tag, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && FluidTags.WATER.equals(tag)
                && ((Entity) (Object) this).isEyeInFluidType(SaltyFluids.SALT_WATER_TYPE.get())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getFluidHeight", at = @At("RETURN"), cancellable = true)
    private void saltysea$saltHeightIsWaterHeight(TagKey<Fluid> tag, CallbackInfoReturnable<Double> cir) {
        if (FluidTags.WATER.equals(tag)) {
            double salt = ((Entity) (Object) this).getFluidTypeHeight(SaltyFluids.SALT_WATER_TYPE.get());
            if (salt > cir.getReturnValueD()) {
                cir.setReturnValue(salt);
            }
        }
    }
}
