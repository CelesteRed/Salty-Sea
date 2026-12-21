package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.compat.MerlingThirst;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import toughasnails.config.ThirstConfig;

/**
 * Tough As Nails: no thirst bar for Merlings. The bar is only drawn while thirst is enabled, so this answers "not
 * enabled" for them. That also leaves the air bubbles and the mount health bar where they are without a thirst row.
 */
@Pseudo
@Mixin(targets = "toughasnails.thirst.ThirstOverlayRenderer")
public abstract class ThirstOverlayMixin {

    @WrapOperation(method = "onBeginRenderAir", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Ltoughasnails/config/ThirstConfig;enableThirst:Z"))
    private static boolean saltysea$noThirstBarForMerlings(ThirstConfig config, Operation<Boolean> original) {
        return original.call(config) && !MerlingThirst.exempt(Minecraft.getInstance().player);
    }
}
