package com.celestered.saltysea.compat;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.curing.Curing;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import toughasnails.api.thirst.IThirst;
import toughasnails.api.thirst.ThirstHelper;

/** Only registered when Tough As Nails is installed: salty food makes you a little thirsty. */
public final class ToughAsNailsCompat {
    private ToughAsNailsCompat() {}

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Player player)) {
            return;
        }
        int cost = SaltySeaConfig.CURING_THIRST_COST.get();
        if (cost <= 0 || !Curing.isCured(event.getItem()) || !ThirstHelper.isThirstEnabled() || MerlingThirst.exempt(player)) {
            return;
        }
        IThirst thirst = ThirstHelper.getThirst(player);
        if (thirst != null) {
            thirst.setThirst(Math.max(0, thirst.getThirst() - cost));
        }
    }
}
