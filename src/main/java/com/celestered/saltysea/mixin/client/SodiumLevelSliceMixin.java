package com.celestered.saltysea.mixin.client;

import com.celestered.saltysea.client.SaltyRenderBounds;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/** Sodium's meshing snapshot holds the section plus two blocks; tells {@code SaltBlend} where it ends. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice")
public abstract class SodiumLevelSliceMixin implements SaltyRenderBounds {
    @Shadow
    private BoundingBox volume;

    @Override
    public boolean saltysea$contains(int x, int y, int z) {
        BoundingBox box = this.volume;
        return box == null || box.isInside(x, y, z);
    }
}
