package com.celestered.saltysea.compat.jade;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.block.EvaporationPanBlock;
import com.celestered.saltysea.block.EvaporationPanBlockEntity;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade: shows whether an Evaporation Pan is working and how fast. (Jade shows its tank and salt by itself.) */
@WailaPlugin
public class SaltyJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = SaltySea.id("evaporation_pan");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PanProvider.INSTANCE, EvaporationPanBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PanProvider.INSTANCE, EvaporationPanBlock.class);
    }

    enum PanProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof EvaporationPanBlockEntity pan) {
                data.putFloat("SaltySeaRate", pan.lastRate());
                data.putBoolean("SaltySeaHasFluid", !pan.fluid().isEmpty());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("SaltySeaRate") || !data.getBoolean("SaltySeaHasFluid")) {
                return;
            }
            float rate = data.getFloat("SaltySeaRate");
            if (rate > 0) {
                tooltip.add(Component.translatable("jade.saltysea.pan_rate", String.format(Locale.ROOT, "%.2f", rate)));
            } else {
                tooltip.add(Component.translatable("jade.saltysea.pan_paused").withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
