package com.celestered.saltysea.client;

import com.celestered.saltysea.fluid.SaltWater;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.material.Fluid;

/**
 * Salt and fresh water blend into each other like biomes do. The water colour at a position is the biome's
 * water colour pushed toward the salt tint by the share of salt water around it: the weighted share of salt
 * among the water blocks in a (2r+1)&sup2; square at the same height (tent weights, r = {@code blendRadius}).
 * Open sea is fully salt-tinted, a lake is plain water, and a river mouth fades over a few blocks. Both fluids
 * use the same colour field, so there is no seam where they meet, and Sodium also blends it per vertex.
 */
public final class SaltBlend {
    private SaltBlend() {}

    /** Called with the result of {@code BiomeColors.getAverageWaterColor} (see {@code BiomeColorsMixin}). */
    public static int apply(int waterColor, BlockAndTintGetter getter, BlockPos pos) {
        if (getter == null || pos == null) {
            return waterColor;
        }
        try {
            if (getter.getBlockState(pos).getBlock() instanceof AbstractCauldronBlock) {
                return waterColor; // cauldron water is fresh, whatever is next to it
            }
            float salinity = salinity(getter, pos, SaltySeaClientConfig.blendRadius());
            if (salinity <= 0F) {
                return waterColor;
            }
            return (waterColor & 0xFF000000) | SaltySeaClientConfig.tint(waterColor & 0xFFFFFF, salinity);
        } catch (RuntimeException e) {
            return waterColor; // an unusual getter that can't answer for a neighbour
        }
    }

    /** 0 = only fresh water around, 1 = only salt water. Land and other fluids don't count. */
    public static float salinity(BlockAndTintGetter getter, BlockPos pos, int radius) {
        int cx = pos.getX();
        int y = pos.getY();
        int cz = pos.getZ();
        SaltyRenderBounds bounds = getter instanceof SaltyRenderBounds b ? b : null;
        Level outside = null;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int salt = 0;
        int water = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            int weightX = radius + 1 - Math.abs(dx);
            for (int dz = -radius; dz <= radius; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                cursor.set(x, y, z);
                Fluid type;
                if (bounds == null || bounds.saltysea$contains(x, y, z)) {
                    type = getter.getFluidState(cursor).getType();
                } else {
                    if (outside == null) {
                        outside = Minecraft.getInstance().level;
                        if (outside == null) {
                            continue;
                        }
                    }
                    type = outside.getFluidState(cursor).getType();
                }
                int weight = weightX * (radius + 1 - Math.abs(dz));
                if (SaltWater.isSalt(type)) {
                    salt += weight;
                    water += weight;
                } else if (SaltWater.isFresh(type)) {
                    water += weight;
                }
            }
        }
        return water == 0 ? 0F : (float) salt / water;
    }
}
