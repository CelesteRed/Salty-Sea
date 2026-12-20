package com.celestered.saltysea.world;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyContent;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Salts chunks of worlds that existed before Salty Sea, once per chunk ({@code saltysea:salted} attachment).
 *
 * <p><b>While loading.</b> A chunk is salted the moment it is read from disk ({@link ChunkDataEvent.Load}),
 * before it joins the world: nothing is sent to players (they receive it already salty), and with C2ME this
 * runs on the chunk loading threads, not the main server thread.
 *
 * <p><b>Untouched or visited.</b> A chunk players have barely been near ({@code InhabitedTime} below
 * {@code untouchedTicks}) cannot hold builds, so it gets exactly the worldgen rule, the same sea a
 * regenerated chunk would have. A visited chunk gets the careful rule ({@code minOpenSeaDepth}), and then
 * a "reseed" on the main thread that spreads the salty sea from its neighbours into its shallow coast.
 *
 * <p><b>New chunks</b> are salted by worldgen ({@link SalinateFeature}) and only get a cheap touch-up for
 * plants a neighbour's decoration added afterwards.
 *
 * <p>Main-thread work (reseeds, touch-ups, chunks that could not be salted while loading) spends at most
 * {@code millisPerTick} per tick.
 */
public final class ChunkSalter {
    private ChunkSalter() {}

    /** Loaded chunks still to salt on the main thread (rare: salting while loading failed or was off). */
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> QUEUES = new ConcurrentHashMap<>();
    /** Newly generated chunks to touch up. */
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> TOUCHUP = new ConcurrentHashMap<>();
    /** Visited chunks to reseed from the salt water across their edges. */
    private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> RESEED = new ConcurrentHashMap<>();
    /** From the loading threads: {chunk, border bits, visited ? 1 : 0} of chunks salted while loading. */
    private static final Map<ResourceKey<Level>, Queue<long[]>> LOADED = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, PendingData> PENDING = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, RegionIndex> REGIONS = new ConcurrentHashMap<>();
    /** How often a queued reseed has waited for its neighbours to load. */
    private static final Long2IntOpenHashMap RESEED_TRIES = new Long2IntOpenHashMap();
    private static final int MAX_RESEED_TRIES = 600;

    /** Chunks salted while loading, the blocks they changed and the time it took (for /saltysea status). */
    public static final AtomicLong LOAD_CHUNKS = new AtomicLong(), LOAD_BLOCKS = new AtomicLong(), LOAD_NANOS = new AtomicLong();
    /** Main-thread work done: chunks and time. */
    public static final AtomicLong MAIN_CHUNKS = new AtomicLong(), MAIN_NANOS = new AtomicLong();

    public static boolean appliesTo(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        return SaltySeaConfig.isOceanDimension(dimension)
                || (SaltySeaConfig.DEEP_ENABLED.get() && SaltySeaConfig.isDeepDimension(dimension));
    }

    public static boolean needsSalting(LevelChunk chunk) {
        int done = chunk.getData(SaltyContent.SALTED);
        return done != Salinator.REVERTED && done < Salinator.RULE_VERSION;
    }

    /** Players have spent less than {@code untouchedTicks} near this chunk: nothing can have been built in it. */
    public static boolean untouched(LevelChunk chunk) {
        return chunk.getInhabitedTime() < SaltySeaConfig.UNTOUCHED_TICKS.get();
    }

