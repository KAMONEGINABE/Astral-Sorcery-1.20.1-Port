package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * Perk Seal — consumable item that temporarily disables an allocated perk
 * without deallocating it from the perk tree. This preserves tree connectivity
 * while removing the perk's effects.
 *
 * <p>Applied by right-clicking a perk in the perk tree UI while holding a seal.
 * Consumed on use. Unsealing is free.</p>
 */
public class ItemPerkSeal extends ItemAS {

    public ItemPerkSeal() {
        super(defaultProperties().stacksTo(16));
    }

    public static int getPlayerSealCount(@Nonnull Player player) {
        return ItemUtils.findItemsInPlayerInventory(player, new ItemStack(ItemsAS.PERK_SEAL.get()), false).stream()
                .mapToInt(ItemStack::getCount).sum();
    }

    /** Takes one seal from the player. */
    public static boolean useSeal(@Nonnull Player player, boolean simulate) {
        ItemStack seal = new ItemStack(ItemsAS.PERK_SEAL.get());
        return ItemUtils.consumeFromPlayerInventory(player, seal, seal, simulate);
    }
}
