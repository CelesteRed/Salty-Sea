package com.celestered.saltysea;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code config/saltysea-common.toml}. The server's copy decides everything that happens in the world. */
public final class SaltySeaConfig {
    private SaltySeaConfig() {}

    public enum LavaMode { OBSIDIAN_EVAPORATE, NONE }

    public static final ModConfigSpec SPEC;

    // [worldgen]
    public static final ModConfigSpec.BooleanValue WORLDGEN_ENABLED;
    public static final ModConfigSpec.BooleanValue FLOOD_FILL_COAST;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> FRESH_ZONES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> OCEAN_DIMENSIONS;
    // [fluid]
    public static final ModConfigSpec.BooleanValue SOURCE_CONVERSION;
    public static final ModConfigSpec.IntValue FRESH_TO_SALT_NEIGHBOURS;
    public static final ModConfigSpec.EnumValue<LavaMode> LAVA_MODE;
    public static final ModConfigSpec.BooleanValue CONCRETE_HARDENS;
    // [plants]
    public static final ModConfigSpec.BooleanValue KELP_GROWS;
    // [machines]
    public static final ModConfigSpec.BooleanValue BLOCK_WATER_WHEELS;
    public static final ModConfigSpec.BooleanValue SALTY_WATERLOGGED_PICKUP;
    public static final ModConfigSpec.BooleanValue DEEP_SEAS_COMPAT;
    // [drinking]
    public static final ModConfigSpec.BooleanValue DRINK_MESSAGE;
    // [swimming]
    public static final ModConfigSpec.DoubleValue SWIM_AIR_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SWIM_DAMAGE_PER_SECOND;
    public static final ModConfigSpec.BooleanValue SWIM_BLINDNESS;
    public static final ModConfigSpec.BooleanValue SWIM_MERLINGS_AFFECTED;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SWIM_MERLING_ORIGINS;
    // [merlings]
    public static final ModConfigSpec.BooleanValue MERLINGS_NO_THIRST;
    // [pan]
    public static final ModConfigSpec.IntValue PAN_TICKS_PER_BUCKET;
    public static final ModConfigSpec.IntValue PAN_SALT_PER_BUCKET;
    public static final ModConfigSpec.IntValue PAN_HEAT_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue PAN_NEEDS_SKY;
    public static final ModConfigSpec.BooleanValue PAN_RAIN_PAUSES;
    // [curing]
    public static final ModConfigSpec.BooleanValue CURING_ENABLED;
    public static final ModConfigSpec.DoubleValue CURING_SATURATION_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue CURING_SPOIL_TIME_MULTIPLIER;
    public static final ModConfigSpec.IntValue CURING_THIRST_COST;
    // [deep]
    public static final ModConfigSpec.BooleanValue DEEP_ENABLED;
    public static final ModConfigSpec.IntValue DEEP_SALT_Y;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DEEP_SALT_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue DEEP_RUNTIME;
    // [retrofit]
    public static final ModConfigSpec.BooleanValue CONVERT_ON_LOAD;
    public static final ModConfigSpec.IntValue MILLIS_PER_TICK;
    public static final ModConfigSpec.IntValue UNTOUCHED_TICKS;
    public static final ModConfigSpec.IntValue MIN_OPEN_SEA_DEPTH;
    public static final ModConfigSpec.IntValue CONVERT_COMMAND_MS_PER_TICK;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("How new chunks get their salt water.").push("worldgen");
        WORLDGEN_ENABLED = b.comment("Turn ocean water into salt water when chunks generate.")
                .define("enabled", true);
        FLOOD_FILL_COAST = b.comment("Also salt fresh water that touches the sea inside the same chunk (coastal shallows in non-ocean biomes). Never enters #saltysea:always_fresh biomes (rivers, swamps).")
                .define("floodFillCoast", true);
        FRESH_ZONES = b.comment("Circles that always stay fresh, as \"x,z,radius\". Example: [\"0,0,160\"] keeps a spawn lake fresh.")
                .defineListAllowEmpty("freshZones", List.of(), () -> "0,0,100", SaltySeaConfig::isZone);
        OCEAN_DIMENSIONS = b.comment("Dimensions whose oceans become salt water.")
                .defineListAllowEmpty("dimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld", SaltySeaConfig::isId);
        b.pop();

        b.comment("How salt water behaves as a block.").push("fluid");
        SOURCE_CONVERSION = b.comment("Two salt water sources make a third, like water. Off: the sea is finite and a big intake really drains it.")
                .define("sourceConversion", false);
        FRESH_TO_SALT_NEIGHBOURS = b.comment("Fresh water turns salty when at least this many of its 6 neighbours are salt water. 0 turns this off.")
                .defineInRange("freshToSaltNeighbours", 3, 0, 6);
        LAVA_MODE = b.comment("OBSIDIAN_EVAPORATE: where salt water touches lava, the lava turns to obsidian and the salt water boils away (no cobblestone or stone). NONE: they ignore each other.")
                .defineEnum("lavaMode", LavaMode.OBSIDIAN_EVAPORATE);
        CONCRETE_HARDENS = b.comment("Concrete powder hardens in salt water.")
                .define("concreteHardens", false);
        b.pop();

