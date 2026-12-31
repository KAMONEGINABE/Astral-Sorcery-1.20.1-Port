package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.container.ContainerAltarAttunement;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Screen of the attunement altar.
 */
@OnlyIn(Dist.CLIENT)
public class ScreenAltarAttunement extends ScreenAltarBase<ContainerAltarAttunement> {

    public ScreenAltarAttunement(@Nonnull ContainerAltarAttunement menu, @Nonnull Inventory playerInventory,
                          @Nonnull Component title) {
        super(menu, playerInventory, title, BlockAltar.AltarType.ATTUNEMENT, 256, 202);
    }
}
