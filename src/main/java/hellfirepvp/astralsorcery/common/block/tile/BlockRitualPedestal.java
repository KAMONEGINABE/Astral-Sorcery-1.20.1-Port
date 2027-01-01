package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.block.base.BlockEntityBlock;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Ritual Pedestal — holds an attuned crystal to produce constellation effects.
 * The active effect depends on the crystal's attuned constellation.
 *
 * <p>1.16 -> 1.20 changes: Same as other tile blocks.</p>
 */
public class BlockRitualPedestal extends BlockEntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 2, 16),
            Block.box(6, 2, 6, 10, 10, 10),
            Block.box(2, 10, 2, 14, 12, 14),
            Block.box(1, 2, 6, 5, 6, 10), Block.box(11, 2, 6, 15, 6, 10),
            Block.box(6, 2, 1, 10, 6, 5), Block.box(6, 2, 11, 10, 6, 15),
            Block.box(1, 2, 1, 5, 8, 5), Block.box(11, 2, 1, 15, 8, 5),
            Block.box(1, 2, 11, 5, 8, 15), Block.box(11, 2, 11, 15, 8, 15),
            Block.box(3, 12, 3, 5, 14, 5), Block.box(11, 12, 3, 13, 14, 5),
            Block.box(3, 12, 11, 5, 14, 13), Block.box(11, 12, 11, 13, 14, 13));

    public BlockRitualPedestal() {
        super(Properties.of()
                .mapColor(MapColor.QUARTZ)
                .strength(3.0F, 15.0F)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops()
                .noOcclusion());
    }

    @Nonnull
    @Override
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        return SHAPE;
    }

    @Nonnull
    @Override
    public InteractionResult use(@Nonnull BlockState state, @Nonnull Level level,
                                 @Nonnull BlockPos pos, @Nonnull Player player,
                                 @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof BlockEntityRitualPedestal pedestal)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            ItemStack crystal = pedestal.tryPlaceCrystal(ItemStack.EMPTY);
            if (held.isEmpty()) {
                player.setItemInHand(hand, crystal);
            } else {
                player.getInventory().placeItemBackInInventory(crystal);
            }
        } else {
            player.setItemInHand(hand, pedestal.tryPlaceCrystal(held));
        }
        return InteractionResult.CONSUME;
    }

    /** The crystal falls off when something is placed on the pedestal. */
    @Override
    public void neighborChanged(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                @Nonnull Block block, @Nonnull BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (!level.isClientSide() && level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)
                && level.getBlockEntity(pos) instanceof BlockEntityRitualPedestal pedestal) {
            ItemUtils.dropItem(level, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                    pedestal.tryPlaceCrystal(ItemStack.EMPTY));
        }
    }

    @Override
    public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                            @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player && level.getBlockEntity(pos) instanceof BlockEntityRitualPedestal pedestal) {
            pedestal.setOwner(placer.getUUID());
        }
    }

    @Override
    public boolean isPathfindable(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                                  @Nonnull PathComputationType type) {
        return false;
    }

    @Override
    public void onRemove(@Nonnull BlockState state, @Nonnull Level level,
                         @Nonnull BlockPos pos, @Nonnull BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof BlockEntityRitualPedestal pedestal) {
                ItemStack crystal = pedestal.getCurrentCrystal();
                if (!crystal.isEmpty()) {
                    Block.popResource(level, pos, crystal);
                }
            }
        }
        if (state.hasBlockEntity() && !state.is(newState.getBlock())) {
            level.removeBlockEntity(pos);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new BlockEntityRitualPedestal(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level,
                                                                   @Nonnull BlockState state,
                                                                   @Nonnull BlockEntityType<T> type) {
        return createTicker(type, BlockEntityTypesAS.RITUAL_PEDESTAL.get());
    }
}
