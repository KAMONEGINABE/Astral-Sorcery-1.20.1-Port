package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.container.ContainerAltarConstellation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Screen of the constellation altar.
 */
@OnlyIn(Dist.CLIENT)
public class ScreenAltarConstellation extends ScreenAltarBase<ContainerAltarConstellation> {

    public ScreenAltarConstellation(@Nonnull ContainerAltarConstellation menu, @Nonnull Inventory playerInventory,
                          @Nonnull Component title) {
        super(menu, playerInventory, title, BlockAltar.AltarType.CONSTELLATION, 255, 202);
    }
}
