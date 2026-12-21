package com.celestered.saltysea.compat;

import com.celestered.saltysea.SaltySeaConfig;
import net.minecraft.world.entity.player.Player;
import toughasnails.api.thirst.IThirst;
import toughasnails.api.thirst.ThirstHelper;

/**
 * Merlings (Origins) live on hunger alone when Tough As Nails is installed: no thirst bar, no drain, no thirst
 * damage. Only called from the Tough As Nails mixins and compat, so it never loads without Tough As Nails.
 */
public final class MerlingThirst {
    private MerlingThirst() {}

    /** Tough As Nails' own defaults ({@code ThirstData.DEFAULT_THIRST} / {@code DEFAULT_HYDRATION}). */
    private static final int FULL_THIRST = 20;
    private static final float FULL_HYDRATION = 2.0F;

    /** True for a player who has no thirst. Works on the client too: Origins syncs the player's origin to it. */
    public static boolean exempt(Player player) {
        return player != null && SaltySeaConfig.MERLINGS_NO_THIRST.get() && OriginsCompat.isMerling(player);
    }

    /**
     * Keeps an exempt player's thirst topped up. Besides stopping the drain it also repairs the state of someone who
     * was thirsty before they became a Merling, and the exhaustion Tough As Nails adds while they regenerate, so
     * re-rolling into another origin later never starts them half-dead of thirst. Tough As Nails syncs the change to
     * the client by itself.
     */
    public static void refill(Player player) {
        IThirst thirst = ThirstHelper.getThirst(player);
        if (thirst == null) {
            return;
        }
        if (thirst.getThirst() != FULL_THIRST) {
            thirst.setThirst(FULL_THIRST);
        }
        if (thirst.getHydration() < FULL_HYDRATION) {
            thirst.setHydration(FULL_HYDRATION);
        }
        if (thirst.getExhaustion() != 0.0F) {
            thirst.setExhaustion(0.0F);
        }
        if (thirst.getTickTimer() != 0) {
            thirst.setTickTimer(0);
        }
    }
}
