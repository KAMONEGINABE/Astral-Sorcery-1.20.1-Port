package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.client.effect.RefractionTableEffects;
import hellfirepvp.astralsorcery.client.screen.ClientScreenHandler;
import hellfirepvp.astralsorcery.common.block.base.BlockEntityBlock;
import hellfirepvp.astralsorcery.common.block.base.LargeBlock;
import hellfirepvp.astralsorcery.common.item.ItemParchment;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRefractionTable;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Refraction table — applies constellation-based engravings to items via infused glass.
 * Player interaction inserts/removes glass and input items; right-click opens the GUI.
 *
 * <p>1.16 → 1.20: ContainerBlock → BlockEntityBlock,
 * onBlockActivated → use, ActionResultType → InteractionResult,
 * onReplaced → onRemove, player.setHeldItem → player.setItemInHand.</p>
 */
public class BlockRefractionTable extends BlockEntityBlock implements LargeBlock {

    private static final VoxelShape SHAPE = Block.box(-6, 0, -4, 22, 24, 20);
    private static final BoundingBox SPACE = new BoundingBox(-1, 0, -1, 1, 1, 1);

    public BlockRefractionTable() {
        super(Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.0F, 6.0F)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .requiresCorrectToolForDrops());
    }

    @Nonnull
    @Override
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level,
                               @Nonnull BlockPos pos, @Nonnull CollisionContext ctx) {
        return SHAPE;
    }

    @Nonnull
    @Override
    public BoundingBox getBlockSpace() {
        return SPACE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(@Nonnull BlockPlaceContext context) {
        return canPlaceAt(context) ? defaultBlockState() : null;
    }

    @Override
    public boolean isPathfindable(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                                  @Nonnull PathComputationType type) {
        return false;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void animateTick(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                            @Nonnull RandomSource random) {
        RefractionTableEffects.playAmbient(pos, random);
    }

    @Nonnull
    @Override
    public InteractionResult use(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                 @Nonnull Player player, @Nonnull InteractionHand hand,
                                 @Nonnull BlockHitResult hit) {
        BlockEntityRefractionTable table = TileUtils.getTileAt(level, pos, BlockEntityRefractionTable.class, true);
        if (table == null) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        boolean server = !level.isClientSide();

        if (player.isShiftKeyDown()) {
            if (server) {
                takeOut(level, player, table);
            }
        } else if (held.getItem() instanceof ItemParchment && table.canAddParchment()) {
            if (server) {
                int leftover = table.addParchment(held.getCount());
                if (!player.isCreative()) {
                    held.setCount(leftover);
                }
            }
        } else if (BlockEntityRefractionTable.isValidGlassStack(held) && table.getGlassStack().isEmpty()) {
            if (server) {
                table.setGlassStack(takeOne(player, held));
            }
        } else if (!held.isEmpty() && table.getInputStack().isEmpty()) {
            if (server) {
                table.setInputStack(takeOne(player, held));
            }
        } else if (!server) {
            openRefractionScreen(table);
        }
        return InteractionResult.SUCCESS;
    }

    /** Gives back the item or the parchment first, and then the glass. */
    private static void takeOut(@Nonnull Level level, @Nonnull Player player,
                                @Nonnull BlockEntityRefractionTable table) {
        ItemStack taken = table.getInputStack().isEmpty()
                ? table.setGlassStack(ItemStack.EMPTY) : table.setInputStack(ItemStack.EMPTY);
        ItemStack remaining = ItemUtils.dropItemToPlayer(player, taken);
        if (!remaining.isEmpty()) {
            ItemUtils.dropItemNaturally(level, player.getX(), player.getY(), player.getZ(), remaining);
        }
    }

    @Nonnull
    private static ItemStack takeOne(@Nonnull Player player, @Nonnull ItemStack held) {
        ItemStack one = held.copyWithCount(1);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        return one;
    }

    @OnlyIn(Dist.CLIENT)
    private static void openRefractionScreen(@Nonnull BlockEntityRefractionTable te) {
        ClientScreenHandler.openRefractionTableScreen(te);
    }

    @Override
    public void onRemove(@Nonnull BlockState state, @Nonnull Level level,
                         @Nonnull BlockPos pos, @Nonnull BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntityRefractionTable te = TileUtils.getTileAt(level, pos,
                    BlockEntityRefractionTable.class, true);
            if (te != null && !level.isClientSide()) {
                te.dropContents();
            }
        }
        if (state.hasBlockEntity() && !state.is(newState.getBlock())) {
            level.removeBlockEntity(pos);
        }
    }

    @Nonnull
    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new BlockEntityRefractionTable(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level,
                                                                   @Nonnull BlockState state,
                                                                   @Nonnull BlockEntityType<T> type) {
        return createTicker(type, BlockEntityTypesAS.REFRACTION_TABLE.get());
    }
}
