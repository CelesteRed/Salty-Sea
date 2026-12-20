package com.celestered.saltysea.compat.deepseas;

import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyFluids;
import java.util.function.BooleanSupplier;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Wraps a fluid handler that only ever hands out {@code minecraft:water}. While {@code salty} says so, the
 * water it hands out is salt water instead.
 */
public record SaltSwapFluidHandler(IFluidHandler delegate, BooleanSupplier salty) implements IFluidHandler {

    private FluidStack swap(FluidStack stack) {
        if (!stack.isEmpty() && SaltWater.isFresh(stack.getFluid()) && salty.getAsBoolean()) {
            return new FluidStack(SaltyFluids.SALT_WATER.get(), stack.getAmount());
        }
        return stack;
    }

    @Override
    public int getTanks() {
        return delegate.getTanks();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return swap(delegate.getFluidInTank(tank));
    }

    @Override
    public int getTankCapacity(int tank) {
        return delegate.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return delegate.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return delegate.fill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        boolean isSalty = salty.getAsBoolean();
        if (SaltWater.isSalt(resource.getFluid())) {
            if (!isSalty) return FluidStack.EMPTY;
            return swap(delegate.drain(new FluidStack(Fluids.WATER, resource.getAmount()), action));
        }
        if (SaltWater.isFresh(resource.getFluid()) && isSalty) {
            return FluidStack.EMPTY;
        }
        return delegate.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return swap(delegate.drain(maxDrain, action));
    }
}
