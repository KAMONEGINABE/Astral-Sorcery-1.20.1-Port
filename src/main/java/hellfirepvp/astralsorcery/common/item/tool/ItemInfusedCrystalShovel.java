package hellfirepvp.astralsorcery.common.item.tool;

import hellfirepvp.astralsorcery.common.util.block.BlockDiscoverer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Digs out all blocks of the same kind around, unless the player sneaks. */
public class ItemInfusedCrystalShovel extends ItemCrystalShovel {

    private static final int COOLDOWN_TICKS = 120;

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer && !player.isShiftKeyDown()
                && !player.getCooldowns().isOnCooldown(this)
                && ChainMining.breakAll(serverPlayer, () -> BlockDiscoverer.discoverBlocksWithSameStateAround(
                        player.level(), pos, true, 8, 200, false))) {
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return super.onBlockStartBreak(stack, pos, player);
    }
}
