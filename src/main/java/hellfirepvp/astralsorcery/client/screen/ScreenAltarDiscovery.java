package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.container.ContainerAltarDiscovery;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Screen of the discovery altar.
 */
@OnlyIn(Dist.CLIENT)
public class ScreenAltarDiscovery extends ScreenAltarBase<ContainerAltarDiscovery> {

    public ScreenAltarDiscovery(@Nonnull ContainerAltarDiscovery menu, @Nonnull Inventory playerInventory,
                          @Nonnull Component title) {
        super(menu, playerInventory, title, BlockAltar.AltarType.DISCOVERY, 176, 166);
    }
}
