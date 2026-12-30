package com.celestered.saltysea;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Skips the compat mixins for mods that aren't installed. */
public class SaltySeaMixinPlugin implements IMixinConfigPlugin {
    private static final Map<String, String> REQUIRED_MOD = Map.ofEntries(
            Map.entry("compat.SpoilHelperMixin", "spoiled"),
            Map.entry("compat.BallastVentMixin", "create_submarine"),
            Map.entry("compat.DecompressionChamberMixin", "create_submarine"),
            Map.entry("compat.FlowingFluidsUtilsMixin", "flowing_fluids"),
            Map.entry("compat.BlueMapBlockStateMixin", "bluemap"),
            Map.entry("compat.TideWaterMixin", "tide"),
            Map.entry("compat.TideSaltwaterConditionMixin", "tide"),
            Map.entry("compat.TideFreshwaterConditionMixin", "tide"),
            Map.entry("compat.HybridAquaticWaterMixin", "hybrid_aquatic"),
            Map.entry("client.HybridAquaticParticleMixin", "hybrid_aquatic"),
            Map.entry("compat.AlexsMobsWaterMixin", "alexsmobs"),
            Map.entry("compat.AlexsCavesWaterMixin", "alexscaves"),
            Map.entry("client.AlexsCavesParticleMixin", "alexscaves"),
            Map.entry("compat.CrittersWaterMixin", "crittersandcompanions"),
            Map.entry("compat.ThirstHandlerMixin", "toughasnails"),
            Map.entry("compat.ThirstHooksMixin", "toughasnails"),
            Map.entry("client.ThirstOverlayMixin", "toughasnails"),
            Map.entry("client.SodiumLevelSliceMixin", "sodium"),
            Map.entry("client.SodiumColorProviderRegistryMixin", "sodium"));

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        for (Map.Entry<String, String> entry : REQUIRED_MOD.entrySet()) {
            if (mixinClassName.endsWith(entry.getKey())) {
                return LoadingModList.get().getModFileById(entry.getValue()) != null;
            }
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
