package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nonnull;

/**
 * Menu of the constellation altar.
 */
public class ContainerAltarConstellation extends ContainerAltarBase {

    public ContainerAltarConstellation(int containerId, @Nonnull Inventory playerInv, @Nonnull BlockEntityAltar altar) {
        super(MenuTypesAS.ALTAR_CONSTELLATION.get(), containerId, playerInv, altar);
    }

    @Nonnull
    public static ContainerAltarConstellation fromNetwork(int containerId, @Nonnull Inventory playerInv,
                                                @Nonnull FriendlyByteBuf buf) {
        return new ContainerAltarConstellation(containerId, playerInv, readAltar(playerInv, buf));
    }
}
