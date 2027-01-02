package hellfirepvp.astralsorcery.common.block.tile.fountain;

import hellfirepvp.astralsorcery.common.block.marble.BlockMarble;
import hellfirepvp.astralsorcery.common.block.tile.BlockFountain;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/** Hangs below an evershifting fountain and decides what it does. */
public abstract class BlockFountainPrime extends Block {

    protected BlockFountainPrime() {
        super(BlockMarble.defaultProperties().noOcclusion());
    }

    @Nonnull
    public abstract FountainEffect<?> getEffect();

    @Nonnull
    @Override
    public BlockState updateShape(@Nonnull BlockState state, @Nonnull Direction facing,
                                  @Nonnull BlockState facingState, @Nonnull LevelAccessor level,
                                  @Nonnull BlockPos pos, @Nonnull BlockPos facingPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean canSurvive(@Nonnull BlockState state, @Nonnull LevelReader level, @Nonnull BlockPos pos) {
        return level.getBlockState(pos.above()).getBlock() instanceof BlockFountain;
    }
}
