package com.celestered.saltysea.fluid;

import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Salt waterlogging. Every block that can hold water (anything with {@code waterlogged}, plus kelp, seagrass,
 * bubble columns and other {@link LiquidBlockContainer}s, vanilla or modded) gets one more block state
 * property, {@code salty}. A block that holds water and is {@code salty=true} holds salt water: its fluid
 * state is salt water, so it renders, flows, drowns, fills buckets and breaks into salt water.
 *
 * <p>Blocks keep deciding for themselves whether they take water. Salt water is offered to them as water, and
 * the block that results is marked salty ({@link #onSetBlock}). Draining a block forgets the salt again.
 */
public final class SaltLogging {
    private SaltLogging() {}

    public static final BooleanProperty SALTY = new SaltyProperty("salty");

    /** Where salt water is being placed right now as if it were water (on this thread). */
    private static final ThreadLocal<BlockPos> PLACING_SALT = new ThreadLocal<>();

    /** Should this block get the {@code salty} property? Asked once per block, while its states are built. */
    public static boolean wantsProperty(Block block, Map<String, Property<?>> properties) {
        if (properties.containsKey(SALTY.getName()) || block instanceof LiquidBlock) {
            return false;
        }
        return properties.get(BlockStateProperties.WATERLOGGED.getName()) == BlockStateProperties.WATERLOGGED
                || block instanceof LiquidBlockContainer
                || block instanceof BubbleColumnBlock;
    }

    public static boolean canHoldSalt(BlockState state) {
        return ((SaltyStateAccess) state).saltysea$canHoldSalt();
    }

    public static boolean isSalty(BlockState state) {
        return ((SaltyStateAccess) state).saltysea$isSalty();
    }

    /** Holds fresh water, and could hold salt water instead. */
    public static boolean holdsFreshWater(BlockState state) {
        SaltyStateAccess access = (SaltyStateAccess) state;
        return access.saltysea$canHoldSalt() && !access.saltysea$isSalty() && SaltWater.isFresh(state.getFluidState().getType());
    }

    /** A waterlogged block, plant or bubble column holding salt water (not the salt water block itself). */
    public static boolean holdsSaltWater(BlockState state) {
        return isSalty(state) && SaltWater.isSalt(state.getFluidState());
    }

    public static BlockState salted(BlockState state) {
        return state.setValue(SALTY, true);
    }

    public static BlockState unsalted(BlockState state) {
        return state.setValue(SALTY, false);
    }

    /** The water a block is offered instead of salt water: source for source, flowing for flowing. */
    public static Fluid freshEquivalent(Fluid salt) {
        return salt == com.celestered.saltysea.registry.SaltyFluids.FLOWING_SALT_WATER.get() ? Fluids.FLOWING_WATER : Fluids.WATER;
    }

    public static FluidState freshEquivalent(FluidState salt) {
        boolean falling = salt.getValue(FlowingFluid.FALLING);
        return salt.isSource() ? Fluids.WATER.getSource(falling) : Fluids.FLOWING_WATER.getFlowing(salt.getAmount(), falling);
    }

    /** Runs a block's own "place water here" logic, and marks the block it ends up as salty. */
    public static boolean placeAsSalt(BlockPos pos, BooleanSupplier placeWater) {
        BlockPos previous = PLACING_SALT.get();
        PLACING_SALT.set(pos.immutable());
        try {
            return placeWater.getAsBoolean();
        } finally {
            PLACING_SALT.set(previous);
        }
    }

    /**
     * Every block change on the server ({@code Level.setBlock}, and {@code LevelChunk.setBlockState} for code that
     * writes to the chunk itself) passes through here, and so do the client's guesses for blocks the player places,
     * so salt water stays salt water whatever code changes the block:
     * <ul>
     *   <li>a block that no longer holds water forgets that it was salty;</li>
     *   <li>a block that holds water and takes the place of salt water (kelp growing, a stair turning, a
     *       plant placed into the sea, a salt bucket emptied into a slab) holds salt water;</li>
     *   <li>a waterloggable block placed into a salt water source is waterlogged with it, as it would be
     *       with water;</li>
     *   <li>plain water that takes the place of a salt-holding block (tall seagrass losing its top half, a
     *       bubble column ending) is salt water.</li>
     * </ul>
     */
    public static BlockState onSetBlock(Level level, BlockPos pos, BlockState state) {
        return couldTurnSalty(state) ? onSetBlock(level.getChunkAt(pos), pos, state) : state;
    }

    /** Nearly every block change stops here, without a chunk lookup. */
    private static boolean couldTurnSalty(BlockState state) {
        return canHoldSalt(state) || state.getBlock() == Blocks.WATER;
    }

    public static BlockState onSetBlock(LevelChunk chunk, BlockPos pos, BlockState state) {
        SaltyStateAccess access = (SaltyStateAccess) state;
        if (access.saltysea$canHoldSalt()) {
            FluidState fluid = state.getFluidState();
            if (access.saltysea$isSalty()) {
                return fluid.isEmpty() ? state.setValue(SALTY, false) : state;
            }
            if (SaltWater.isFresh(fluid.getType())) {
                BlockPos placing = PLACING_SALT.get();
                if ((placing != null && placing.equals(pos)) || SaltWater.isSalt(chunk.getBlockState(pos).getFluidState())) {
                    return state.setValue(SALTY, true);
                }
                return state;
            }
            if (fluid.isEmpty() && state.hasProperty(BlockStateProperties.WATERLOGGED) && !state.getValue(BlockStateProperties.WATERLOGGED)) {
                BlockState old = chunk.getBlockState(pos);
                if (SaltWater.isSaltBlock(old) && old.getFluidState().isSource()
                        && state.getBlock() instanceof LiquidBlockContainer container
                        && container.canPlaceLiquid(null, chunk.getLevel(), pos, state, Fluids.WATER)) {
                    return state.setValue(BlockStateProperties.WATERLOGGED, true).setValue(SALTY, true);
                }
            }
            return state;
        }
        if (state.getBlock() == Blocks.WATER) {
            BlockState old = chunk.getBlockState(pos);
            if (!(old.getBlock() instanceof LiquidBlock) && SaltWater.isSalt(old.getFluidState())) {
                return SaltWater.saltBlockFor(state);
            }
        }
        return state;
    }
}
