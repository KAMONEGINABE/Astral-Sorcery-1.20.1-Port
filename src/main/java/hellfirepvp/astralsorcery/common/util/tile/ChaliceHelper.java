package hellfirepvp.astralsorcery.common.util.tile;

import hellfirepvp.astralsorcery.common.block.tile.BlockFountain;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityChalice;
import hellfirepvp.astralsorcery.common.util.RaytraceAssist;
import hellfirepvp.astralsorcery.common.util.block.BlockDiscoverer;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Finds the chalices that can supply liquid to a block.
 */
public final class ChaliceHelper {

    private ChaliceHelper() {}

    /** The chalices around that nothing blocks the way to, except those that are powered or feed a fountain. */
    @Nonnull
    public static List<BlockPos> findNearbyChalices(@Nonnull Level level, @Nonnull BlockPos origin, int distance) {
        List<BlockPos> chalices = findVisibleBlocks(level, origin, distance, BlocksAS.CHALICE.get(), 1.5);
        chalices.removeIf(pos -> level.hasNeighborSignal(pos)
                || level.getBlockState(pos.below()).getBlock() instanceof BlockFountain);
        return chalices;
    }

    /**
     * Finds blocks around a chalice, or another block that liquid floats above of.
     *
     * @param targetHeight where the liquid enters or leaves the searched blocks
     */
    @Nonnull
    public static List<BlockPos> findVisibleBlocks(@Nonnull Level level, @Nonnull BlockPos origin, int distance,
                                                   @Nonnull Block search, double targetHeight) {
        Vector3 from = new Vector3(origin).add(0.5, 1.5, 0.5);
        List<BlockPos> found = BlockDiscoverer.searchForBlocksAround(level, origin, distance,
                (world, pos, state) -> state.is(search) && !pos.equals(origin));
        found.removeIf(pos -> !new RaytraceAssist(from, new Vector3(pos).add(0.5, targetHeight, 0.5)).isClear(level));
        return found;
    }

    /** The chalices that have enough of the fluid together, or none at all. */
    @Nonnull
    public static List<BlockPos> findNearbyChalicesCombined(@Nonnull Level level, @Nonnull BlockPos origin,
                                                            @Nonnull FluidStack expected, int distance) {
        List<BlockPos> supplying = new ArrayList<>(findNearbyChalices(level, origin, distance));
        supplying.removeIf(pos -> getAvailable(level, pos, expected) <= 0);
        return doChalicesContainCombined(level, supplying, expected) ? supplying : List.of();
    }

    public static boolean doChalicesContainCombined(@Nonnull Level level, @Nonnull Collection<BlockPos> chalices,
                                                    @Nonnull FluidStack expected) {
        return chalices.stream().mapToInt(pos -> getAvailable(level, pos, expected)).sum() >= expected.getAmount();
    }

    /** Takes the fluid out of the chalices. */
    public static void drainCombined(@Nonnull Level level, @Nonnull Collection<BlockPos> chalices,
                                     @Nonnull FluidStack fluid) {
        FluidStack left = fluid.copy();
        for (BlockPos pos : chalices) {
            if (left.isEmpty()) {
                return;
            }
            if (level.getBlockEntity(pos) instanceof BlockEntityChalice chalice) {
                left.shrink(chalice.getTank().drain(left, IFluidHandler.FluidAction.EXECUTE).getAmount());
            }
        }
    }

    private static int getAvailable(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull FluidStack expected) {
        return level.getBlockEntity(pos) instanceof BlockEntityChalice chalice
                ? chalice.getTank().drain(expected, IFluidHandler.FluidAction.SIMULATE).getAmount() : 0;
    }
}
