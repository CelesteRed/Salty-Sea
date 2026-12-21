package com.celestered.saltysea.compat;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.SaltySeaConfig;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * Which origin a player has, for the salt water swimming effects and Merling thirst. Read by reflection from
 * Origins' {@code OriginView.chosen(player)} (layer to origin), so there is no compile dependency on Origins.
 * {@code OriginView} is the side-aware read: on the server it reads the player's saved origins, on the client the
 * copy the server synced (the saved data itself is not synced to clients). Without Origins, or if its API changed,
 * nobody is a Merling.
 */
public final class OriginsCompat {
    private OriginsCompat() {}

    private static volatile boolean ready;
    private static Method chosen;

    public static boolean isMerling(Player player) {
        Method getter = getter();
        if (getter == null) {
            return false;
        }
        try {
            Object picks = getter.invoke(null, player);
            if (!(picks instanceof Map<?, ?> map) || map.isEmpty()) {
                return false;
            }
            List<? extends String> merlings = SaltySeaConfig.SWIM_MERLING_ORIGINS.get();
            for (Object origin : map.values()) {
                if (origin != null && merlings.contains(origin.toString())) {
                    return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            SaltySea.LOGGER.warn("Salty Sea: couldn't read the player's origin; treating them as not a Merling", e);
            chosen = null;
        }
        return false;
    }

    private static Method getter() {
        if (!ready) {
            synchronized (OriginsCompat.class) {
                if (!ready) {
                    if (ModList.get().isLoaded("origins")) {
                        try {
                            chosen = Class.forName("dev.overgrown.origins.origin.OriginView").getMethod("chosen", Player.class);
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            SaltySea.LOGGER.warn("Salty Sea: Origins is installed but its player origin API wasn't found; Merlings get the salt water effects", e);
                            chosen = null;
                        }
                    }
                    ready = true;
                }
            }
        }
        return chosen;
    }
}
