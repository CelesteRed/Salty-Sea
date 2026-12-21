package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.compat.MerlingThirst;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tough As Nails: what a Merling does (running, jumping, mining) doesn't add thirst exhaustion. */
@Pseudo
@Mixin(targets = "toughasnails.thirst.ThirstHooks")
public abstract class ThirstHooksMixin {

    @Inject(method = "onCauseFoodExhaustion", at = @At("HEAD"), cancellable = true)
    private static void saltysea$merlingsDontThirst(Player player, float exhaustion, CallbackInfo ci) {
        if (MerlingThirst.exempt(player)) {
            ci.cancel();
        }
    }
}
