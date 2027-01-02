package hellfirepvp.astralsorcery.common.item.tool;

import hellfirepvp.astralsorcery.common.event.EventFlags;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Supplier;

/** Lets a tool break many blocks at once. */
final class ChainMining {

    private static final double EFFECT_RANGE = 32.0;

    private ChainMining() {}

    /**
     * Breaks the blocks with the tool of the player, as if they had broken each of them.
     *
     * @param search finds the blocks. Not called while blocks are broken this way already
     * @return true if there were any blocks and the player didn't turn such abilities off
     */
    static boolean breakAll(@Nonnull ServerPlayer player, @Nonnull Supplier<List<BlockPos>> search) {
        if (EventFlags.CHAIN_MINING.isSet()
                || !ResearchHelper.getProgress(player, LogicalSide.SERVER).doPerkAbilities()) {
            return false;
        }
        List<BlockPos> blocks = search.get();
        ServerLevel level = player.serverLevel();
        EventFlags.CHAIN_MINING.executeWithFlag(() -> {
            for (BlockPos pos : blocks) {
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && player.gameMode.destroyBlock(pos)) {
                    PacketChannel.sendToNearby(PktPlayEffect.blockEffect(pos, state), level, pos, EFFECT_RANGE);
                }
            }
        });
        return !blocks.isEmpty();
    }
}
