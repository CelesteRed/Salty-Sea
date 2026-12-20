package com.celestered.saltysea.registry;

import com.celestered.saltysea.block.EvaporationPanBlock;
import com.celestered.saltysea.block.EvaporationPanBlockEntity;
import com.celestered.saltysea.item.SaltPlaceholderItem;
import com.celestered.saltysea.recipe.EvaporatingRecipe;
import com.celestered.saltysea.recipe.SaltCuringRecipe;
import com.celestered.saltysea.world.SalinateFeature;
import com.mojang.serialization.Codec;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** Blocks, items, recipes, worldgen and data types other than the fluid itself. */
public final class SaltyContent {
    private SaltyContent() {}

    // ---- Evaporation Pan ----
    public static final DeferredBlock<EvaporationPanBlock> EVAPORATION_PAN = SaltyRegistries.BLOCKS.register("evaporation_pan",
            () -> new EvaporationPanBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> EVAPORATION_PAN_ITEM =
            SaltyRegistries.ITEMS.registerSimpleBlockItem("evaporation_pan", EVAPORATION_PAN);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EvaporationPanBlockEntity>> EVAPORATION_PAN_BE =
            SaltyRegistries.BLOCK_ENTITIES.register("evaporation_pan",
                    () -> BlockEntityType.Builder.of(EvaporationPanBlockEntity::new, EVAPORATION_PAN.get()).build(null));

    // ---- Salt placeholder: only ever seen in JEI. Recipes swap it for a random salt item from another mod. ----
    public static final DeferredItem<SaltPlaceholderItem> SALT = SaltyRegistries.ITEMS.register("salt",
            () -> new SaltPlaceholderItem(new Item.Properties()));

    // ---- Recipes ----
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>, StandardProcessingRecipe.Serializer<EvaporatingRecipe>> EVAPORATING =
            SaltyRegistries.RECIPE_SERIALIZERS.register("evaporating", () -> new StandardProcessingRecipe.Serializer<>(EvaporatingRecipe::new));

    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SaltCuringRecipe>> SALT_CURING =
            SaltyRegistries.RECIPE_SERIALIZERS.register("salt_curing", () -> new SimpleCraftingRecipeSerializer<>(SaltCuringRecipe::new));

    // ---- Worldgen ----
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, SalinateFeature> SALINATE =
            SaltyRegistries.FEATURES.register("salinate", () -> new SalinateFeature(NoneFeatureConfiguration.CODEC));

    // ---- Data ----
    /** Marks a food stack as salt-cured. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> SALT_CURED =
            SaltyRegistries.DATA_COMPONENTS.registerComponentType("salt_cured",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Rule version a chunk was salted with (0 = never, -1 = reverted by /saltysea revert). */
    public static final Supplier<AttachmentType<Integer>> SALTED = SaltyRegistries.ATTACHMENTS.register("salted",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    static void init() {}

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, EVAPORATION_PAN_BE.get(), (be, side) -> be.fluidHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EVAPORATION_PAN_BE.get(), (be, side) -> be.itemHandler());
        // NeoForge only gives this to the plain BucketItem class; spouts, item drains and the pan need it.
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new FluidBucketWrapper(stack), SaltyFluids.SALT_WATER_BUCKET.get());
    }
}