        b.comment("Sea plants.").push("plants");
        KELP_GROWS = b.comment("Kelp grows in salt water, by itself and with bone meal (vanilla kelp, Hybrid Aquatic's bull kelp, delesseria and sargassum).",
                        "Off: you can still place it there, block by block. Kelp in fresh water always grows.")
                .define("kelpGrows", false);
        b.pop();

        b.comment("Create and other machines.").push("machines");
        BLOCK_WATER_WHEELS = b.comment("Create water wheels don't spin in salt water.")
                .define("blockWaterWheels", true);
        SALTY_WATERLOGGED_PICKUP = b.comment("A bucket, hose pulley or open pipe emptying a waterlogged block next to salt water (or below the deep-salt line) gets salt water, not fresh water.")
                .define("saltyWaterloggedPickup", true);
        DEEP_SEAS_COMPAT = b.comment("Create Deep Seas ballast vents and decompression chambers give salt water when they sit in salt water.")
                .define("deepSeasCompat", true);
        b.pop();

        b.push("drinking");
        DRINK_MESSAGE = b.comment("Show \"Salt water isn't drinkable\" when someone tries to fill a bottle, canteen or flask from salt water. Drinking it is always impossible.")
                .define("message", true);
        b.pop();

        b.comment("What swimming in salt water does to players. Creative and spectator players are never affected.").push("swimming");
        SWIM_AIR_MULTIPLIER = b.comment("Players run out of air this many times faster with their head in salt water (1 = like water).",
                        "Respiration, Water Breathing and conduits still work.")
                .defineInRange("airLossMultiplier", 2.0D, 1.0D, 10.0D);
        SWIM_DAMAGE_PER_SECOND = b.comment("Damage per second while in salt water (0 = off).")
                .defineInRange("damagePerSecond", 0.0D, 0.0D, 20.0D);
        SWIM_BLINDNESS = b.comment("Blindness while the head is in salt water: the salt burns your eyes.",
                        "A helmet in #saltysea:protects_eyes keeps it out (diving helmets, pressure goggles, turtle shell).")
                .define("blindness", true);
        SWIM_MERLINGS_AFFECTED = b.comment("Merlings (Origins) get these effects too.")
                .define("merlingsAffected", false);
        SWIM_MERLING_ORIGINS = b.comment("Origins that count as Merlings for merlingsAffected.")
                .defineListAllowEmpty("merlingOrigins", List.of("origins:merling"), () -> "origins:merling", SaltySeaConfig::isId);
        b.pop();

        b.comment("Merlings (Origins), using the origins listed in swimming.merlingOrigins.").push("merlings");
        MERLINGS_NO_THIRST = b.comment("With Tough As Nails installed: Merlings have no thirst bar and never need to drink, only hunger.",
                        "Set this on the server and on every client (the bar is hidden on the client).")
                .define("noThirst", true);
        b.pop();

        b.comment("Evaporation Pan: early-game salt from salt water, no fresh water.").push("pan");
        PAN_TICKS_PER_BUCKET = b.comment("Ticks of sunshine to evaporate 1000 mB at biome temperature 0.8.")
                .defineInRange("ticksPer1000mB", 6000, 20, 1_000_000);
        PAN_SALT_PER_BUCKET = b.comment("Salt items per 1000 mB evaporated.")
                .defineInRange("saltPer1000mB", 2, 0, 64);
        PAN_HEAT_MULTIPLIER = b.comment("Speed multiplier over a heat source (campfire, fire, magma, lit blaze burner). Heated pans also work at night and in rain.")
                .defineInRange("heatMultiplier", 4, 1, 100);
        PAN_NEEDS_SKY = b.comment("Unheated pans need to see the sky.")
                .define("needsSky", true);
        PAN_RAIN_PAUSES = b.comment("Unheated pans pause in rain.")
                .define("rainPauses", true);
        b.pop();

        b.comment("Salt-cured food.").push("curing");
        CURING_ENABLED = b.comment("Allow curing meat and fish with salt in a crafting grid.")
                .define("enabled", true);
        CURING_SATURATION_MULTIPLIER = b.comment("Saturation of cured food compared with the uncured food.")
                .defineInRange("saturationMultiplier", 0.5D, 0D, 10D);
        CURING_SPOIL_TIME_MULTIPLIER = b.comment("With Spoiled installed: cured food takes this many times longer to spoil.")
                .defineInRange("spoilTimeMultiplier", 3.0D, 1D, 100D);
        CURING_THIRST_COST = b.comment("With Tough As Nails installed: thirst points lost when eating cured food.")
                .defineInRange("thirstCost", 1, 0, 20);
        b.pop();

