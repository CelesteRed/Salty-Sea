package com.celestered.saltysea.player;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.compat.OriginsCompat;
import com.celestered.saltysea.registry.SaltyFluids;
import com.celestered.saltysea.registry.SaltyTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * What swimming in salt water does to players ({@code [swimming]} config): air runs out faster, the salt
 * burns your eyes (blindness unless the helmet is in {@code #saltysea:protects_eyes}), and optional damage
 * every second. Creative and spectator players, and Merlings unless {@code merlingsAffected}, are spared.
 */
public final class SaltSwimming {
    private SaltSwimming() {}

    public static final ResourceKey<DamageType> SALT_WATER_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, SaltySea.id("salt_water"));

    private static boolean affects(Player player) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        return SaltySeaConfig.SWIM_MERLINGS_AFFECTED.get() || !OriginsCompat.isMerling(player);
    }

    /**
     * NeoForge's breathing tick, after vanilla worked out the air lost this tick (Respiration included). Water
     * Breathing, conduits and anything that lets the player breathe set {@code canBreathe}, so they still work.
     * Runs on both sides so the client's air bar drains at the same speed as the server's.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void breathe(LivingBreatheEvent event) {
        if (event.canBreathe() || event.getConsumeAirAmount() <= 0 || !(event.getEntity() instanceof Player player)) {
            return;
        }
        double multiplier = SaltySeaConfig.SWIM_AIR_MULTIPLIER.get();
        if (multiplier <= 1.0D || player.getEyeInFluidType() != SaltyFluids.SALT_WATER_TYPE.get() || !affects(player)) {
            return;
        }
        double scaled = event.getConsumeAirAmount() * multiplier;
        int whole = (int) scaled;
        double fraction = scaled - whole;
        // A fractional multiplier (1.5) loses the extra point on a steady share of ticks.
        if (fraction > 0 && Math.floor((player.tickCount + 1) * fraction) > Math.floor(player.tickCount * fraction)) {
            whole++;
        }
        event.setConsumeAirAmount(whole);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 10 != 0) {
            return;
        }
        FluidType salt = SaltyFluids.SALT_WATER_TYPE.get();
        if (!player.isInFluidType(salt) || !affects(player)) {
            return;
        }
        if (SaltySeaConfig.SWIM_BLINDNESS.get() && player.isEyeInFluidType(salt)
                && !player.getItemBySlot(EquipmentSlot.HEAD).is(SaltyTags.PROTECTS_EYES)) {
            // Refreshed every half second, so it wears off a moment after surfacing. No particles.
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false, true));
        }
        double damage = SaltySeaConfig.SWIM_DAMAGE_PER_SECOND.get();
        if (damage > 0 && player.tickCount % 20 == 0) {
            player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(SALT_WATER_DAMAGE)), (float) damage);
        }
    }
}
