package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.compat.MerlingThirst;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tough As Nails: Merlings don't get thirsty. Its per-tick thirst update (the drain and the thirst damage) is
 * skipped for them, and their thirst is kept full instead. Its food tick is left alone, because that one replaces
 * vanilla's hunger and regeneration and runs on the full thirst like normal.
 */
@Pseudo
@Mixin(targets = "toughasnails.thirst.ThirstHandler")
public abstract class ThirstHandlerMixin {

    @Inject(method = "onPlayerTick", at = @At("HEAD"), cancellable = true)
    private static void saltysea$merlingsDontThirst(Player player, CallbackInfo ci) {
        if (MerlingThirst.exempt(player)) {
            if (!player.level().isClientSide()) {
                MerlingThirst.refill(player);
            }
            ci.cancel();
        }
    }
}
