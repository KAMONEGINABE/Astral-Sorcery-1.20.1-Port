package hellfirepvp.astralsorcery.common.block.base;

import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeTile;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Base class for Astral Sorcery blocks that have a block entity.
 * Implements the 1.20 {@link EntityBlock} interface and provides
 * standard ticker wiring for tickable block entities.
 *
 * <p>1.16 -> 1.20 changes:
 * Blocks with TileEntities now implement EntityBlock interface (not hasTileEntity override).
 * ITickableTileEntity is gone - ticking is handled via BlockEntityTicker returned from getTicker().
 * The block must override newBlockEntity() to create the BE instance.
 * createTicker() must provide the static tick function.</p>
 */
public abstract class BlockEntityBlock extends BlockAS implements EntityBlock {

    protected BlockEntityBlock(@Nonnull Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public abstract BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state);

    @Override
    public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                            @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (stack.getItem() instanceof CrystalAttributeItem item
                && level.getBlockEntity(pos) instanceof CrystalAttributeTile tile) {
            tile.setAttributes(item.getAttributes(stack));
        }
    }

    @Nonnull
    @Override
    public ItemStack getCloneItemStack(@Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (stack.getItem() instanceof CrystalAttributeItem item
                && level.getBlockEntity(pos) instanceof CrystalAttributeTile tile) {
            item.setAttributes(stack, tile.getAttributes());
        }
        return stack;
    }

    /**
     * Standard ticker helper — call from your block's {@code getTicker()} to wire
     * a tickable block entity. Returns null if the BE type doesn't match (safe for
     * mismatched type checks).
     *
     * <p>Example usage in subclass:
     * <pre>{@code
     * @Nullable @Override
     * public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
     *     return createTicker(type, MY_BE_TYPE.get());
     * }
     * }</pre>
     * </p>
     */
    @Nullable
    protected <T extends BlockEntity> BlockEntityTicker<T> createTicker(
            @Nonnull BlockEntityType<T> givenType,
            @Nonnull BlockEntityType<? extends BlockEntityTick> expectedType) {
        return createTickerHelper(givenType, expectedType, BlockEntityTick::tickStatic);
    }

    /**
     * Type-safe ticker creation helper. Borrowed from BaseEntityBlock pattern.
     */
    @SuppressWarnings("unchecked")
    @Nullable
    protected static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> createTickerHelper(
            @Nonnull BlockEntityType<A> givenType,
            @Nonnull BlockEntityType<E> expectedType,
            @Nonnull BlockEntityTicker<? super E> ticker) {
        return expectedType == givenType ? (BlockEntityTicker<A>) ticker : null;
    }

    /** Mobs don't walk through or onto machines. */
    @Override
    public boolean isPathfindable(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                                  @Nonnull PathComputationType type) {
        return false;
    }
}
