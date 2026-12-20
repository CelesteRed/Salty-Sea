package com.celestered.saltysea.world;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyContent;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Salts chunks of worlds that existed before Salty Sea, the first time each chunk loads (also newly
 * generated chunks, which catches water a neighbour's decoration put below the deep line). A few chunks per
 * tick, so flying into a big new area doesn't stall the server. Each chunk is done once
 * ({@code saltysea:salted} attachment).
 *
 * <p>When salt water reaches a chunk's edge, the neighbour on that side is checked again ("reseeded"), so a
 * shallow coast whose own chunk has no open-sea column still turns salty once the sea next to it has.
 * Neighbours that aren't loaded are remembered and reseeded when they next load.
 */
public final class ChunkSalter {
    private ChunkSalter() {}

    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> QUEUES = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> RESEED = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, PendingData> PENDING = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, RegionIndex> REGIONS = new ConcurrentHashMap<>();
    /** How often a queued reseed has waited for its neighbours to load. */
    private static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap RESEED_TRIES = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    private static final int MAX_RESEED_TRIES = 600;
    /** Nesting of immediate reseeds (a coast reseeding its neighbour, and so on). */
    private static int reseedDepth;

    public static boolean appliesTo(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        return SaltySeaConfig.isOceanDimension(dimension)
                || (SaltySeaConfig.DEEP_ENABLED.get() && SaltySeaConfig.isDeepDimension(dimension));
    }

    public static boolean needsSalting(LevelChunk chunk) {
        int done = chunk.getData(SaltyContent.SALTED);
        return done != Salinator.REVERTED && done < Salinator.RULE_VERSION;
    }

    private static LongLinkedOpenHashSet queue(Map<ResourceKey<Level>, LongLinkedOpenHashSet> map, ServerLevel level) {
        return map.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet());
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            REGIONS.put(level.dimension(), new RegionIndex(level));
            PENDING.put(level.dimension(), level.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(PendingData::new, PendingData::load, null), "saltysea_pending"));
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk) || !appliesTo(level)) {
            return;
        }
        long packed = chunk.getPos().toLong();
        if (SaltySeaConfig.CONVERT_ON_LOAD.get() && needsSalting(chunk)) {
            LongLinkedOpenHashSet queue = queue(QUEUES, level);
            synchronized (queue) {
                queue.add(packed);
            }
        }
        PendingData pending = PENDING.get(level.dimension());
        if (pending != null && pending.remove(packed)) {
            LongLinkedOpenHashSet reseed = queue(RESEED, level);
            synchronized (reseed) {
                reseed.add(packed);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        try {
            int budget = SaltySeaConfig.CHUNKS_PER_TICK.get();
            budget = drain(level, QUEUES.get(level.dimension()), budget, false);
            drain(level, RESEED.get(level.dimension()), budget, true);
        } catch (RuntimeException e) {
            // Never take the server down over salting; the chunk will be tried again when it next loads.
            SaltySea.LOGGER.error("Salty Sea: salting chunks in {} failed", level.dimension().location(), e);
        }
    }

    private static int drain(ServerLevel level, LongLinkedOpenHashSet queue, int budget, boolean reseed) {
        if (queue == null) {
            return budget;
        }
        int attempts;
        synchronized (queue) {
            attempts = queue.size();
        }
        while (budget > 0 && attempts-- > 0) {
            long packed;
            synchronized (queue) {
                if (queue.isEmpty()) break;
                packed = queue.removeFirstLong();
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
            if (chunk == null) {
                if (reseed) {
                    RESEED_TRIES.remove(packed);
                    remember(level, packed);
                }
                continue;
            }
            if (reseed) {
                if (!neighboursReady(level, chunk.getPos())) {
                    // Its salty neighbour must be loaded to look across the edge. Try again later.
                    int tries = RESEED_TRIES.addTo(packed, 1) + 1;
                    if (tries < MAX_RESEED_TRIES) {
                        synchronized (queue) {
                            queue.add(packed);
                        }
                    } else {
                        RESEED_TRIES.remove(packed);
                        remember(level, packed);
                    }
                    continue;
                }
                RESEED_TRIES.remove(packed);
                reseed(level, chunk);
                budget--;
            } else if (needsSalting(chunk)) {
                salt(level, chunk);
                budget--;
            }
        }
        return budget;
    }

    /** All four neighbours are loaded, or don't exist on disk (so there is nothing to look across at). */
    static boolean neighboursReady(ServerLevel level, ChunkPos pos) {
        RegionIndex regions = REGIONS.get(level.dimension());
        int[][] offsets = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] o : offsets) {
            int x = pos.x + o[0], z = pos.z + o[1];
            if (level.getChunkSource().getChunkNow(x, z) == null && (regions == null || regions.existsOnDisk(x, z))) {
                return false;
            }
        }
        return true;
    }

    static RegionIndex regions(ServerLevel level) {
        return REGIONS.computeIfAbsent(level.dimension(), k -> new RegionIndex(level));
    }

    private static Salinator.Settings settings(ServerLevel level, boolean deep) {
        ResourceKey<Level> dimension = level.dimension();
        return new Salinator.Settings(
                level.getSeaLevel(),
                SaltySeaConfig.isOceanDimension(dimension),
                deep && SaltySeaConfig.DEEP_ENABLED.get() && SaltySeaConfig.isDeepDimension(dimension),
                SaltySeaConfig.DEEP_SALT_Y.get(),
                SaltySeaConfig.MIN_OPEN_SEA_DEPTH.get(),
                SaltySeaConfig.FLOOD_FILL_COAST.get(),
                SaltySeaConfig.freshZones());
    }

    /** Salts a loaded chunk now and marks it done. Returns the number of blocks changed. */
    public static int salt(ServerLevel level, LevelChunk chunk) {
        Salinator.Result result = Salinator.salt(chunk, settings(level, true), liveWriter(level, chunk), across(level));
        chunk.setData(SaltyContent.SALTED, Salinator.RULE_VERSION);
        chunk.setUnsaved(true);
        spread(level, chunk.getPos(), result.borders());
        return result.changed();
    }

    /** Runs the ocean pass again on an already-salted chunk, starting from salt water across its edges. */
    public static int reseed(ServerLevel level, LevelChunk chunk) {
        if (!SaltySeaConfig.isOceanDimension(level.dimension()) || chunk.getData(SaltyContent.SALTED) == Salinator.REVERTED) {
            return 0;
        }
        Salinator.Result result = Salinator.salt(chunk, settings(level, false), liveWriter(level, chunk), across(level));
        if (result.changed() > 0) {
            chunk.setUnsaved(true);
            spread(level, chunk.getPos(), result.borders());
        }
        return result.changed();
    }

    /** Turns the chunk's salt water back into fresh water and marks it so it isn't salted again. */
    public static int revert(ServerLevel level, LevelChunk chunk) {
        int changed = Salinator.revert(chunk, liveWriter(level, chunk));
        chunk.setData(SaltyContent.SALTED, Salinator.REVERTED);
        chunk.setUnsaved(true);
        return changed;
    }

    /** New salt water reached these edges: check the neighbours on those sides again. */
    private static void spread(ServerLevel level, ChunkPos pos, int borders) {
        if (borders == 0) {
            return;
        }
        spreadTo(level, pos.x - 1, pos.z, (borders & Salinator.WEST) != 0);
        spreadTo(level, pos.x + 1, pos.z, (borders & Salinator.EAST) != 0);
        spreadTo(level, pos.x, pos.z - 1, (borders & Salinator.NORTH) != 0);
        spreadTo(level, pos.x, pos.z + 1, (borders & Salinator.SOUTH) != 0);
    }

    private static void spreadTo(ServerLevel level, int x, int z, boolean touched) {
        if (!touched) {
            return;
        }
        long packed = ChunkPos.asLong(x, z);
        LevelChunk neighbour = level.getChunkSource().getChunkNow(x, z);
        if (neighbour == null) {
            remember(level, packed);
            return;
        }
        if (needsSalting(neighbour) && SaltySeaConfig.CONVERT_ON_LOAD.get()) {
            return; // it is queued already and will look across its edges when salted
        }
        // Best done right now, while the chunk whose salt reached the edge is certainly still loaded.
        if (reseedDepth < 6 && !needsSalting(neighbour) && neighboursReady(level, neighbour.getPos())) {
            reseedDepth++;
            try {
                reseed(level, neighbour);
            } finally {
                reseedDepth--;
            }
            return;
        }
        LongLinkedOpenHashSet reseed = queue(RESEED, level);
        synchronized (reseed) {
            reseed.add(packed);
        }
    }

    private static void remember(ServerLevel level, long packed) {
        PendingData pending = PENDING.get(level.dimension());
        if (pending != null) {
            pending.add(packed);
        }
    }

    /** Chunks (packed positions) waiting for a reseed when they next load, in this dimension. */
    static PendingData pending(ServerLevel level) {
        return PENDING.get(level.dimension());
    }

    /** Reads salt water across a chunk edge, from loaded chunks only. */
    static Salinator.Across across(ServerLevel level) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        return new Salinator.Across() {
            private long lastPos = Long.MIN_VALUE;
            private LevelChunk last;

            @Override
            public boolean isSalt(int x, int y, int z) {
                long packed = ChunkPos.asLong(x >> 4, z >> 4);
                if (packed != lastPos) {
                    lastPos = packed;
                    last = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                }
                return last != null && SaltWater.isSaltBlock(last.getBlockState(cursor.set(x, y, z)));
            }
        };
    }

    /**
     * Writes straight into the chunk section: no neighbour updates, no fluid ticks (so Flowing Fluids doesn't
     * start levelling the sea) and no light change (water and salt water filter light the same).
     * Clients get the change through the normal block-change sync.
     */
    static Salinator.Writer liveWriter(ServerLevel level, LevelChunk chunk) {
        return (pos, state) -> {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(pos.getY()));
            section.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, false);
            level.getChunkSource().blockChanged(pos);
        };
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            QUEUES.remove(level.dimension());
            RESEED.remove(level.dimension());
            PENDING.remove(level.dimension());
            REGIONS.remove(level.dimension());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUES.clear();
        RESEED.clear();
        PENDING.clear();
        REGIONS.clear();
        RESEED_TRIES.clear();
    }

    /** Saved per dimension: chunks to reseed when they next load. */
    static final class PendingData extends SavedData {
        private final LongOpenHashSet chunks = new LongOpenHashSet();

        static PendingData load(CompoundTag tag, HolderLookup.Provider registries) {
            PendingData data = new PendingData();
            for (long packed : tag.getLongArray("Chunks")) data.chunks.add(packed);
            return data;
        }

        synchronized void add(long packed) {
            if (chunks.add(packed)) setDirty();
        }

        synchronized boolean remove(long packed) {
            boolean removed = chunks.remove(packed);
            if (removed) setDirty();
            return removed;
        }

        synchronized long[] within(int centerChunkX, int centerChunkZ, long radiusChunks) {
            return chunks.longStream().filter(p -> {
                long dx = ChunkPos.getX(p) - centerChunkX, dz = ChunkPos.getZ(p) - centerChunkZ;
                return dx * dx + dz * dz <= radiusChunks * radiusChunks;
            }).toArray();
        }

        @Override
        public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put("Chunks", new LongArrayTag(chunks.toLongArray()));
            return tag;
        }
    }
}
