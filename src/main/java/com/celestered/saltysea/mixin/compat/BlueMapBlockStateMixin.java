package com.celestered.saltysea.mixin.compat;

import com.celestered.saltysea.fluid.SaltLogging;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * BlueMap draws salt water as water. It reads chunks from disk into its own block states and knows water only by
 * the id {@code minecraft:water} (surface, biome colour, joining up with waterlogged blocks), so salt water is read
 * as water at the same level. A {@code salty=true} block counts as waterlogged, which fills in plants that have no
 * {@code waterlogged} property and that BlueMap doesn't know (Hybrid Aquatic's kelp).
 */
@Pseudo
@Mixin(targets = "de.bluecolored.bluemap.core.world.BlockState", remap = false)
public abstract class BlueMapBlockStateMixin {
    private static final String INIT = "<init>(Ljava/lang/String;Ljava/util/Map;)V";

    @ModifyArg(method = INIT, require = 0, at = @At(value = "INVOKE",
            target = "Lde/bluecolored/bluemap/core/util/Key;<init>(Ljava/lang/String;)V"))
    private static String saltysea$saltWaterIsWater(String id) {
        return "saltysea:salt_water".equals(id) ? "minecraft:water" : id;
    }

    /** The only comparison with "true" in there is the one for {@code waterlogged}. */
    @WrapOperation(method = INIT, require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z"))
    private boolean saltysea$saltyIsWaterlogged(String expected, Object value, Operation<Boolean> original,
                                                @Local(argsOnly = true) Map<String, String> properties) {
        return original.call(expected, value) || ("true".equals(expected) && "true".equals(properties.get(SaltLogging.SALTY.getName())));
    }
}
