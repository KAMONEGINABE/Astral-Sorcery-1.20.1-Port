package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nonnull;

/**
 * Menu of the attunement altar.
 */
public class ContainerAltarAttunement extends ContainerAltarBase {

    public ContainerAltarAttunement(int containerId, @Nonnull Inventory playerInv, @Nonnull BlockEntityAltar altar) {
        super(MenuTypesAS.ALTAR_ATTUNEMENT.get(), containerId, playerInv, altar);
    }

    @Nonnull
    public static ContainerAltarAttunement fromNetwork(int containerId, @Nonnull Inventory playerInv,
                                                @Nonnull FriendlyByteBuf buf) {
        return new ContainerAltarAttunement(containerId, playerInv, readAltar(playerInv, buf));
    }
}
