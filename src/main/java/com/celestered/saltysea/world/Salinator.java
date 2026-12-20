package com.celestered.saltysea.world;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltLogging;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyFluids;
import com.celestered.saltysea.registry.SaltyTags;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;

/**
 * The salting rule for one chunk, shared by worldgen ({@link SalinateFeature}), chunk-load conversion of old
 * worlds ({@link ChunkSalter}) and {@code /saltysea convert}.
 *
 * <ol>
 *   <li><b>Ocean pass.</b> Columns in {@code #saltysea:salty} biomes (outside fresh zones) that hold open sea,
 *       a water column at least {@code minSeedDepth} deep reaching up to sea level, seed a flood fill. It
 *       converts {@code minecraft:water} connected to them, inside the chunk, at or below sea level, without
 *       entering {@code #saltysea:always_fresh} biomes or fresh zones. Kelp, seagrass, coral, bubble columns
 *       and waterlogged blocks it reaches hold salt water from then on ({@link SaltLogging}). A pond or moat
 *       not connected to the sea is never reached.</li>
 *   <li><b>Deep pass.</b> Every water block and water-holding block below the deep-salt line turns salt.</li>
 * </ol>
 * Fluid levels are kept: a flowing water block of level 5 becomes flowing salt water of level 5.
 */
public final class Salinator {
    private Salinator() {}

    /**
     * Bump when the rule changes so already-salted chunks are processed again. 2: waterlogged blocks too.
     * 3: Hybrid Aquatic trenches are sea.
     */
    public static final int RULE_VERSION = 3;
    public static final int REVERTED = -1;

    @FunctionalInterface
    public interface Writer {
        void set(BlockPos pos, BlockState state);
    }

    public record Settings(int seaLevel, boolean ocean, boolean deep, int deepY, int minSeedDepth, boolean floodFill,
                           List<SaltySeaConfig.FreshZone> freshZones) {}

    /** Is the block at these (absolute) coordinates, just outside the chunk, salt water? Null = don't look across. */
    @FunctionalInterface
    public interface Across {
        boolean isSalt(int x, int y, int z);
    }

    /** Border bits: salt water was written in this edge column of the chunk. */
    public static final int WEST = 1, EAST = 2, NORTH = 4, SOUTH = 8;

    /** Blocks turned into salt water, and which chunk edges got new salt water (for spreading to neighbours). */
    public record Result(int changed, int borders) {
        static final Result NONE = new Result(0, 0);

        Result plus(Result other) {
            return new Result(changed + other.changed, borders | other.borders);
        }
    }

    public static Result salt(ChunkAccess chunk, Settings settings, Writer writer) {
        return salt(chunk, settings, writer, null);
    }

    /**
     * @param across lets water on the chunk edge join the sea when the water across the edge is already salt
     *               (so shallow coast chunks with no deep column of their own still turn salty)
     */
    public static Result salt(ChunkAccess chunk, Settings settings, Writer writer, Across across) {
        Result result = Result.NONE;
        if (settings.ocean()) {
            result = result.plus(oceanPass(chunk, settings, writer, across));
        }
        if (settings.deep()) {
            result = result.plus(new Result(deepPass(chunk, settings.deepY(), writer), 0));
        }
        return result;
    }

    // ---------------------------------------------------------------- ocean pass

