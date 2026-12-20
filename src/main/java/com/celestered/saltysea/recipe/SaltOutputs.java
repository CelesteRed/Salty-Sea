package com.celestered.saltysea.recipe;

import com.celestered.saltysea.SaltySea;
import com.celestered.saltysea.registry.SaltyContent;
import com.celestered.saltysea.registry.SaltyTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Picks the salt item that evaporation produces: a random item from {@code #saltysea:salt_outputs}. */
public final class SaltOutputs {
    private SaltOutputs() {}

    private static boolean warned;

    public static List<Item> candidates() {
        List<Item> out = new ArrayList<>();
        BuiltInRegistries.ITEM.getTag(SaltyTags.SALT_OUTPUTS).ifPresent((HolderSet.Named<Item> set) -> {
            for (Holder<Item> holder : set) {
                Item item = holder.value();
                if (item != SaltyContent.SALT.get() && !out.contains(item)) {
                    out.add(item);
                }
            }
        });
        return out;
    }

    /** A random salt stack of the given size, or empty (with a one-time warning) if no mod provides salt. */
    public static ItemStack pick(RandomSource random, int count) {
        List<Item> items = candidates();
        if (items.isEmpty()) {
            if (!warned) {
                warned = true;
                SaltySea.LOGGER.warn("No salt items found in #saltysea:salt_outputs (c:dusts/salt, c:salt). "
                        + "Evaporation still gives fresh water but no salt. Install a mod that adds salt, e.g. Create: Food or Expanded Delight.");
            }
            return ItemStack.EMPTY;
        }
        return new ItemStack(items.get(random.nextInt(items.size())), count);
    }

    public static boolean isPlaceholder(ItemStack stack) {
        return stack.is(SaltyContent.SALT.get());
    }
}
