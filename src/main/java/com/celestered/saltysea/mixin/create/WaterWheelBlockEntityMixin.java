package com.celestered.saltysea.mixin.create;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Create water wheels spin for any flowing fluid except lava; salt water gives them no flow.
 * Priority 100 runs this before Flowing Fluids' own hook on the same method.
 */
@Mixin(value = WaterWheelBlockEntity.class, priority = 100)
public abstract class WaterWheelBlockEntityMixin {

    @Inject(method = "getFlowVectorAtPosition", at = @At("HEAD"), cancellable = true)
    private void saltysea$noFlowFromSaltWater(BlockPos pos, CallbackInfoReturnable<Vec3> cir) {
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (level != null && SaltySeaConfig.BLOCK_WATER_WHEELS.get() && SaltWater.isSalt(level.getFluidState(pos))) {
            cir.setReturnValue(Vec3.ZERO);
        }
    }

    /** Flowing Fluids (REQUIRE_FLOW mode) remembers recent flows; salt water must not register one. */
    @Dynamic("Added to WaterWheelBlockEntity by Flowing Fluids' MixinWaterWheel")
    @Inject(method = "ff$acceptRecentFlow", at = @At("HEAD"), cancellable = true, require = 0)
    private void saltysea$ignoreSaltFlow(BlockPos pos, Direction direction, Fluid fluid, boolean downAlso, CallbackInfo ci) {
        if (fluid != null && SaltySeaConfig.BLOCK_WATER_WHEELS.get() && SaltWater.isSalt(fluid)) {
            ci.cancel();
        }
    }
}
