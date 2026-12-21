package com.celestered.saltysea.compat;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.SaltySeaConfig;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * Which origin a player has, for the salt water swimming effects. Read by reflection from Origins'
 * {@code PlayerOriginsAttachment.get(player).snapshot()} (layer to origin), so there is no compile
 * dependency on Origins. Without Origins, or if its API changed, nobody is a Merling.
 */
public final class OriginsCompat {
    private OriginsCompat() {}

    private static volatile boolean ready;
    private static Method get;
    private static Method snapshot;

    public static boolean isMerling(Player player) {
        Method getter = getter();
        if (getter == null) {
            return false;
        }
        try {
            Object origins = getter.invoke(null, player);
            if (origins == null) {
                return false;
            }
            List<? extends String> merlings = SaltySeaConfig.SWIM_MERLING_ORIGINS.get();
            for (Object origin : ((Map<?, ?>) snapshot.invoke(origins)).values()) {
                if (origin != null && merlings.contains(origin.toString())) {
                    return true;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            SaltySea.LOGGER.warn("Salty Sea: couldn't read the player's origin; treating them as not a Merling", e);
            get = null;
        }
        return false;
    }

    private static Method getter() {
        if (!ready) {
            synchronized (OriginsCompat.class) {
                if (!ready) {
                    if (ModList.get().isLoaded("origins")) {
                        try {
                            get = Class.forName("dev.overgrown.origins.component.PlayerOriginsAttachment").getMethod("get", Player.class);
                            snapshot = get.getReturnType().getMethod("snapshot");
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            SaltySea.LOGGER.warn("Salty Sea: Origins is installed but its player data API wasn't found; Merlings get the salt water effects", e);
                            get = null;
                        }
                    }
                    ready = true;
                }
            }
        }
        return get;
    }
}
