package com.celestered.saltysea.fluid;

import com.google.common.collect.ImmutableSet;
import java.util.Collection;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A boolean block state property whose values are listed {@code false} first, so a block's "first" state
 * ({@code StateDefinition.any()}, which most blocks build their default state from) is not salty.
 */
public final class SaltyProperty extends BooleanProperty {
    private static final ImmutableSet<Boolean> VALUES = ImmutableSet.of(false, true);

    SaltyProperty(String name) {
        super(name);
    }

    @Override
    public Collection<Boolean> getPossibleValues() {
        return VALUES;
    }
}
