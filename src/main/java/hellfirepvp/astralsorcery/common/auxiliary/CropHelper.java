package hellfirepvp.astralsorcery.common.auxiliary;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/** Lets plants grow magically. */
public final class CropHelper {

    private static final int MAX_STACKED_HEIGHT = 3;

    private CropHelper() {}

    /** Whether there is a plant that {@link #tryGrow} can work on. Grass and flowers don't count. */
    public static boolean isGrowable(@Nonnull Level level, @Nonnull BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof SugarCaneBlock || block instanceof CactusBlock) {
            return !level.getBlockState(pos.below()).is(block);
        }
        return block instanceof NetherWartBlock || block instanceof BonemealableBlock
                && !(block instanceof GrassBlock || block instanceof TallGrassBlock || block instanceof DoublePlantBlock);
    }

    /** Lets a plant take one step to its next stage. Depending on the plant, that may not always work. */
    public static boolean tryGrow(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        if (!isGrowable(level, pos)) return false;
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        RandomSource random = level.random;

        if (block instanceof CropBlock crop) {
            return !crop.isMaxAge(state)
                    && level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_ALL);
        }
        if (block instanceof SugarCaneBlock || block instanceof CactusBlock) {
            return tryGrowTaller(level, pos, block);
        }
        if (block instanceof NetherWartBlock) {
            int age = state.getValue(NetherWartBlock.AGE);
            return age < NetherWartBlock.MAX_AGE && random.nextBoolean()
                    && level.setBlock(pos, state.setValue(NetherWartBlock.AGE, age + 1), Block.UPDATE_ALL);
        }
        if (block instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, pos, state, false)) {
            if (plant.isBonemealSuccess(level, random, pos, state) || random.nextInt(20) == 0) {
                plant.performBonemeal(level, random, pos, state);
            }
            return true;
        }
        if (block instanceof StemBlock) {
            state.randomTick(level, pos, random);
            return true;
        }
        return false;
    }

    private static boolean tryGrowTaller(@Nonnull ServerLevel level, @Nonnull BlockPos base, @Nonnull Block block) {
        for (int height = 1; height < MAX_STACKED_HEIGHT; height++) {
            BlockPos pos = base.above(height);
            if (level.isEmptyBlock(pos)) {
                return level.random.nextBoolean() && level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
            }
            if (!level.getBlockState(pos).is(block)) return false;
        }
        return false;
    }
}
