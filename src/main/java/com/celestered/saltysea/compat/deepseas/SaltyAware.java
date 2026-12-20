package com.celestered.saltysea.compat.deepseas;

/** Implemented by Deep Seas blocks (through mixins) that know whether the water they sit in is salt water. */
public interface SaltyAware {
    boolean saltysea$isSalty();
}
