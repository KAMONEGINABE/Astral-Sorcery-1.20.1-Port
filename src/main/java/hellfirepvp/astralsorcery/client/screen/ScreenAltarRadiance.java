package hellfirepvp.astralsorcery.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.container.ContainerAltarRadiance;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.util.Random;

/**
 * Screen of the radiance altar, which shows the constellation of the focus crystal.
 */
@OnlyIn(Dist.CLIENT)
public class ScreenAltarRadiance extends ScreenAltarBase<ContainerAltarRadiance> {

    private static final long STAR_SEED = -8604827917233251694L;

    public ScreenAltarRadiance(@Nonnull ContainerAltarRadiance menu, @Nonnull Inventory playerInventory,
                          @Nonnull Component title) {
        super(menu, playerInventory, title, BlockAltar.AltarType.RADIANCE, 255, 202);
    }

    private final Random random = new Random();

    @Override
    protected void renderLabels(@Nonnull GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        int tick = menu.getAltar().getTicksExisted();
        random.setSeed(STAR_SEED);
        RenderSystem.enableBlend();
        for (int i = 0; i < 18; i++) {
            int x = 15 + random.nextInt(54);
            int y = 39 + random.nextInt(54);
            float brightness = 0.3F + 0.6F * RenderingConstellationUtils.conCFlicker(tick, 0F, 12 + i % 10);
            graphics.setColor(brightness, brightness, brightness, brightness);
            graphics.blit(RenderTypesAS.TEX_STAR, x, y, 0, 0, 5, 5, 5, 5);
        }
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();

        IConstellation focus = menu.getAltar().getFocusedConstellation();
        if (focus != null && ResearchHelper.getClientProgress().hasDiscovered(focus.getRegistryName())) {
            Random flicker = new Random(0x4196A15C91A5E199L);
            RenderingConstellationUtils.renderConstellationIntoGUI(graphics, focus.getConstellationColor(), focus,
                    16, 41, 58, 58, 2F, () -> 0.2F + 0.8F * RenderingConstellationUtils.conCFlicker(
                            ClientScheduler.getClientTick(), 0F, 5 + flicker.nextInt(5)));
        }
    }
}
