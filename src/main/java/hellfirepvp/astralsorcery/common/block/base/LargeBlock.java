package hellfirepvp.astralsorcery.common.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nonnull;

/** A block that is larger than one block, and needs the space around it when it is placed. */
public interface LargeBlock {

    /** The blocks that have to be free, relative to this one. */
    @Nonnull
    BoundingBox getBlockSpace();

    default boolean canPlaceAt(@Nonnull BlockPlaceContext context) {
        BoundingBox space = getBlockSpace().moved(context.getClickedPos().getX(), context.getClickedPos().getY(),
                context.getClickedPos().getZ());
        return BlockPos.betweenClosedStream(space).allMatch(pos -> {
            BlockState state = context.getLevel().getBlockState(pos);
            return state.isAir() || state.canBeReplaced(BlockPlaceContext.at(context, pos, Direction.DOWN));
        });
    }
}
