package com.celestered.saltysea.block;

import com.celestered.saltysea.SaltySeaConfig;
import com.celestered.saltysea.recipe.SaltOutputs;
import com.celestered.saltysea.registry.SaltyContent;
import com.celestered.saltysea.registry.SaltyTags;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

public class EvaporationPanBlockEntity extends BlockEntity {
    public static final int CAPACITY = 1000;
    private static final int WORK_INTERVAL = 20;

    private final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.getFluid().is(SaltyTags.EVAPORABLE)) {
        @Override
        protected void onContentsChanged() {
            changed();
        }
    };

    /** Salt waiting to be taken. Several slots because salt items from different mods don't stack together. */
    private final ItemStackHandler salt = new ItemStackHandler(4) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };

    /** Hoppers and chutes may only take salt out. */
    private final IItemHandler extractOnly = new IItemHandler() {
        @Override public int getSlots() { return salt.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return salt.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return salt.extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return salt.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };

    /** mB evaporated toward the next salt item. */
    private float evaporated;
    /** Fraction of a mB not yet taken from the tank. */
    private float partial;
    private int ticks;
    /** Last work rate in mB per second (0 = paused), for Jade. */
    private float lastRate;

    public EvaporationPanBlockEntity(BlockPos pos, BlockState state) {
        super(SaltyContent.EVAPORATION_PAN_BE.get(), pos, state);
    }

    public IFluidHandler fluidHandler() {
        return tank;
    }

    public IItemHandler itemHandler() {
        return extractOnly;
    }

    public FluidStack fluid() {
        return tank.getFluid();
    }

    public float lastRate() {
        return lastRate;
    }

    public boolean hasSalt() {
        for (int i = 0; i < salt.getSlots(); i++) {
            if (!salt.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    public int saltCount() {
        int n = 0;
        for (int i = 0; i < salt.getSlots(); i++) n += salt.getStackInSlot(i).getCount();
        return n;
    }

    public void giveSaltTo(Player player) {
        for (int i = 0; i < salt.getSlots(); i++) {
            ItemStack taken = salt.extractItem(i, 64, false);
            if (!taken.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, taken);
            }
        }
        level.playSound(null, worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < salt.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), salt.getStackInSlot(i));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EvaporationPanBlockEntity pan) {
        if (++pan.ticks % WORK_INTERVAL == 0) {
            pan.work(level, pos);
        }
    }

    private void work(Level level, BlockPos pos) {
        lastRate = 0;
        if (tank.isEmpty() || !hasRoomForSalt()) {
            return;
        }
        boolean heated = isHeated(level, pos.below());
        if (!heated) {
            if (!level.isDay()) return;
            if (SaltySeaConfig.PAN_RAIN_PAUSES.get() && level.isRainingAt(pos.above())) return;
            if (SaltySeaConfig.PAN_NEEDS_SKY.get() && !level.canSeeSky(pos.above())) return;
        }
        float temperature = level.getBiome(pos).value().getBaseTemperature();
        double scale = Mth.clamp(temperature / 0.8D, 0.25D, 2.0D);
        if (heated) {
            scale *= SaltySeaConfig.PAN_HEAT_MULTIPLIER.get();
        }
        double perTick = (double) CAPACITY / SaltySeaConfig.PAN_TICKS_PER_BUCKET.get() * scale;
        partial += (float) (perTick * WORK_INTERVAL);
        int amount = (int) partial;
        if (amount <= 0) {
            lastRate = (float) (perTick * 20);
            return;
        }
        partial -= amount;
        FluidStack drained = tank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        evaporated += drained.getAmount();
        lastRate = (float) (perTick * 20);

        int saltPerBucket = SaltySeaConfig.PAN_SALT_PER_BUCKET.get();
        if (saltPerBucket <= 0) {
            evaporated = 0;
            return;
        }
        float perSalt = (float) CAPACITY / saltPerBucket;
        while (evaporated >= perSalt) {
            evaporated -= perSalt;
            ItemStack made = SaltOutputs.pick(level.getRandom(), 1);
            if (!made.isEmpty()) {
                ItemHandlerHelper.insertItemStacked(salt, made, false);
            }
        }
    }

    private boolean hasRoomForSalt() {
        for (int i = 0; i < salt.getSlots(); i++) {
            ItemStack s = salt.getStackInSlot(i);
            if (s.isEmpty() || s.getCount() < s.getMaxStackSize()) return true;
        }
        return false;
    }

    /** Campfire, fire, magma, lava or a lit Create blaze burner directly below. */
    public static boolean isHeated(Level level, BlockPos below) {
        BlockState state = level.getBlockState(below);
        if (CampfireBlock.isLitCampfire(state) || state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK)
                || state.getFluidState().is(FluidTags.LAVA)) {
            return true;
        }
        try {
            return BlazeBurnerBlock.getHeatLevelOf(state).isAtLeast(BlazeBurnerBlock.HeatLevel.FADING);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(EvaporationPanBlock.FILL)) {
            return;
        }
        int amount = tank.getFluidAmount();
        int fill = amount <= 0 ? 0 : Mth.clamp((int) Math.ceil(amount / 250.0D), 1, 4);
        int count = saltCount();
        int saltLevel = count == 0 ? 0 : count < 8 ? 1 : count < 32 ? 2 : 3;
        if (state.getValue(EvaporationPanBlock.FILL) != fill || state.getValue(EvaporationPanBlock.SALT) != saltLevel) {
            level.setBlock(worldPosition, state.setValue(EvaporationPanBlock.FILL, fill).setValue(EvaporationPanBlock.SALT, saltLevel), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.put("Salt", salt.serializeNBT(registries));
        tag.putFloat("Evaporated", evaporated);
        tag.putFloat("Partial", partial);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        salt.deserializeNBT(registries, tag.getCompound("Salt"));
        evaporated = tag.getFloat("Evaporated");
        partial = tag.getFloat("Partial");
    }
}
