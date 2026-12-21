package com.celestered.saltysea;

import com.celestered.saltysea.command.SaltySeaCommand;
import com.celestered.saltysea.compat.CreateCompat;
import com.celestered.saltysea.compat.ToughAsNailsCompat;
import com.celestered.saltysea.compat.deepseas.DeepSeasCompat;
import com.celestered.saltysea.fluid.SaltFluidRules;
import com.celestered.saltysea.item.DrinkingRules;
import com.celestered.saltysea.registry.SaltyContent;
import com.celestered.saltysea.registry.SaltyFluids;
import com.celestered.saltysea.registry.SaltyRegistries;
import com.celestered.saltysea.world.ChunkJobs;
import com.celestered.saltysea.world.ChunkSalter;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

@Mod(SaltySea.MODID)
public final class SaltySea {
    public static final String MODID = "saltysea";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SaltySea(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, SaltySeaConfig.SPEC);
        SaltyRegistries.register(modBus);

        modBus.addListener(SaltySea::onConfigLoad);
        modBus.addListener(SaltySea::onConfigReload);
        modBus.addListener(SaltySea::commonSetup);
        modBus.addListener(SaltySea::creativeTabs);
        modBus.addListener(SaltyContent::registerCapabilities);

        NeoForge.EVENT_BUS.register(ChunkSalter.class);
        NeoForge.EVENT_BUS.register(ChunkJobs.class);
        NeoForge.EVENT_BUS.addListener(SaltySeaCommand::register);
        NeoForge.EVENT_BUS.register(DrinkingRules.class);
        NeoForge.EVENT_BUS.register(com.celestered.saltysea.player.SaltSwimming.class);
        NeoForge.EVENT_BUS.register(CreateCompat.class);
        if (ModList.get().isLoaded("toughasnails")) {
            NeoForge.EVENT_BUS.register(ToughAsNailsCompat.class);
        }
        if (ModList.get().isLoaded("create_submarine")) {
            DeepSeasCompat.init(modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void onConfigLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SaltySeaConfig.SPEC) {
            SaltySeaConfig.rebuildCaches();
        }
    }

    private static void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SaltySeaConfig.SPEC) {
            SaltySeaConfig.rebuildCaches();
        }
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SaltFluidRules::register);
        event.enqueueWork(() -> {
            int blocks = 0, states = 0, total = 0;
            for (net.minecraft.world.level.block.Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
                int n = block.getStateDefinition().getPossibleStates().size();
                total += n;
                if (block.getStateDefinition().getProperties().contains(com.celestered.saltysea.fluid.SaltLogging.SALTY)) {
                    blocks++;
                    states += n / 2;
                }
            }
            LOGGER.info("Salty Sea: {} blocks can hold salt water ({} extra block states, {} block states in total)", blocks, states, total);
        });
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SaltyFluids.SALT_WATER_BUCKET.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SaltyContent.EVAPORATION_PAN_ITEM.get());
        }
    }
}
