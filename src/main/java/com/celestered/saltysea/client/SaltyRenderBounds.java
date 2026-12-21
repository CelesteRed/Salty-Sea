package com.celestered.saltysea.client;

/**
 * A chunk-meshing snapshot that only copied part of the world (Sodium's {@code LevelSlice}: the section plus
 * two blocks). Positions outside it read as air, so {@link SaltBlend} reads those from the client world.
 */
public interface SaltyRenderBounds {
    boolean saltysea$contains(int x, int y, int z);
}
