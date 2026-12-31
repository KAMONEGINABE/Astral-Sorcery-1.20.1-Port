package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nonnull;

/**
 * Menu of the discovery altar.
 */
public class ContainerAltarDiscovery extends ContainerAltarBase {

    public ContainerAltarDiscovery(int containerId, @Nonnull Inventory playerInv, @Nonnull BlockEntityAltar altar) {
        super(MenuTypesAS.ALTAR_DISCOVERY.get(), containerId, playerInv, altar);
    }

    @Nonnull
    public static ContainerAltarDiscovery fromNetwork(int containerId, @Nonnull Inventory playerInv,
                                                @Nonnull FriendlyByteBuf buf) {
        return new ContainerAltarDiscovery(containerId, playerInv, readAltar(playerInv, buf));
    }
}
