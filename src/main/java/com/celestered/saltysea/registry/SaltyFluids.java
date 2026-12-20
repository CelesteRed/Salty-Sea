package com.celestered.saltysea.registry;

import com.celestered.saltysea.fluid.SaltWaterFluid;
import com.celestered.saltysea.fluid.SaltWaterFluidType;
import com.celestered.saltysea.item.SaltWaterBucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** Salt water: fluid type, still and flowing fluid, its block and its bucket. */
public final class SaltyFluids {
    private SaltyFluids() {}

    public static final DeferredHolder<FluidType, SaltWaterFluidType> SALT_WATER_TYPE =
            SaltyRegistries.FLUID_TYPES.register("salt_water", SaltWaterFluidType::new);

    public static final DeferredHolder<net.minecraft.world.level.material.Fluid, FlowingFluid> SALT_WATER =
            SaltyRegistries.FLUIDS.register("salt_water", SaltWaterFluid.Source::new);

    public static final DeferredHolder<net.minecraft.world.level.material.Fluid, FlowingFluid> FLOWING_SALT_WATER =
            SaltyRegistries.FLUIDS.register("flowing_salt_water", SaltWaterFluid.Flowing::new);

    public static final DeferredBlock<LiquidBlock> SALT_WATER_BLOCK = SaltyRegistries.BLOCKS.register("salt_water",
            () -> new LiquidBlock(SALT_WATER.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.WATER)));

    public static final DeferredItem<SaltWaterBucketItem> SALT_WATER_BUCKET = SaltyRegistries.ITEMS.register("salt_water_bucket",
            () -> new SaltWaterBucketItem(SALT_WATER.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    static void init() {}
}
