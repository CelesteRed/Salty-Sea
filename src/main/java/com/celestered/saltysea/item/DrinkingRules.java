package com.celestered.saltysea.item;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.fluid.SaltWater;
import com.celestered.saltysea.registry.SaltyTags;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Salt water can't be drunk in any form. Glass bottles, Tough As Nails canteens and the like already refuse it
 * because they look for {@code #minecraft:water}; containers in {@code #saltysea:no_salt_water} that would take
 * any fluid are stopped here. Either way the player is told why.
 */
public final class DrinkingRules {
    private DrinkingRules() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        boolean bottle = stack.is(Items.GLASS_BOTTLE);
        if (!bottle && !stack.is(SaltyTags.NO_SALT_WATER)) {
            return;
        }
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (!aimsAtSaltWater(level, player)) {
            return;
        }
        if (!bottle) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
        if (!level.isClientSide() && SaltySeaConfig.DRINK_MESSAGE.get()) {
            player.displayClientMessage(Component.translatable("message.saltysea.undrinkable"), true);
        }
    }

    private static boolean aimsAtSaltWater(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        return hit.getType() == HitResult.Type.BLOCK && SaltWater.isSalt(level.getFluidState(hit.getBlockPos()));
    }
}
