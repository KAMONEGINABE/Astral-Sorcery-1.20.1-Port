/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen.journal.overlay;

import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournal;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalPerkTree;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalProgression;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** A page that lies on top of another page of the tome and returns to it when closed. */
@OnlyIn(Dist.CLIENT)
public abstract class ScreenJournalOverlay extends ScreenJournal {

    private final ScreenJournal origin;

    protected ScreenJournalOverlay(Component title, ScreenJournal origin) {
        super(title, origin.getGuiHeight(), origin.getGuiWidth(), NO_BOOKMARK);
        this.origin = origin;
    }

    @Override
    public boolean isPauseScreen() {
        return origin.isPauseScreen();
    }

    @Override
    protected void init() {
        super.init();
        expectOriginReinit();
        origin.init(Minecraft.getInstance(), width, height);
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float pTicks) {
        origin.render(graphics, 0, 0, pTicks);
        graphics.flush();
        super.render(graphics, mouseX, mouseY, pTicks);
    }

    @Override
    protected boolean shouldRightClickCloseScreen(double mouseX, double mouseY) {
        return true;
    }

    @Override
    public void onClose() {
        expectOriginReinit();
        Minecraft.getInstance().setScreen(origin);
    }

    @Override
    public boolean charTyped(char charCode, int keyModifiers) {
        if (super.charTyped(charCode, keyModifiers)) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != this && mc.screen != origin) {
            expectOriginReinit();
            mc.setScreen(origin);
            return true;
        }
        return false;
    }

    /** Keeps the page below where it was scrolled to. */
    private void expectOriginReinit() {
        if (origin instanceof ScreenJournalProgression progression) {
            progression.expectReInit();
        } else if (origin instanceof ScreenJournalPerkTree perkTree) {
            perkTree.expectReinit = true;
        }
    }
}
