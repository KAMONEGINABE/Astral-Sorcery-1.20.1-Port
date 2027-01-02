package hellfirepvp.astralsorcery.common.block.marble;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Marble pillar that changes its shape (top cap, middle, bottom base) based on the pillars of the same kind
 * above and below. Waterloggable.
 */
public abstract class BlockPillar extends Block implements SimpleWaterloggedBlock {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final EnumProperty<PillarType> PILLAR_TYPE = EnumProperty.create("pillartype", PillarType.class);

    private final VoxelShape middleShape;
    private final VoxelShape topShape;
    private final VoxelShape bottomShape;

    /**
     * @param columnInset distance of the column from the block's sides
     * @param capInset    distance of the top and bottom plates from the block's sides
     * @param capHeight   thickness of those plates
     */
    protected BlockPillar(@Nonnull Properties properties, int columnInset, int capInset, int capHeight) {
        super(properties);
        int columnEnd = 16 - columnInset;
        int capEnd = 16 - capInset;
        this.middleShape = Block.box(columnInset, 0, columnInset, columnEnd, 16, columnEnd);
        this.topShape = Shapes.or(
                Block.box(columnInset, 0, columnInset, columnEnd, 16 - capHeight, columnEnd),
                Block.box(capInset, 16 - capHeight, capInset, capEnd, 16, capEnd));
        this.bottomShape = Shapes.or(
                Block.box(columnInset, capHeight, columnInset, columnEnd, 16, columnEnd),
                Block.box(capInset, 0, capInset, capEnd, capHeight, capEnd));
        registerDefaultState(stateDefinition.any()
                .setValue(PILLAR_TYPE, PillarType.MIDDLE)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PILLAR_TYPE, WATERLOGGED);
    }

    @Nonnull
    @Override
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        return switch (state.getValue(PILLAR_TYPE)) {
            case TOP    -> topShape;
            case BOTTOM -> bottomShape;
            default     -> middleShape;
        };
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(@Nonnull BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        FluidState fluid = ctx.getLevel().getFluidState(pos);
        return defaultBlockState()
                .setValue(PILLAR_TYPE, getPillarType(ctx.getLevel(), pos))
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Nonnull
    @Override
    public BlockState updateShape(@Nonnull BlockState state, @Nonnull Direction direction,
                                  @Nonnull BlockState neighborState, @Nonnull LevelAccessor level,
                                  @Nonnull BlockPos pos, @Nonnull BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (direction == Direction.UP || direction == Direction.DOWN) {
            return state.setValue(PILLAR_TYPE, getPillarType(level, pos));
        }
        return state;
    }

    /** Mobs walk around pillars, although they don't fill their block. */
    @Nullable
    @Override
    public BlockPathTypes getBlockPathType(@Nonnull BlockState state, @Nonnull BlockGetter level,
                                           @Nonnull BlockPos pos, @Nullable Mob mob) {
        return BlockPathTypes.BLOCKED;
    }

    @Nonnull
    @Override
    public FluidState getFluidState(@Nonnull BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : Fluids.EMPTY.defaultFluidState();
    }

    private PillarType getPillarType(BlockGetter level, BlockPos pos) {
        boolean hasUp   = level.getBlockState(pos.above()).is(this);
        boolean hasDown = level.getBlockState(pos.below()).is(this);
        if (hasUp && hasDown) return PillarType.MIDDLE;
        if (hasUp)            return PillarType.BOTTOM;
        if (hasDown)          return PillarType.TOP;
        return PillarType.MIDDLE;
    }

    public enum PillarType implements StringRepresentable {
        TOP, MIDDLE, BOTTOM;

        @Nonnull
        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
