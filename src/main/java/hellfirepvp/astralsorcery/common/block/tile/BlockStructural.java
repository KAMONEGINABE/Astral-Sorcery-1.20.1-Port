package hellfirepvp.astralsorcery.common.block.tile;

import hellfirepvp.astralsorcery.common.block.base.BlockAS;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.client.extensions.common.IClientBlockExtensions;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** The invisible rest of a block that is larger than one block, as the upper half of a telescope. */
public class BlockStructural extends BlockAS {

    public static final EnumProperty<BlockType> BLOCK_TYPE = EnumProperty.create("blocktype", BlockType.class);

    private static final VoxelShape SHAPE_TELESCOPE = Block.box(1, -16, 1, 15, 16, 15);

    public BlockStructural() {
        super(Properties.of()
                .mapColor(MapColor.NONE)
                .strength(0F)
                .sound(SoundType.GLASS)
                .pushReaction(PushReaction.BLOCK)
                .noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(BLOCK_TYPE, BlockType.TELESCOPE));
    }

    @Override
    protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BLOCK_TYPE);
    }

    @Nonnull
    @Override
    public RenderShape getRenderShape(@Nonnull BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nonnull
    @Override
    public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos,
                               @Nonnull CollisionContext context) {
        return switch (state.getValue(BLOCK_TYPE)) {
            case TELESCOPE -> SHAPE_TELESCOPE;
            default -> Shapes.block();
        };
    }

    @Override
    public void neighborChanged(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                @Nonnull Block block, @Nonnull BlockPos fromPos, boolean isMoving) {
        if (state.getValue(BLOCK_TYPE) == BlockType.TELESCOPE && level.isEmptyBlock(pos.below())) {
            level.removeBlock(pos, isMoving);
        }
    }

    @Nonnull
    @Override
    public InteractionResult use(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
                                 @Nonnull Player player, @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
        return state.getValue(BLOCK_TYPE) == BlockType.TELESCOPE ? BlockTelescope.openScreen(level, pos.below())
                : InteractionResult.PASS;
    }

    /** Breaking a part of a block drops the whole of it. */
    @Nonnull
    @Override
    public List<ItemStack> getDrops(@Nonnull BlockState state, @Nonnull LootParams.Builder builder) {
        return state.getValue(BLOCK_TYPE) == BlockType.TELESCOPE
                ? BlocksAS.TELESCOPE.get().defaultBlockState().getDrops(builder) : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos,
                                       Player player) {
        return state.getValue(BLOCK_TYPE) == BlockType.TELESCOPE ? new ItemStack(BlocksAS.TELESCOPE.get())
                : ItemStack.EMPTY;
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return state.getValue(BLOCK_TYPE) == BlockType.TELESCOPE ? SoundType.WOOD : getSoundType(state);
    }

    @Override
    public void initializeClient(@Nonnull Consumer<IClientBlockExtensions> consumer) {
        consumer.accept(new IClientBlockExtensions() {
            @Override
            public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
                if (state.getValue(BLOCK_TYPE) == BlockType.TELESCOPE) {
                    manager.destroy(pos.below(), BlocksAS.TELESCOPE.get().defaultBlockState());
                }
                return true;
            }
        });
    }

    public enum BlockType implements StringRepresentable {
        DUMMY,
        TELESCOPE;

        @Nonnull
        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
