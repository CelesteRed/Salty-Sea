package com.celestered.saltysea.recipe;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.curing.Curing;
import com.celestered.saltysea.registry.SaltyContent;
import com.celestered.saltysea.registry.SaltyTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Shapeless: one curable food + one salt = that food, salt-cured. */
public class SaltCuringRecipe extends CustomRecipe {

    public SaltCuringRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (!SaltySeaConfig.CURING_ENABLED.get()) {
            return false;
        }
        ItemStack food = ItemStack.EMPTY;
        int salt = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (food.isEmpty() && Curing.isCurable(stack)) {
                food = stack;
            } else if (salt == 0 && stack.is(SaltyTags.CURING_SALT)) {
                salt = 1;
            } else {
                return false;
            }
        }
        return !food.isEmpty() && salt == 1;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (Curing.isCurable(stack)) {
                return Curing.cure(stack.copyWithCount(1));
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SaltyContent.SALT_CURING.get();
    }
}