    private static Result oceanPass(ChunkAccess chunk, Settings s, Writer writer, Across across) {
        int minY = chunk.getMinBuildHeight();
        int topY = Math.min(s.seaLevel() - 1, chunk.getMaxBuildHeight() - 1);
        if (topY < minY) {
            return Result.NONE;
        }
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        boolean zonesNearby = false;
        for (SaltySeaConfig.FreshZone zone : s.freshZones()) {
            if (zone.touchesChunk(chunk.getPos().x, chunk.getPos().z)) {
                zonesNearby = true;
                break;
            }
        }

        int height = topY - minY + 1;
        BitSet visited = new BitSet(16 * 16 * height);
        IntArrayFIFOQueue queue = new IntArrayFIFOQueue();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BiomeCache biomes = new BiomeCache(chunk, minY, height);
        int changed = 0;
        int borders = 0;

        // Seeds
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = baseX + lx, z = baseZ + lz;
                if (zonesNearby && SaltySeaConfig.inFreshZone(x, z)) continue;
                if (!biomes.salty(lx, topY, lz)) continue;
                int depth = 0;
                for (int y = topY; y >= minY && depth < s.minSeedDepth(); y--) {
                    if (!isSeaWater(chunk.getBlockState(pos.set(x, y, z)))) break;
                    depth++;
                }
                if (depth < s.minSeedDepth()) continue;

                if (s.floodFill()) {
                    int index = index(lx, topY - minY, lz);
                    if (!visited.get(index)) {
                        visited.set(index);
                        queue.enqueue(index);
                    }
                } else {
                    // Straight down only.
                    for (int y = topY; y >= minY; y--) {
                        BlockState state = chunk.getBlockState(pos.set(x, y, z));
                        BlockState salted = saltedOrNull(state);
                        if (salted != null) {
                            writer.set(pos.immutable(), salted);
                            changed++;
                            borders |= borderBits(lx, lz);
                        } else if (!isSeaWater(state) && !isIce(state)) {
                            break;
                        }
                    }
                }
            }
        }

        // Water on the chunk edge also joins the sea when the water across the edge is already salt.
        if (across != null && s.floodFill()) {
            for (int edge = 0; edge < 64; edge++) {
                int side = edge >> 4, i = edge & 15;
                int lx = side == 0 ? 0 : side == 1 ? 15 : i;
                int lz = side == 2 ? 0 : side == 3 ? 15 : i;
                int ox = side == 0 ? -1 : side == 1 ? 1 : 0;
                int oz = side == 2 ? -1 : side == 3 ? 1 : 0;
                int x = baseX + lx, z = baseZ + lz;
                if (zonesNearby && SaltySeaConfig.inFreshZone(x, z)) continue;
                for (int y = topY; y >= minY; y--) {
                    int index = index(lx, y - minY, lz);
                    if (visited.get(index)) continue;
                    BlockState state = chunk.getBlockState(pos.set(x, y, z));
                    if (!isSeaWater(state) || biomes.alwaysFresh(lx, y, lz)) continue;
                    if (across.isSalt(x + ox, y, z + oz)) {
                        visited.set(index);
                        queue.enqueue(index);
                    }
                }
            }
        }

        // Flood fill through connected water, inside the chunk, at or below sea level.
        while (!queue.isEmpty()) {
            int index = queue.dequeueInt();
            int lx = index & 15, lz = (index >> 4) & 15, ly = index >> 8;
            int x = baseX + lx, y = minY + ly, z = baseZ + lz;
            BlockState state = chunk.getBlockState(pos.set(x, y, z));
            BlockState salted = saltedOrNull(state);
            if (salted != null) {
                writer.set(pos.immutable(), salted);
                changed++;
                borders |= borderBits(lx, lz);
            }
            for (int d = 0; d < 6; d++) {
                int nx = lx + DX[d], ny = ly + DY[d], nz = lz + DZ[d];
                if (nx < 0 || nx > 15 || nz < 0 || nz > 15 || ny < 0 || ny >= height) continue;
                int ni = index(nx, ny, nz);
                if (visited.get(ni)) continue;
                visited.set(ni);
                BlockState next = chunk.getBlockState(pos.set(baseX + nx, minY + ny, baseZ + nz));
                if (!isSeaWater(next)) continue;
                if (biomes.alwaysFresh(nx, minY + ny, nz)) continue;
                if (zonesNearby && SaltySeaConfig.inFreshZone(baseX + nx, baseZ + nz)) continue;
                queue.enqueue(ni);
            }
        }
        return new Result(changed, borders);
    }

    private static int borderBits(int lx, int lz) {
        return (lx == 0 ? WEST : 0) | (lx == 15 ? EAST : 0) | (lz == 0 ? NORTH : 0) | (lz == 15 ? SOUTH : 0);
    }

    private static final int[] DX = {1, -1, 0, 0, 0, 0};
    private static final int[] DY = {0, 0, 1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 0, 0, 1, -1};

    private static int index(int lx, int ly, int lz) {
        return lx | (lz << 4) | (ly << 8);
    }

    /** The salt version of fresh water or a fresh-water-holding block; null if there is nothing to salt. */
    static BlockState saltedOrNull(BlockState state) {
        if (state.is(Blocks.WATER)) {
            return SaltWater.saltBlockFor(state);
        }
        if (SaltLogging.holdsFreshWater(state)) {
            return SaltLogging.salted(state);
        }
        return null;
    }

    private static boolean hasFreshToSalt(BlockState state) {
        return state.is(Blocks.WATER) || SaltLogging.holdsFreshWater(state);
    }

    /** Fresh or salt water in any form: water blocks, kelp, seagrass, waterlogged blocks, bubble columns. */
    private static boolean isSeaWater(BlockState state) {
        FluidState fluid = state.getFluidState();
        return !fluid.isEmpty() && (SaltWater.isFresh(fluid.getType()) || SaltWater.isSalt(fluid));
    }

    private static boolean isIce(BlockState state) {
        return state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.FROSTED_ICE);
    }

    /** Biome flags per 4x4x4 cell, looked up once each. */
    private static final class BiomeCache {
        private final ChunkAccess chunk;
        private final int minY;
        private final byte[] salty;
        private final byte[] fresh;

        BiomeCache(ChunkAccess chunk, int minY, int height) {
            this.chunk = chunk;
            this.minY = minY;
            int cells = 16 * ((height + 3) / 4 + 1);
            this.salty = new byte[cells];
            this.fresh = new byte[cells];
        }

        private int cell(int lx, int y, int lz) {
            return (lx >> 2) | ((lz >> 2) << 2) | (((y - minY) >> 2) << 4);
        }

        private Holder<Biome> biome(int lx, int y, int lz) {
            int x = chunk.getPos().getMinBlockX() + lx, z = chunk.getPos().getMinBlockZ() + lz;
            return chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
        }

        boolean salty(int lx, int y, int lz) {
            int c = cell(lx, y, lz);
            if (salty[c] == 0) salty[c] = (byte) (biome(lx, y, lz).is(SaltyTags.SALTY) ? 2 : 1);
            return salty[c] == 2;
        }

        boolean alwaysFresh(int lx, int y, int lz) {
            int c = cell(lx, y, lz);
            if (fresh[c] == 0) fresh[c] = (byte) (biome(lx, y, lz).is(SaltyTags.ALWAYS_FRESH) ? 2 : 1);
            return fresh[c] == 2;
        }
    }

    // ---------------------------------------------------------------- deep pass

    private static int deepPass(ChunkAccess chunk, int deepY, Writer writer) {
        int changed = 0;
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            int sectionMinY = chunk.getSectionYFromSectionIndex(i) << 4;
            if (sectionMinY >= deepY) break;
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(Salinator::hasFreshToSalt)) continue;
            int maxLy = Math.min(15, deepY - 1 - sectionMinY);
            for (int ly = 0; ly <= maxLy; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        BlockState salted = saltedOrNull(section.getBlockState(lx, ly, lz));
                        if (salted != null) {
                            writer.set(pos.set(baseX + lx, sectionMinY + ly, baseZ + lz).immutable(), salted);
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }

    // ---------------------------------------------------------------- touch-up of new chunks

    /**
     * For a chunk that was just generated (and salted by worldgen): plants and waterlogged blocks that a
     * neighbour's decoration put into the salt sea afterwards, and water it put below the deep line. Only
     * sections that hold such blocks are looked at, so this is cheap.
     *
     * @return blocks changed
     */
    public static int touchUp(ChunkAccess chunk, int seaLevel, boolean deep, int deepY, Writer writer) {
        int changed = 0;
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            int sectionMinY = chunk.getSectionYFromSectionIndex(i) << 4;
            boolean deepSection = deep && sectionMinY < deepY;
            if (section == null || section.hasOnlyAir() || (sectionMinY >= seaLevel && !deepSection)) continue;
            if (!section.maybeHas(s -> SaltLogging.holdsFreshWater(s) || (deepSection && s.is(Blocks.WATER)))) continue;
            // A couple of rounds, so a kelp column salts from the bottom up even where only its base touches salt.
            for (int round = 0; round < 3; round++) {
                int before = changed;
                for (int ly = 0; ly < 16; ly++) {
                    int y = sectionMinY + ly;
                    boolean isDeep = deep && y < deepY;
                    if (y >= seaLevel && !isDeep) break;
                    for (int lz = 0; lz < 16; lz++) {
                        for (int lx = 0; lx < 16; lx++) {
                            BlockState state = section.getBlockState(lx, ly, lz);
                            boolean logged = SaltLogging.holdsFreshWater(state);
                            if (!logged && !(isDeep && state.is(Blocks.WATER))) continue;
                            pos.set(baseX + lx, y, baseZ + lz);
                            if (!isDeep && !touchesSalt(chunk, pos, near)) continue;
                            writer.set(pos.immutable(), saltedOrNull(state));
                            changed++;
                        }
                    }
                }
                if (changed == before) break;
            }
        }
        return changed;
    }

    private static boolean touchesSalt(ChunkAccess chunk, BlockPos pos, BlockPos.MutableBlockPos near) {
        int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
        for (int d = 0; d < 6; d++) {
            near.set(pos.getX() + DX[d], pos.getY() + DY[d], pos.getZ() + DZ[d]);
            if (near.getX() < minX || near.getX() > minX + 15 || near.getZ() < minZ || near.getZ() > minZ + 15) continue;
            if (near.getY() < chunk.getMinBuildHeight() || near.getY() >= chunk.getMaxBuildHeight()) continue;
            if (SaltWater.isSalt(chunk.getBlockState(near).getFluidState())) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- revert and census

    /** Turns every salt water block in the chunk back into fresh water, and salt-waterlogged blocks back to water. */
    public static int revert(ChunkAccess chunk, Writer writer) {
        int changed = 0;
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(s -> SaltWater.isSaltBlock(s) || SaltLogging.isSalty(s))) continue;
            int sectionMinY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int ly = 0; ly < 16; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        BlockState state = section.getBlockState(lx, ly, lz);
                        BlockState fresh = SaltWater.isSaltBlock(state) ? SaltWater.freshBlockFor(state)
                                : SaltLogging.isSalty(state) ? SaltLogging.unsalted(state) : null;
                        if (fresh != null) {
                            writer.set(pos.set(baseX + lx, sectionMinY + ly, baseZ + lz).immutable(), fresh);
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }

    /**
     * Counts, split at the deep line (section-aligned): [fresh above, salt above, fresh below, salt below]
     * water blocks, then [fresh, salt] water-holding blocks (waterlogged, kelp, seagrass) anywhere.
     */
    public static void census(ChunkAccess chunk, int deepY, long[] out) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir()) continue;
            int sectionMinY = chunk.getSectionYFromSectionIndex(i) << 4;
            int base = sectionMinY < deepY ? 2 : 0;
            section.getStates().count((state, count) -> {
                if (state.is(Blocks.WATER)) out[base] += count;
                else if (state.is(SaltyFluids.SALT_WATER_BLOCK.get())) out[base + 1] += count;
                else if (SaltLogging.holdsFreshWater(state)) out[4] += count;
                else if (SaltLogging.holdsSaltWater(state)) out[5] += count;
            });
        }
    }
}
