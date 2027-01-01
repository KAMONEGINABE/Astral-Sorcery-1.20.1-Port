package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Access to the starlight network for blocks and block entities. */
public final class StarlightNetworkHelper {

    private StarlightNetworkHelper() {}

    /** Gets the network of a dimension, or null on clients. */
    @Nullable
    public static WorldNetworkHandler getHandler(@Nullable Level level) {
        return level instanceof ServerLevel serverLevel ? WorldNetworkHandler.getOrCreate(serverLevel) : null;
    }

    public static double getMaxLinkRange() {
        return CommonConfig.CONFIG.maxNetworkRange.get();
    }

    public static boolean isInLinkRange(@Nonnull BlockPos from, @Nonnull BlockPos to) {
        double range = getMaxLinkRange();
        return !from.equals(to) && from.distSqr(to) <= range * range;
    }

    /** Called when a block in the world was replaced by another one. */
    public static void onBlockChange(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                     @Nonnull Block oldBlock, @Nonnull Block newBlock) {
        WorldNetworkHandler handler = WorldNetworkHandler.getOrCreate(level);
        handler.onBlockChange(pos);
        if (isAutoLinkTarget(oldBlock)) {
            handler.removeAutoLinkTo(pos);
        }
        if (isAutoLinkTarget(newBlock)) {
            handler.attemptAutoLinkTo(pos);
        }
    }

    private static boolean isAutoLinkTarget(@Nonnull Block block) {
        return block == Blocks.CRAFTING_TABLE || block instanceof BlockAltar;
    }
}
