package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.container.ContainerTome;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** The constellation papers that are kept in the tome. */
@OnlyIn(Dist.CLIENT)
public class ScreenTome extends ScreenContainerBaseAS<ContainerTome> {

    public ScreenTome(@Nonnull ContainerTome menu, @Nonnull Inventory inventory, @Nonnull Component title) {
        super(menu, inventory, title, AstralSorcery.key("textures/gui/container_tome_storage.png"), 176, 166);
    }

    @Override
    protected void renderContainerBg(@Nonnull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {}

    @Override
    protected void renderLabels(@Nonnull GuiGraphics graphics, int mouseX, int mouseY) {}
}
