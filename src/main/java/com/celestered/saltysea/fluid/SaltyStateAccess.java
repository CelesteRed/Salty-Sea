package com.celestered.saltysea.fluid;

/** Implemented by every block state (through a mixin): cached facts about its {@code salty} property. */
public interface SaltyStateAccess {
    /** The block has the {@code salty} property: it can hold salt water wherever it can hold water. */
    boolean saltysea$canHoldSalt();

    /** {@code salty=true}. */
    boolean saltysea$isSalty();
}
