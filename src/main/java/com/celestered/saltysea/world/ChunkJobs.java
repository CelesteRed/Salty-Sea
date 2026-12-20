package com.celestered.saltysea.world;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.SaltySeaConfig;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * {@code /saltysea convert|revert|scan}: walks every generated chunk in a radius (read from the region files,
 * like Chunky), loads it, works on it and lets it unload. Spends at most
 * {@code commandMillisPerTick} per tick. Convert and revert jobs survive a restart.
 */
public final class ChunkJobs {
    private ChunkJobs() {}

    public enum Mode { CONVERT, REVERT, SCAN }

    public static final class Job {
        final Mode mode;
        final ResourceKey<Level> dimension;
        final int centerX, centerZ, radius;
        long[] chunks;
        /** 0 = the main pass; 1+ = reseed passes over coast chunks whose neighbours turned salty after them. */
        int phase;
        /** Next chunk to request. */
        int index;
        /** Requested (load ticket added) but not yet worked on. */
        final it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet inFlight = new it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet();
        /** For each chunk in flight: the chunks held loaded for it (itself, plus its neighbours in coast passes). */
        final it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<long[]> held = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
        /** For each chunk in flight: the id of its load tickets. */
        final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap ticketIds = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
        int done;
        /** Chunks worked on over all passes. */
        int total;
        long changed;
        final long[] census = new long[6];
        @Nullable CommandSourceStack source;
        int lastReportedPercent = -1;
        long lastReportMillis = System.currentTimeMillis();

        Job(Mode mode, ResourceKey<Level> dimension, int centerX, int centerZ, int radius, long[] chunks, int index) {
            this.mode = mode;
            this.dimension = dimension;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.radius = radius;
            this.chunks = chunks;
            this.index = index;
        }

        int percent() {
            return chunks.length == 0 ? 100 : (int) (100L * done / chunks.length);
        }

        /** Where a resumed job may safely restart (chunks in flight are simply done again). */
        int resumeIndex() {
            return Math.max(0, index - inFlight.size());
        }

        public String describe() {
            return String.format(Locale.ROOT, "%s %s r=%d around %d,%d: %d%% (%d/%d chunks)%s",
                    mode.name().toLowerCase(Locale.ROOT), dimension.location(), radius, centerX, centerZ, percent(), done, chunks.length,
                    phase > 0 ? ", coast pass " + phase : "");
        }
    }

    private static final List<Job> JOBS = new ArrayList<>();

    /** Convert (+1) and revert (-1) areas of the running jobs, readable from the chunk loading threads. */
    private record Area(ResourceKey<Level> dimension, int chunkX, int chunkZ, long radiusChunks, int sign) {}
    private static volatile List<Area> areas = List.of();

    private static void updateAreas() {
        List<Area> list = new ArrayList<>();
        for (Job job : JOBS) {
            if (job.mode == Mode.SCAN) continue;
            list.add(new Area(job.dimension, job.centerX >> 4, job.centerZ >> 4, (job.radius >> 4) + 2, job.mode == Mode.CONVERT ? 1 : -1));
        }
        areas = List.copyOf(list);
    }

    /** +1 inside a running convert job, -1 inside a running revert job, 0 otherwise. Any thread. */
    public static int jobAt(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        for (Area area : areas) {
            long dx = chunkX - area.chunkX(), dz = chunkZ - area.chunkZ();
            if (area.dimension() == dimension && dx * dx + dz * dz <= area.radiusChunks() * area.radiusChunks()) {
                return area.sign();
            }
        }
        return 0;
    }

    /** Chunks waiting to be worked on are held loaded (FULL, not ticking) by this ticket, like Chunky does. */
    private static final net.minecraft.server.level.TicketType<Long> TICKET =
            net.minecraft.server.level.TicketType.create("saltysea", Long::compare, 20 * 60);
    private static long nextTicketId;
    /** How many chunks may be loading at once per job. */
    private static final int IN_FLIGHT = 48;

