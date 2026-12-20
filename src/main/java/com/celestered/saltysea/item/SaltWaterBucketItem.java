package com.celestered.saltysea.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;

public class SaltWaterBucketItem extends BucketItem {
    public SaltWaterBucketItem(Fluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.saltysea.salt_water_bucket.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