    private static LongLinkedOpenHashSet queue(Map<ResourceKey<Level>, LongLinkedOpenHashSet> map, ServerLevel level) {
        return map.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet());
    }

    private static void enqueue(Map<ResourceKey<Level>, LongLinkedOpenHashSet> map, ServerLevel level, long packed) {
        LongLinkedOpenHashSet queue = queue(map, level);
        synchronized (queue) {
            queue.add(packed);
        }
    }

    public static int queued(Map<ResourceKey<Level>, LongLinkedOpenHashSet> map, ServerLevel level) {
        LongLinkedOpenHashSet queue = map.get(level.dimension());
        if (queue == null) return 0;
        synchronized (queue) {
            return queue.size();
        }
    }

    /** Waiting main-thread work in this dimension: [to salt, to touch up, to reseed, remembered for later]. */
    public static int[] backlog(ServerLevel level) {
        PendingData pending = PENDING.get(level.dimension());
        return new int[]{queued(QUEUES, level), queued(TOUCHUP, level), queued(RESEED, level), pending == null ? 0 : pending.size()};
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            REGIONS.put(level.dimension(), new RegionIndex(level));
            PENDING.put(level.dimension(), level.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(PendingData::new, PendingData::load, null), "saltysea_pending"));
        }
    }

    /**
     * The chunk was just read from disk and hasn't joined the world yet (with C2ME this runs on a loading
     * thread). Only the chunk itself is touched here: no neighbours, no level access, no packets.
     */
    @SubscribeEvent
    public static void onChunkDataLoad(ChunkDataEvent.Load event) {
        if (!(event.getChunk() instanceof LevelChunk chunk) || !(chunk.getLevel() instanceof ServerLevel level)) {
            return;
        }
        try {
            if (!appliesTo(level) || !needsSalting(chunk)) {
                return;
            }
            int job = ChunkJobs.jobAt(level.dimension(), chunk.getPos().x, chunk.getPos().z);
            if (job < 0 || (job == 0 && !SaltySeaConfig.CONVERT_ON_LOAD.get())) {
                return;
            }
            long start = System.nanoTime();
            boolean untouched = untouched(chunk);
            Salinator.Result result = Salinator.salt(chunk, settings(level, true, untouched), sectionWriter(chunk), null);
            chunk.setData(SaltyContent.SALTED, Salinator.RULE_VERSION);
            chunk.setUnsaved(true);
            LOAD_NANOS.addAndGet(System.nanoTime() - start);
            LOAD_CHUNKS.incrementAndGet();
            LOAD_BLOCKS.addAndGet(result.changed());
            if (!untouched || result.borders() != 0) {
                LOADED.computeIfAbsent(level.dimension(), k -> new ConcurrentLinkedQueue<>())
                        .add(new long[]{chunk.getPos().toLong(), result.borders(), untouched ? 0 : 1});
            }
        } catch (RuntimeException e) {
            // Left unsalted; the main thread salts it once it has joined the world.
            SaltySea.LOGGER.error("Salty Sea: salting chunk {} while loading failed", chunk.getPos(), e);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk) || !appliesTo(level)) {
            return;
        }
        long packed = chunk.getPos().toLong();
        if (event.isNewChunk() && !needsSalting(chunk)) {
            enqueue(TOUCHUP, level, packed);
        } else if (needsSalting(chunk) && SaltySeaConfig.CONVERT_ON_LOAD.get()) {
            enqueue(QUEUES, level, packed);
        }
        PendingData pending = PENDING.get(level.dimension());
        if (pending != null && pending.remove(packed) && !untouched(chunk)) {
            enqueue(RESEED, level, packed);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long start = System.nanoTime();
        long deadline = start + SaltySeaConfig.MILLIS_PER_TICK.get() * 1_000_000L;
        try {
            takeLoaded(level);
            drain(level, TOUCHUP.get(level.dimension()), deadline, Work.TOUCH_UP);
            drain(level, QUEUES.get(level.dimension()), deadline, Work.SALT);
            drain(level, RESEED.get(level.dimension()), deadline, Work.RESEED);
        } catch (RuntimeException e) {
            // Never take the server down over salting; the chunk will be tried again when it next loads.
            SaltySea.LOGGER.error("Salty Sea: salting chunks in {} failed", level.dimension().location(), e);
        }
    }

    /** Follow-up for chunks salted while loading: reseed visited ones, and spread salt to visited neighbours. */
    private static void takeLoaded(ServerLevel level) {
        Queue<long[]> loaded = LOADED.get(level.dimension());
        if (loaded == null) {
            return;
        }
        for (long[] entry; (entry = loaded.poll()) != null; ) {
            ChunkPos pos = new ChunkPos(entry[0]);
            boolean visited = entry[2] != 0;
            if (visited && SaltySeaConfig.isOceanDimension(level.dimension())) {
                enqueue(RESEED, level, entry[0]);
            }
            spread(level, pos, (int) entry[1], visited);
        }
    }

    private enum Work { SALT, TOUCH_UP, RESEED }

    private static void drain(ServerLevel level, LongLinkedOpenHashSet queue, long deadline, Work work) {
        if (queue == null) {
            return;
        }
        int attempts;
        synchronized (queue) {
            attempts = queue.size();
        }
        while (attempts-- > 0 && System.nanoTime() < deadline) {
            long packed;
            synchronized (queue) {
                if (queue.isEmpty()) break;
                packed = queue.removeFirstLong();
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
            if (chunk == null) {
                if (work == Work.RESEED) {
                    RESEED_TRIES.remove(packed);
                    remember(level, packed);
                }
                continue;
            }
            long start = System.nanoTime();
            switch (work) {
                case SALT -> {
                    if (needsSalting(chunk)) salt(level, chunk);
                }
                case TOUCH_UP -> touchUp(level, chunk);
                case RESEED -> {
                    if (!neighboursReady(level, chunk.getPos())) {
                        // Its salty neighbours must be loaded to look across the edges. Try again later.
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
                }
            }
            MAIN_NANOS.addAndGet(System.nanoTime() - start);
            MAIN_CHUNKS.incrementAndGet();
        }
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

    /**
     * @param untouched use the worldgen rule (seed from any open sea column), as if the chunk were regenerated;
     *                  otherwise the careful rule for chunks that may have builds in them
     */
    private static Salinator.Settings settings(ServerLevel level, boolean deep, boolean untouched) {
        ResourceKey<Level> dimension = level.dimension();
        return new Salinator.Settings(
                level.getSeaLevel(),
                SaltySeaConfig.isOceanDimension(dimension),
                deep && SaltySeaConfig.DEEP_ENABLED.get() && SaltySeaConfig.isDeepDimension(dimension),
                SaltySeaConfig.DEEP_SALT_Y.get(),
                untouched ? 1 : SaltySeaConfig.MIN_OPEN_SEA_DEPTH.get(),
                SaltySeaConfig.FLOOD_FILL_COAST.get(),
                SaltySeaConfig.freshZones());
    }

    /** Salts a loaded chunk now (main thread) and marks it done. Returns the number of blocks changed. */
    public static int salt(ServerLevel level, LevelChunk chunk) {
        boolean untouched = untouched(chunk);
        LiveWriter writer = new LiveWriter(level, chunk);
        Salinator.Result result = Salinator.salt(chunk, settings(level, true, untouched), writer, untouched ? null : across(level));
        writer.flush();
        chunk.setData(SaltyContent.SALTED, Salinator.RULE_VERSION);
        chunk.setUnsaved(true);
        spread(level, chunk.getPos(), result.borders(), !untouched);
        return result.changed();
    }

    /** Runs the ocean pass again on an already-salted chunk, starting from salt water across its edges. */
    public static int reseed(ServerLevel level, LevelChunk chunk) {
        if (!SaltySeaConfig.isOceanDimension(level.dimension()) || needsSalting(chunk)
                || chunk.getData(SaltyContent.SALTED) == Salinator.REVERTED) {
            return 0;
        }
        LiveWriter writer = new LiveWriter(level, chunk);
        Salinator.Result result = Salinator.salt(chunk, settings(level, false, false), writer, across(level));
        writer.flush();
        if (result.changed() > 0) {
            chunk.setUnsaved(true);
            spread(level, chunk.getPos(), result.borders(), true);
        }
        return result.changed();
    }

    /** A newly generated chunk: plants and water a neighbour's decoration added after this chunk was salted. */
    static int touchUp(ServerLevel level, LevelChunk chunk) {
        if (!SaltySeaConfig.WORLDGEN_ENABLED.get()) {
            return 0;
        }
        ResourceKey<Level> dimension = level.dimension();
        boolean deep = SaltySeaConfig.DEEP_ENABLED.get() && SaltySeaConfig.isDeepDimension(dimension);
        int seaLevel = SaltySeaConfig.isOceanDimension(dimension) ? level.getSeaLevel() : level.getMinBuildHeight();
        LiveWriter writer = new LiveWriter(level, chunk);
        int changed = Salinator.touchUp(chunk, seaLevel, deep, SaltySeaConfig.DEEP_SALT_Y.get(), writer);
        writer.flush();
        if (changed > 0) {
            chunk.setUnsaved(true);
        }
        return changed;
    }

    /** Turns the chunk's salt water back into fresh water and marks it so it isn't salted again. */
    public static int revert(ServerLevel level, LevelChunk chunk) {
        LiveWriter writer = new LiveWriter(level, chunk);
        int changed = Salinator.revert(chunk, writer);
        writer.flush();
        chunk.setData(SaltyContent.SALTED, Salinator.REVERTED);
        chunk.setUnsaved(true);
        return changed;
    }

    /**
     * New salt water reached these edges: visited neighbours on those sides get a reseed. Untouched neighbours
     * don't need one: they are salted with the worldgen rule, which needs nothing from across the edge.
     *
     * @param fromVisited remember unloaded neighbours for later only when salt came out of a visited chunk
     *                    (an untouched chunk's neighbours are almost always untouched too)
     */
    private static void spread(ServerLevel level, ChunkPos pos, int borders, boolean fromVisited) {
        if (borders == 0 || !SaltySeaConfig.isOceanDimension(level.dimension())) {
            return;
        }
        spreadTo(level, pos.x - 1, pos.z, (borders & Salinator.WEST) != 0, fromVisited);
        spreadTo(level, pos.x + 1, pos.z, (borders & Salinator.EAST) != 0, fromVisited);
        spreadTo(level, pos.x, pos.z - 1, (borders & Salinator.NORTH) != 0, fromVisited);
        spreadTo(level, pos.x, pos.z + 1, (borders & Salinator.SOUTH) != 0, fromVisited);
    }

    private static void spreadTo(ServerLevel level, int x, int z, boolean touched, boolean fromVisited) {
        if (!touched) {
            return;
        }
        long packed = ChunkPos.asLong(x, z);
        LevelChunk neighbour = level.getChunkSource().getChunkNow(x, z);
        if (neighbour == null) {
            if (fromVisited) remember(level, packed);
            return;
        }
        if (needsSalting(neighbour) || untouched(neighbour)) {
            return; // salted on its own, and looks across its edges then if it needs to
        }
        enqueue(RESEED, level, packed);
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
                return last != null && SaltWater.isSalt(last.getBlockState(cursor.set(x, y, z)).getFluidState());
            }
        };
    }

    /** For a chunk that hasn't joined the world yet: writes straight into its sections, nothing else. */
    static Salinator.Writer sectionWriter(LevelChunk chunk) {
        return (pos, state) -> chunk.getSection(chunk.getSectionIndex(pos.getY()))
                .setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, false);
    }

    /**
     * For a chunk in the world: writes straight into the chunk section (no neighbour updates, no fluid ticks,
     * so Flowing Fluids doesn't start levelling the sea; no light change, water and salt water filter light
     * the same). Players get the change in one go when done: a few block updates, or the whole chunk again.
     */
    static final class LiveWriter implements Salinator.Writer {
        private static final int RESEND_CHUNK_ABOVE = 64;
        private final ServerLevel level;
        private final LevelChunk chunk;
        private final LongArrayList changed = new LongArrayList();

        LiveWriter(ServerLevel level, LevelChunk chunk) {
            this.level = level;
            this.chunk = chunk;
        }

        @Override
        public void set(BlockPos pos, BlockState state) {
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(pos.getY()));
            section.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, false);
            if (state.hasBlockEntity()) {
                BlockEntity blockEntity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK);
                if (blockEntity != null) blockEntity.setBlockState(state);
            }
            changed.add(pos.asLong());
        }

        void flush() {
            if (changed.isEmpty()) {
                return;
            }
            if (changed.size() <= RESEND_CHUNK_ABOVE) {
                for (int i = 0; i < changed.size(); i++) {
                    level.getChunkSource().blockChanged(BlockPos.of(changed.getLong(i)));
                }
            } else {
                var players = level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false);
                if (!players.isEmpty()) {
                    ClientboundLevelChunkWithLightPacket packet = new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null);
                    for (ServerPlayer player : players) player.connection.send(packet);
                }
            }
            changed.clear();
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            QUEUES.remove(level.dimension());
            TOUCHUP.remove(level.dimension());
            LOADED.remove(level.dimension());
            RESEED.remove(level.dimension());
            PENDING.remove(level.dimension());
            REGIONS.remove(level.dimension());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        QUEUES.clear();
        TOUCHUP.clear();
        LOADED.clear();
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

        synchronized int size() {
            return chunks.size();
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
