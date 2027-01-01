/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.util;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

/** Mines the blocks next to a mined one as well, in the plane that the player looks at. */
public final class PlaneMining {

    private PlaneMining() {}

    /**
     * @param size how many blocks further to each side
     * @param chargeCost what one of three mined blocks costs; without that much charge no further block is mined
     */
    public static void breakPlane(@Nonnull ServerPlayer player, @Nonnull BlockPos at, @Nonnull BlockState state,
                                  int size, int chargeCost) {
        HitResult hit = player.pick(player.getAttributeValue(ForgeMod.BLOCK_REACH.get()), 1F, false);
        if (size <= 0 || !(hit instanceof BlockHitResult blockHit) || hit.getType() == HitResult.Type.MISS) {
            return;
        }
        Direction.Axis axis = blockHit.getDirection().getAxis();
        int x = axis == Direction.Axis.X ? 0 : size;
        int z = axis == Direction.Axis.Z ? 0 : size;
        // Walls are mined from the feet of the player upwards
        int bottom = axis == Direction.Axis.Y ? 0 : -1;
        int top = axis == Direction.Axis.Y ? 0 : size * 2 - 1;
        float hardness = state.getDestroySpeed(player.level(), at);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-x, bottom, -z), at.offset(x, top, z))) {
            if (!pos.equals(at) && canBreak(player, pos, state, hardness)
                    && AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, chargeCost, true)
                    && player.gameMode.destroyBlock(pos.immutable())
                    && player.getRandom().nextInt(3) == 0) {
                AlignmentChargeHandler.INSTANCE.drainCharge(player, LogicalSide.SERVER, chargeCost, false);
            }
        }
    }

    private static boolean canBreak(@Nonnull ServerPlayer player, @Nonnull BlockPos pos,
                                    @Nonnull BlockState minedByPlayer, float hardness) {
        BlockState state = player.level().getBlockState(pos);
        float destroySpeed = state.getDestroySpeed(player.level(), pos);
        if (state.isAir() || destroySpeed < 0 || BlockUtils.isFluidBlock(state)) return false;
        return player.isCreative() || destroySpeed <= hardness && state.canHarvestBlock(player.level(), pos, player)
                && getHarvestLevel(state) <= getHarvestLevel(minedByPlayer);
    }

    private static int getHarvestLevel(@Nonnull BlockState state) {
        if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return 3;
        if (state.is(BlockTags.NEEDS_IRON_TOOL)) return 2;
        return state.is(BlockTags.NEEDS_STONE_TOOL) ? 1 : 0;
    }
}
