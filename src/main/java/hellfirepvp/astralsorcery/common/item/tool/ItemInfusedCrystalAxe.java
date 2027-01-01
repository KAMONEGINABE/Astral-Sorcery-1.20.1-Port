package hellfirepvp.astralsorcery.common.item.tool;

import hellfirepvp.astralsorcery.common.util.block.TreeDiscoverer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Fells whole trees with their leaves, unless the player sneaks. */
public class ItemInfusedCrystalAxe extends ItemCrystalAxe {

    private static final int COOLDOWN_TICKS = 120;
    private static final int TREE_RADIUS = 9;

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer && !player.isShiftKeyDown()
                && !player.getCooldowns().isOnCooldown(this)
                && ChainMining.breakAll(serverPlayer, () -> TreeDiscoverer.findTreeAt(player.level(), pos, TREE_RADIUS))) {
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return super.onBlockStartBreak(stack, pos, player);
    }
}
