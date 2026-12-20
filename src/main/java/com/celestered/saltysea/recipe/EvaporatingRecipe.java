package com.celestered.saltysea.recipe;

import com.celestered.saltysea.registry.SaltyContent;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Desalination ("evaporation") in a heated Create basin. It is a normal {@code create:mixing} recipe as far
 * as the mixer and JEI are concerned; it only swaps the {@code saltysea:salt} placeholder output for a
 * random salt item from another mod.
 */
public class EvaporatingRecipe extends MixingRecipe {

    public EvaporatingRecipe(ProcessingRecipeParams params) {
        super(params);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SaltyContent.EVAPORATING.get();
    }

    @Override
    public List<ItemStack> rollResults(List<ProcessingOutput> rollableResults, RandomSource random) {
        List<ItemStack> rolled = super.rollResults(rollableResults, random);
        List<ItemStack> out = new ArrayList<>(rolled.size());
        for (ItemStack stack : rolled) {
            if (SaltOutputs.isPlaceholder(stack)) {
                ItemStack salt = SaltOutputs.pick(random, stack.getCount());
                if (!salt.isEmpty()) {
                    out.add(salt);
                }
            } else {
                out.add(stack);
            }
        }
        return out;
    }

    // ---- heated vs superheated ----
    // Create's HEATED condition also passes on a superheated burner, and the basin takes whichever matching
    // recipe it finds first. A superheated basin must use the (faster) superheated recipe when one exists.

    private static final Map<RecipeManager, Boolean> SUPERHEATED_EXISTS = new WeakHashMap<>();

    /** True for a heated-only evaporation recipe that should step aside on a superheated burner. */
    public boolean yieldsToSuperheated(Level level) {
        if (getRequiredHeat() != HeatCondition.HEATED) {
            return false;
        }
        RecipeManager manager = level.getRecipeManager();
        synchronized (SUPERHEATED_EXISTS) {
            return SUPERHEATED_EXISTS.computeIfAbsent(manager, m -> {
                for (RecipeHolder<?> holder : m.getAllRecipesFor(AllRecipeTypes.MIXING.getType())) {
                    if (holder.value() instanceof EvaporatingRecipe r && r.getRequiredHeat() == HeatCondition.SUPERHEATED) {
                        return true;
                    }
                }
                return false;
            });
        }
    }
}
