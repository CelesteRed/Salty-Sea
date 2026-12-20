package com.celestered.saltysea.compat;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.simibubi.create.api.event.PipeCollisionEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

/**
 * Create pipes: salt water meeting lava gives obsidian (the salt water is lost), never cobblestone or stone.
 * Runs after Create's own fallback handler so it has the last word.
 */
public final class CreateCompat {
    private CreateCompat() {}

    private static boolean saltAndLava(Fluid a, Fluid b) {
        return SaltySeaConfig.LAVA_MODE.get() == SaltySeaConfig.LavaMode.OBSIDIAN_EVAPORATE
                && ((SaltWater.isSalt(a) && b.is(FluidTags.LAVA)) || (SaltWater.isSalt(b) && a.is(FluidTags.LAVA)));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPipeFlowCollision(PipeCollisionEvent.Flow event) {
        if (saltAndLava(event.getFirstFluid(), event.getSecondFluid())) {
            event.setState(Blocks.OBSIDIAN.defaultBlockState());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPipeSpillCollision(PipeCollisionEvent.Spill event) {
        if (saltAndLava(event.getPipeFluid(), event.getWorldFluid())) {
            event.setState(Blocks.OBSIDIAN.defaultBlockState());
        }
    }
}
