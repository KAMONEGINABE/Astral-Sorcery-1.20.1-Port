package hellfirepvp.astralsorcery.common.base;

import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.BlockSnapshot;

import javax.annotation.Nonnull;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

/** Something that grows into a tree, and how to let it do so. */
public enum TreeType {

    SAPLING(state -> state.getBlock() instanceof SaplingBlock) {
        @Override
        void grow(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                  @Nonnull RandomSource random) {
            ((SaplingBlock) state.getBlock()).advanceTree(level, pos, state.setValue(SaplingBlock.STAGE, 1), random);
        }
    },
    AZALEA(state -> state.getBlock() instanceof AzaleaBlock) {
        @Override
        void grow(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                  @Nonnull RandomSource random) {
            ((AzaleaBlock) state.getBlock()).performBonemeal(level, random, pos, state);
        }
    };

    private final Predicate<BlockState> test;

    TreeType(@Nonnull Predicate<BlockState> test) {
        this.test = test;
    }

    abstract void grow(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                       @Nonnull RandomSource random);

    public boolean matches(@Nonnull BlockState state) {
        return test.test(state);
    }

    /**
     * Lets the tree grow without telling anyone about the blocks that changed.
     *
     * @return what was at the positions that changed before
     */
    @Nonnull
    public Map<BlockPos, BlockState> growSilently(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                                  @Nonnull RandomSource random) {
        BlockState state = level.getBlockState(pos);
        Map<BlockPos, BlockState> replaced = new LinkedHashMap<>();
        for (BlockSnapshot snapshot : TileUtils.captureBlockChanges(level, () -> grow(level, pos, state, random))) {
            replaced.putIfAbsent(snapshot.getPos().immutable(), snapshot.getReplacedBlock());
        }
        replaced.entrySet().removeIf(entry -> level.getBlockState(entry.getKey()) == entry.getValue());
        return replaced;
    }

    public static boolean isPartOfTree(@Nonnull BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.MANGROVE_ROOTS)
                || state.getBlock() instanceof VineBlock;
    }
}
