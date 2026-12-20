package com.celestered.saltysea.curing;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.registry.SaltyContent;
import com.celestered.saltysea.registry.SaltyTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** Salt-cured food: same nutrition, less saturation, spoils slower (with Spoiled). */
public final class Curing {
    private Curing() {}

    public static boolean isCured(ItemStack stack) {
        return stack.has(SaltyContent.SALT_CURED.get());
    }

    public static boolean isCurable(ItemStack stack) {
        return stack.is(SaltyTags.CURABLE) && stack.has(DataComponents.FOOD) && !isCured(stack);
    }

    /** Marks the stack as cured and lowers its saturation. Returns the same stack. */
    public static ItemStack cure(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            float multiplier = SaltySeaConfig.CURING_SATURATION_MULTIPLIER.get().floatValue();
            stack.set(DataComponents.FOOD, new FoodProperties(food.nutrition(), food.saturation() * multiplier,
                    food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects()));
        }
        stack.set(SaltyContent.SALT_CURED.get(), Unit.INSTANCE);
        return stack;
    }
}
