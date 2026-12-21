package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.registry.SaltyFluids;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium colours water with a smooth per-vertex blend, but other fluids with one flat colour per block. Salt
 * water gets Sodium's water colour provider, so it blends per vertex too, from the same colour field as fresh
 * water (see {@code SaltBlend}): no seam where they touch.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.model.color.ColorProviderRegistry")
public abstract class SodiumColorProviderRegistryMixin {
    @Shadow
    @Final
    private Reference2ReferenceMap<Fluid, Object> fluids;

    @Inject(method = "installOverrides", at = @At("TAIL"), require = 0)
    private void saltysea$saltWaterUsesWaterColors(CallbackInfo ci) {
        Object water = this.fluids.get(Fluids.WATER);
        if (water != null) {
            this.fluids.put(SaltyFluids.SALT_WATER.get(), water);
            this.fluids.put(SaltyFluids.FLOWING_SALT_WATER.get(), water);
        }
    }
}