        b.comment("All water below a height is salt water.").push("deep");
        DEEP_ENABLED = b.comment("Water below deepSaltY is salt water: cave lakes, aquifers, springs, and fresh water placed there later.")
                .define("enabled", true);
        DEEP_SALT_Y = b.comment("Water below this Y is salt water.")
                .defineInRange("deepSaltY", 0, -2048, 2048);
        DEEP_SALT_DIMENSIONS = b.comment("Dimensions where the deep rule applies.")
                .defineListAllowEmpty("deepSaltDimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld", SaltySeaConfig::isId);
        DEEP_RUNTIME = b.comment("Also turn fresh water salty when it is placed, flows or ticks below deepSaltY (not only at generation).")
                .define("runtime", true);
        b.pop();

        b.comment("Worlds that existed before Salty Sea was installed.").push("retrofit");
        CONVERT_ON_LOAD = b.comment("Salt each chunk's sea (and its water below deepSaltY) the first time it loads.",
                        "This happens while the chunk is read from disk, before any player sees it, on the chunk loading threads",
                        "(with C2ME, off the main server thread). Ponds and moats not connected to the open sea stay fresh.")
                .define("convertOnLoad", true);
        UNTOUCHED_TICKS = b.comment("A chunk where players have spent less than this many ticks in total (its InhabitedTime) counts as untouched:",
                        "nobody can have built there, so it is salted exactly the way a newly generated chunk is, as if it had been",
                        "regenerated. Other chunks get the careful rule (minOpenSeaDepth, then spreading from the salty sea next to them).",
                        "0 = treat every chunk as possibly built on.")
                .defineInRange("untouchedTicks", 1200, 0, Integer.MAX_VALUE);
        MILLIS_PER_TICK = b.comment("Milliseconds per server tick the main thread may spend on the follow-up work: spreading salt into the shallow",
                        "coasts of visited chunks, and touching up newly generated chunks.")
                .defineInRange("millisPerTick", 3, 1, 50);
        MIN_OPEN_SEA_DEPTH = b.comment("In visited chunks, a column only starts a conversion if it holds at least this many blocks of water reaching up to sea level.")
                .defineInRange("minOpenSeaDepth", 3, 1, 64);
        CONVERT_COMMAND_MS_PER_TICK = b.comment("Milliseconds per tick that /saltysea convert, revert and scan may spend.")
                .defineInRange("commandMillisPerTick", 25, 1, 1000);
        b.pop();

        SPEC = b.build();
    }

    // ---- parsed caches (rebuilt on load/reload) ----

    /** A circle that stays fresh. */
    public record FreshZone(int x, int z, int radius) {
        public boolean contains(int bx, int bz) {
            long dx = bx - x, dz = bz - z;
            return dx * dx + dz * dz <= (long) radius * radius;
        }

        /** True if any part of the 16x16 chunk could be inside the circle. */
        public boolean touchesChunk(int chunkX, int chunkZ) {
            int minX = chunkX << 4, minZ = chunkZ << 4;
            int cx = Math.max(minX, Math.min(x, minX + 15));
            int cz = Math.max(minZ, Math.min(z, minZ + 15));
            return contains(cx, cz);
        }
    }

    private static volatile List<FreshZone> freshZones = List.of();
    private static volatile Set<ResourceKey<Level>> oceanDimensions = Set.of(Level.OVERWORLD);
    private static volatile Set<ResourceKey<Level>> deepDimensions = Set.of(Level.OVERWORLD);

    public static void rebuildCaches() {
        List<FreshZone> zones = new ArrayList<>();
        for (String s : FRESH_ZONES.get()) {
            String[] p = s.split(",");
            try {
                zones.add(new FreshZone(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim())));
            } catch (RuntimeException e) {
                SaltySea.LOGGER.warn("Ignoring bad freshZones entry \"{}\" (want \"x,z,radius\")", s);
            }
        }
        freshZones = List.copyOf(zones);
        oceanDimensions = parseDimensions(OCEAN_DIMENSIONS.get());
        deepDimensions = parseDimensions(DEEP_SALT_DIMENSIONS.get());
    }

    private static Set<ResourceKey<Level>> parseDimensions(List<? extends String> ids) {
        Set<ResourceKey<Level>> out = new HashSet<>();
        for (String id : ids) {
            ResourceLocation rl = ResourceLocation.tryParse(id.trim());
            if (rl != null) {
                out.add(ResourceKey.create(Registries.DIMENSION, rl));
            }
        }
        return Set.copyOf(out);
    }

    public static List<FreshZone> freshZones() {
        return freshZones;
    }

    public static boolean inFreshZone(int x, int z) {
        for (FreshZone zone : freshZones) {
            if (zone.contains(x, z)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isOceanDimension(ResourceKey<Level> dimension) {
        return oceanDimensions.contains(dimension);
    }

    public static boolean isDeepDimension(ResourceKey<Level> dimension) {
        return deepDimensions.contains(dimension);
    }

    private static boolean isZone(Object o) {
        if (!(o instanceof String s)) return false;
        String[] p = s.split(",");
        if (p.length != 3) return false;
        try {
            for (String part : p) Integer.parseInt(part.trim());
            return Integer.parseInt(p[2].trim()) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isId(Object o) {
        return o instanceof String s && ResourceLocation.tryParse(s.trim()) != null;
    }
}
