package com.celestered.saltysea.client;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.curing.Curing;
import com.celestered.saltysea.registry.SaltyContent;
import com.celestered.saltysea.registry.SaltyFluids;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.fluids.FluidStack;

@Mod(value = SaltySea.MODID, dist = Dist.CLIENT)
public final class SaltySeaClient {
    private static final int DEFAULT_WATER = 0x3F76E4;
    private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation FLOW = ResourceLocation.withDefaultNamespace("block/water_flow");
    private static final ResourceLocation OVERLAY = ResourceLocation.withDefaultNamespace("block/water_overlay");
    private static final ResourceLocation UNDERWATER = ResourceLocation.withDefaultNamespace("textures/misc/underwater.png");

    public SaltySeaClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SaltySeaClientConfig.SPEC);
        modBus.addListener(SaltySeaClient::registerExtensions);
        modBus.addListener(SaltySeaClient::clientSetup);
        modBus.addListener(SaltySeaClient::blockColors);
        modBus.addListener(SaltySeaClient::itemColors);
        NeoForge.EVENT_BUS.addListener(SaltySeaClient::tooltip);
    }

    /** The biome's plain water colour, without the salt blend {@code BiomeColorsMixin} adds. */
    private static int rawWaterColorAt(BlockAndTintGetter getter, BlockPos pos) {
        return getter == null || pos == null ? DEFAULT_WATER : getter.getBlockTint(pos, BiomeColors.WATER_COLOR_RESOLVER);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return STILL; }
            @Override public ResourceLocation getFlowingTexture() { return FLOW; }
            @Override public ResourceLocation getOverlayTexture() { return OVERLAY; }
            @Override public ResourceLocation getRenderOverlayTexture(Minecraft mc) { return UNDERWATER; }
            @Override public int getTintColor() { return 0xFF000000 | SaltySeaClientConfig.tint(DEFAULT_WATER); }
            @Override public int getTintColor(FluidStack stack) { return getTintColor(); }
            @Override public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
                if (getter == null || pos == null) {
                    return getTintColor();
                }
                // Already blended toward salt by how much salt water is around (SaltBlend), like fresh water.
                return 0xFF000000 | BiomeColors.getAverageWaterColor(getter, pos);
            }
        }, SaltyFluids.SALT_WATER_TYPE.get());
    }

    @SuppressWarnings("deprecation")
    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(SaltyFluids.SALT_WATER.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(SaltyFluids.FLOWING_SALT_WATER.get(), RenderType.translucent());
        });
    }

    private static void blockColors(RegisterColorHandlersEvent.Block event) {
        // The Evaporation Pan's brine surface.
        event.register((state, getter, pos, tintIndex) -> tintIndex == 0 ? SaltySeaClientConfig.tint(rawWaterColorAt(getter, pos)) : -1,
                SaltyContent.EVAPORATION_PAN.get());
    }

    private static void itemColors(RegisterColorHandlersEvent.Item event) {
        // Tints the fluid layer of the bucket model (neoforge:fluid_container); without it the bucket looks empty.
        event.register(new DynamicFluidContainerModel.Colors(), SaltyFluids.SALT_WATER_BUCKET.get());
    }

    private static void tooltip(ItemTooltipEvent event) {
        if (Curing.isCured(event.getItemStack())) {
            event.getToolTip().add(1, Component.translatable("tooltip.saltysea.salt_cured").withStyle(ChatFormatting.GOLD));
        }
    }
}
