package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.block.base.BlockEntityBlock;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;

/** Crystals that grow on top of a block, each a bit off the middle. */
public abstract class BlockCrystalCluster extends BlockEntityBlock {

    protected BlockCrystalCluster(@Nonnull MapColor color, int light) {
        super(Properties.of()
                .mapColor(color)
                .strength(3.0F, 3.0F)
                .sound(SoundType.GLASS)
                .lightLevel(state -> light)
                .noOcclusion()
                .dynamicShape()
                .offsetType(OffsetType.XZ)
                .requiresCorrectToolForDrops());
    }

    @Nonnull
    protected abstract VoxelShape getShape(@Nonnull BlockState state);

    /** The effect of this breaking. */
    @Nonnull
    protected abstract PktPlayEffect createBreakEffect(@Nonnull BlockState state, @Nonnull BlockPos pos);

    @Nonnull
    @Override
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                               @Nonnull CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return getShape(state).move(offset.x, offset.y, offset.z);
    }

    @Override
    public boolean canSurvive(@Nonnull BlockState state, @Nonnull LevelReader level, @Nonnull BlockPos pos) {
        return canSupportRigidBlock(level, pos.below());
    }

    @Nonnull
    @Override
    public BlockState updateShape(@Nonnull BlockState state, @Nonnull Direction side, @Nonnull BlockState neighbor,
                                  @Nonnull LevelAccessor level, @Nonnull BlockPos pos, @Nonnull BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void onRemove(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                         @Nonnull BlockState newState, boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
        if (!newState.is(this) && level instanceof ServerLevel serverLevel) {
            PacketChannel.sendToAllTracking(createBreakEffect(state, pos), serverLevel, pos);
        }
    }

    @Override
    public boolean isPathfindable(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                                  @Nonnull PathComputationType type) {
        return false;
    }
}
