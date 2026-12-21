package com.celestered.saltysea.registry;

import com.celestered.saltysea.SaltySea;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.Fluid;

public final class SaltyTags {
    private SaltyTags() {}

    /** Biomes whose sea becomes salt water. */
    public static final TagKey<Biome> SALTY = TagKey.create(Registries.BIOME, SaltySea.id("salty"));
    /** Biomes the coastal flood fill never enters (rivers, swamps). */
    public static final TagKey<Biome> ALWAYS_FRESH = TagKey.create(Registries.BIOME, SaltySea.id("always_fresh"));

    /** Fluids the Evaporation Pan accepts. */
    public static final TagKey<Fluid> EVAPORABLE = TagKey.create(Registries.FLUID, SaltySea.id("evaporable"));
    /** Helmets that keep salt water out of your eyes (no blindness while swimming in it). */
    public static final TagKey<Item> PROTECTS_EYES = TagKey.create(Registries.ITEM, SaltySea.id("protects_eyes"));
    /** {@code c:salt_water}: the common tag desalination recipes take. */
    public static final TagKey<Fluid> C_SALT_WATER = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "salt_water"));

    /** Items that salt outputs are picked from (one at random). */
    public static final TagKey<Item> SALT_OUTPUTS = TagKey.create(Registries.ITEM, SaltySea.id("salt_outputs"));
    /** Salt accepted by the curing recipe. */
    public static final TagKey<Item> CURING_SALT = TagKey.create(Registries.ITEM, SaltySea.id("curing_salt"));
    /** Food that can be salt-cured. */
    public static final TagKey<Item> CURABLE = TagKey.create(Registries.ITEM, SaltySea.id("curable"));
    /** Drink containers that must never be filled from salt water. */
    public static final TagKey<Item> NO_SALT_WATER = TagKey.create(Registries.ITEM, SaltySea.id("no_salt_water"));
}
