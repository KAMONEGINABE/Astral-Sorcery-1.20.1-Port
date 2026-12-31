package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.container.slot.SlotConstellationFocus;
import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * Menu of the radiance altar, which has an additional slot for a focus crystal.
 */
public class ContainerAltarRadiance extends ContainerAltarBase {

    private final Slot focusSlot;

    public ContainerAltarRadiance(int containerId, @Nonnull Inventory playerInv, @Nonnull BlockEntityAltar altar) {
        super(MenuTypesAS.ALTAR_RADIANCE.get(), containerId, playerInv, altar);
        this.focusSlot = this.addSlot(new SlotConstellationFocus(altar, 35, 11));
    }

    @Override
    @Nonnull
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (index < PLAYER_SLOTS && !focusSlot.hasItem() && focusSlot.mayPlace(slot.getItem())) {
            focusSlot.set(slot.remove(1));
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(player, index);
    }

    @Nonnull
    public static ContainerAltarRadiance fromNetwork(int containerId, @Nonnull Inventory playerInv,
                                                @Nonnull FriendlyByteBuf buf) {
        return new ContainerAltarRadiance(containerId, playerInv, readAltar(playerInv, buf));
    }
}
