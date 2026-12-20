package com.celestered.saltysea.compat.deepseas;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.compat.deepseas.SaltyAware;
import com.maxenonyme.createsubmarine.CreateSubmarine;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Create Deep Seas hands out {@code minecraft:water} from ballast vents and decompression chambers while they
 * sit in any water, without removing water from the world, and ballast tanks store everything as
 * {@code minecraft:water}. Here: vents and chambers in salt water give salt water, and water drained from a
 * ballast tank is always salt water (ballast is sea water). Only loaded when Deep Seas is installed.
 */
public final class DeepSeasCompat {
    private DeepSeasCompat() {}

    public static void init(IEventBus modBus) {
        // HIGH: our providers are registered before Deep Seas' own, so they are the ones asked.
        modBus.addListener(EventPriority.HIGH, DeepSeasCompat::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateSubmarine.BALLAST_VENT_BE.get(),
                (be, side) -> wrap(be.getFluidHandlerForSide(side), be));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateSubmarine.DECOMPRESSION_CHAMBER_BE.get(),
                (be, side) -> wrap(be.getFluidHandlerForSide(side), be));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CreateSubmarine.BALLAST_TANK_BE.get(),
                (be, side) -> {
                    IFluidHandler handler = be.getClusterFluidHandler(side);
                    return handler == null ? null : new SaltSwapFluidHandler(handler, SaltySeaConfig.DEEP_SEAS_COMPAT::get);
                });
    }

    private static IFluidHandler wrap(IFluidHandler handler, Object be) {
        if (handler == null) {
            return null;
        }
        if (!(be instanceof SaltyAware aware)) {
            return handler;
        }
        return new SaltSwapFluidHandler(handler, () -> SaltySeaConfig.DEEP_SEAS_COMPAT.get() && aware.saltysea$isSalty());
    }
}
