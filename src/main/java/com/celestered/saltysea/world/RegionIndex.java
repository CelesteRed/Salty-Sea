package com.celestered.saltysea.world;

import com.celestered.saltysea.SaltySea;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Which chunks exist on disk, read from the region files' location tables (like Chunky). Lets us load a chunk
 * without accidentally generating a new one. Headers are cached for a minute.
 */
final class RegionIndex {
    private final Path regionDir;
    private final Long2ObjectOpenHashMap<int[]> headers = new Long2ObjectOpenHashMap<>();
    private final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap readAt = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
    private static final int[] MISSING = new int[0];

    RegionIndex(ServerLevel level) {
        this.regionDir = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
    }

    /** True if the chunk is saved on disk (it may also just be loaded and not saved yet; check that separately). */
    boolean existsOnDisk(int chunkX, int chunkZ) {
        int[] header = header(chunkX >> 5, chunkZ >> 5);
        return header != MISSING && header[(chunkX & 31) + (chunkZ & 31) * 32] != 0;
    }

    boolean exists(ServerLevel level, int chunkX, int chunkZ) {
        return level.getChunkSource().getChunkNow(chunkX, chunkZ) != null || existsOnDisk(chunkX, chunkZ);
    }

    int[] header(int regionX, int regionZ) {
        long key = ChunkPos.asLong(regionX, regionZ);
        long now = System.currentTimeMillis();
        if (!readAt.containsKey(key) || now - readAt.get(key) > 60_000) {
            int[] read = read(regionDir.resolve("r." + regionX + "." + regionZ + ".mca"));
            headers.put(key, read == null ? MISSING : read);
            readAt.put(key, now);
        }
        return headers.get(key);
    }

    @Nullable
    private static int[] read(Path file) {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
            if (raf.length() < 4096) return null;
            int[] header = new int[1024];
            for (int i = 0; i < 1024; i++) header[i] = raf.readInt();
            return header;
        } catch (IOException e) {
            SaltySea.LOGGER.warn("Couldn't read region file {}", file, e);
            return null;
        }
    }
}