    public static List<Job> jobs() {
        return JOBS;
    }

    public static Job start(Mode mode, ServerLevel level, int centerX, int centerZ, int radius, @Nullable CommandSourceStack source) {
        long[] chunks = generatedChunks(level, centerX, centerZ, radius);
        Job job = new Job(mode, level.dimension(), centerX, centerZ, radius, chunks, 0);
        job.source = source;
        JOBS.add(job);
        updateAreas();
        save(level.getServer());
        return job;
    }

    public static int stopAll(MinecraftServer server) {
        int n = JOBS.size();
        for (Job job : JOBS) {
            ServerLevel level = server.getLevel(job.dimension);
            if (level == null) continue;
            for (long packed : job.inFlight.toLongArray()) {
                release(level, job, packed);
            }
        }
        JOBS.clear();
        updateAreas();
        save(server);
        return n;
    }

    // ------------------------------------------------------------ running

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (JOBS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long deadline = System.nanoTime() + SaltySeaConfig.CONVERT_COMMAND_MS_PER_TICK.get() * 1_000_000L;
        Iterator<Job> it = JOBS.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            ServerLevel level = server.getLevel(job.dimension);
            if (level == null) {
                it.remove();
                updateAreas();
                continue;
            }
            try {
                if (runJob(job, level, deadline)) {
                    it.remove();
                    updateAreas();
                    save(server);
                }
            } catch (RuntimeException e) {
                // Never take the server down: stop this job, release its chunks and tell whoever started it.
                SaltySea.LOGGER.error("Salty Sea: {} failed and was stopped", job.describe(), e);
                for (long packed : job.inFlight.toLongArray()) release(level, job, packed);
                if (job.source != null) {
                    job.source.sendFailure(Component.literal("Salty Sea job failed and was stopped: " + e));
                }
                it.remove();
                updateAreas();
                save(server);
            }
            if (System.nanoTime() >= deadline) {
                break;
            }
        }
    }

    /** One tick of work on a job. Returns true when the job is finished. */
    private static boolean runJob(Job job, ServerLevel level, long deadline) {
            // Ask for more chunks; the server loads them in the background.
            while (job.inFlight.size() < IN_FLIGHT && job.index < job.chunks.length) {
                long packed = job.chunks[job.index++];
                long[] hold = job.phase == 0 ? new long[]{packed} : withNeighbours(level, packed);
                long id = nextTicketId++;
                for (long h : hold) {
                    level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(h), 0, id);
                }
                job.ticketIds.put(packed, id);
                job.held.put(packed, hold);
                job.inFlight.add(packed);
            }
            // Work on the ones that have finished loading.
            var it2 = job.inFlight.iterator();
            while (it2.hasNext() && System.nanoTime() < deadline) {
                long packed = it2.nextLong();
                long[] hold = job.held.get(packed);
                if (hold == null) {
                    it2.remove();
                    continue;
                }
                boolean ready = true;
                for (long h : hold) {
                    if (level.getChunkSource().getChunkNow(ChunkPos.getX(h), ChunkPos.getZ(h)) == null) {
                        ready = false;
                        break;
                    }
                }
                if (!ready) {
                    continue;
                }
                LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
                work(job, level, chunk);
                release(level, job, packed);
                it2.remove();
                job.done++;
                job.total++;
            }
            report(job, false);
            if (job.index >= job.chunks.length && job.inFlight.isEmpty() && nextReseedPhase(job, level)) {
                return false;
            }
            if (job.index >= job.chunks.length && job.inFlight.isEmpty()) {
                report(job, true);
                return true;
            }
            return false;
    }

    /** The chunk plus its neighbours that exist (never asks for a chunk that would have to be generated). */
    private static long[] withNeighbours(ServerLevel level, long packed) {
        int x = ChunkPos.getX(packed), z = ChunkPos.getZ(packed);
        RegionIndex regions = ChunkSalter.regions(level);
        LongArrayList out = new LongArrayList();
        out.add(packed);
        int[][] offsets = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] o : offsets) {
            if (regions.exists(level, x + o[0], z + o[1])) out.add(ChunkPos.asLong(x + o[0], z + o[1]));
        }
        return out.toLongArray();
    }

    private static void release(ServerLevel level, Job job, long packed) {
        long[] hold = job.held.remove(packed);
        if (hold == null || !job.ticketIds.containsKey(packed)) return;
        long id = job.ticketIds.remove(packed);
        for (long h : hold) {
            level.getChunkSource().removeRegionTicket(TICKET, new ChunkPos(h), 0, id);
        }
    }

    /**
     * After converting, coast chunks that were done before the sea next to them turned salty are waiting for a
     * reseed. Walk them now (a few rounds, each round can uncover more).
     */
    private static boolean nextReseedPhase(Job job, ServerLevel level) {
        if (job.mode != Mode.CONVERT || job.phase >= 8 || ChunkSalter.pending(level) == null) {
            return false;
        }
        long[] waiting = ChunkSalter.pending(level).within(job.centerX >> 4, job.centerZ >> 4, (job.radius >> 4) + 1);
        if (waiting.length == 0) {
            return false;
        }
        job.phase++;
        job.chunks = waiting;
        job.index = 0;
        job.done = 0;
        return true;
    }

    private static void work(Job job, ServerLevel level, LevelChunk chunk) {
        switch (job.mode) {
            case CONVERT -> {
                if (ChunkSalter.needsSalting(chunk)) {
                    job.changed += ChunkSalter.salt(level, chunk);
                } else if (job.phase > 0) {
                    // (Loading it may already have taken it off the waiting list.)
                    if (ChunkSalter.pending(level) != null) ChunkSalter.pending(level).remove(chunk.getPos().toLong());
                    job.changed += ChunkSalter.reseed(level, chunk);
                }
            }
            case REVERT -> job.changed += ChunkSalter.revert(level, chunk);
            case SCAN -> Salinator.census(chunk, SaltySeaConfig.DEEP_SALT_Y.get(), job.census);
        }
    }

    private static void report(Job job, boolean finished) {
        int percent = job.percent();
        long now = System.currentTimeMillis();
        if (!finished && (percent / 10 == job.lastReportedPercent / 10 || now - job.lastReportMillis < 5000)) {
            return;
        }
        job.lastReportedPercent = percent;
        job.lastReportMillis = now;
        Component message;
        if (finished && job.mode == Mode.SCAN) {
            int deepY = SaltySeaConfig.DEEP_SALT_Y.get();
            message = Component.translatable("commands.saltysea.scan.done", job.chunks.length,
                    String.format(Locale.ROOT, "%,d", job.census[0]), String.format(Locale.ROOT, "%,d", job.census[1]),
                    deepY,
                    String.format(Locale.ROOT, "%,d", job.census[2]), String.format(Locale.ROOT, "%,d", job.census[3]),
                    String.format(Locale.ROOT, "%,d", job.census[4]), String.format(Locale.ROOT, "%,d", job.census[5]));
        } else if (finished) {
            message = Component.translatable("commands.saltysea." + job.mode.name().toLowerCase(Locale.ROOT) + ".done",
                    job.total, String.format(Locale.ROOT, "%,d", job.changed));
        } else {
            message = Component.translatable("commands.saltysea.progress", job.mode.name().toLowerCase(Locale.ROOT), percent,
                    job.done, job.chunks.length, String.format(Locale.ROOT, "%,d", job.changed));
            if (job.phase > 0) {
                message = message.copy().append(" (coast pass " + job.phase + ")");
            }
        }
        Component finalMessage = message;
        SaltySea.LOGGER.info("Salty Sea: {}", finalMessage.getString());
        if (job.source != null) {
            job.source.sendSuccess(() -> finalMessage, finished);
        }
    }

    // ------------------------------------------------------------ which chunks exist

    /** Chunks in the radius that exist on disk or are loaded, nearest first. */
    static long[] generatedChunks(ServerLevel level, int centerX, int centerZ, int radius) {
        RegionIndex regions = ChunkSalter.regions(level);
        int minCX = (centerX - radius) >> 4, maxCX = (centerX + radius) >> 4;
        int minCZ = (centerZ - radius) >> 4, maxCZ = (centerZ + radius) >> 4;
        int ccx = centerX >> 4, ccz = centerZ >> 4;
        long radiusChunks = (radius >> 4) + 1;
        LongArrayList out = new LongArrayList();
        for (int cx = minCX; cx <= maxCX; cx++) {
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                long dx = cx - ccx, dz = cz - ccz;
                if (dx * dx + dz * dz > radiusChunks * radiusChunks) continue;
                if (regions.exists(level, cx, cz)) out.add(ChunkPos.asLong(cx, cz));
            }
        }
        // Nearest first, so the area around the centre is done early. Deterministic, so a resumed job lines up.
        long[] chunks = out.toLongArray();
        Long[] boxed = new Long[chunks.length];
        for (int i = 0; i < chunks.length; i++) boxed[i] = chunks[i];
        java.util.Arrays.sort(boxed, (a, b) -> {
            long ax = ChunkPos.getX(a) - ccx, az = ChunkPos.getZ(a) - ccz, bx = ChunkPos.getX(b) - ccx, bz = ChunkPos.getZ(b) - ccz;
            int c = Long.compare(ax * ax + az * az, bx * bx + bz * bz);
            return c != 0 ? c : Long.compare(a, b);
        });
        for (int i = 0; i < chunks.length; i++) chunks[i] = boxed[i];
        return chunks;
    }

    // ------------------------------------------------------------ surviving restarts

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        JobsData data = data(server);
        JOBS.clear();
        for (CompoundTag tag : data.saved) {
            Mode mode = Mode.valueOf(tag.getString("Mode"));
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("Dimension"));
            ServerLevel level = dim == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
            if (level == null) continue;
            int cx = tag.getInt("X"), cz = tag.getInt("Z"), radius = tag.getInt("Radius");
            Job job = new Job(mode, level.dimension(), cx, cz, radius, generatedChunks(level, cx, cz, radius), tag.getInt("Index"));
            job.changed = tag.getLong("Changed");
            job.done = job.index;
            JOBS.add(job);
            SaltySea.LOGGER.info("Salty Sea: resuming {}", job.describe());
        }
        updateAreas();
        data.saved.clear();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        // The world saves after this event; JobsData writes the live progress then.
        save(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JOBS.clear();
        updateAreas();
    }

    private static void save(MinecraftServer server) {
        data(server).setDirty();
    }

    private static ListTag serializeJobs() {
        ListTag list = new ListTag();
        for (Job job : JOBS) {
            if (job.mode == Mode.SCAN) continue;
            CompoundTag tag = new CompoundTag();
            tag.putString("Mode", job.mode.name());
            tag.putString("Dimension", job.dimension.location().toString());
            tag.putInt("X", job.centerX);
            tag.putInt("Z", job.centerZ);
            tag.putInt("Radius", job.radius);
            tag.putInt("Index", job.resumeIndex());
            tag.putLong("Changed", job.changed);
            list.add(tag);
        }
        return list;
    }

    private static JobsData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(JobsData::new, JobsData::load, null), "saltysea_jobs");
    }

    static final class JobsData extends SavedData {
        final List<CompoundTag> saved = new ArrayList<>();

        static JobsData load(CompoundTag tag, HolderLookup.Provider registries) {
            JobsData data = new JobsData();
            ListTag list = tag.getList("Jobs", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) data.saved.add(list.getCompound(i));
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            // Always the live progress of the running jobs.
            tag.put("Jobs", serializeJobs());
            return tag;
        }

        @Override
        public boolean isDirty() {
            // Progress moves every tick; always write the current state when the world saves.
            return true;
        }
    }
}
