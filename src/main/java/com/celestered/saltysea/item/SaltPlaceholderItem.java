package com.celestered.saltysea.item;

import com.celestered.saltysea.recipe.SaltOutputs;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Stand-in for "some salt item" in recipe outputs and JEI. Salty Sea has no salt item of its own: recipes
 * swap this for a random item from {@code #saltysea:salt_outputs}. If one ever lands in an inventory
 * (creative menu, commands), it turns into a real salt item the next tick.
 */
public class SaltPlaceholderItem extends Item {
    public SaltPlaceholderItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return;
        }
        ItemStack salt = SaltOutputs.pick(level.getRandom(), stack.getCount());
        if (!salt.isEmpty()) {
            player.getInventory().setItem(slot, salt);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.saltysea.salt.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
