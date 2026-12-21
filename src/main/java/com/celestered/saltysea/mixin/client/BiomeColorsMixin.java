package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.client.SaltBlend;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Every water colour in the world goes through here: NeoForge's water and salt water tint (vanilla fluid
 * renderer, and Sodium's smooth per-vertex water colour), so blending toward salt here covers both fluids.
 */
@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
    @ModifyReturnValue(method = "getAverageWaterColor", at = @At("RETURN"))
    private static int saltysea$blendTowardSalt(int original, @Local(argsOnly = true) BlockAndTintGetter getter,
                                                 @Local(argsOnly = true) BlockPos pos) {
        return SaltBlend.apply(original, getter, pos);
    }
}
