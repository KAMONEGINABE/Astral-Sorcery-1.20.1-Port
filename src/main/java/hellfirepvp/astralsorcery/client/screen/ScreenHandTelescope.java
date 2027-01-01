package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.screen.base.SkyScreen;
import hellfirepvp.astralsorcery.client.screen.base.SkyViewScreen;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMajorConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/** The looking glass. There is one bright constellation a night, somewhere high in the sky. */
@OnlyIn(Dist.CLIENT)
public class ScreenHandTelescope extends SkyViewScreen {

    private static final int SIZE = 216;
    private static final int FRAME = 5;
    private static final int STARS = 40;
    private static final float MAX_DISTANCE = 35F;

    public ScreenHandTelescope() {
        super(Component.translatable("screen.astralsorcery.hand_telescope"), SIZE, SIZE);
    }

    @Override
    protected void fillConstellations(@Nonnull WorldContext context,
                                      @Nonnull Collection<DisplayedConstellation> constellations) {
        Random random = context.getDayRandom();
        List<IConstellation> available = getActiveConstellations(context).stream()
                .filter(cst -> cst instanceof IMajorConstellation && canDiscover(cst)).toList();
        if (!available.isEmpty()) {
            constellations.add(new InDirection(available.get(random.nextInt(available.size())),
                    random.nextFloat() * 360F - 180F, -90F + random.nextFloat() * 25F));
        }
        fillStars(random, STARS);
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        boolean canSeeSky = canObserverSeeSky(player.blockPosition(), 1);
        float brightness = getBrightness(player, partialTick);

        graphics.enableScissor(guiLeft + FRAME, guiTop + FRAME, guiLeft + guiWidth - FRAME, guiTop + guiHeight - FRAME);
        SkyScreen.drawSky(graphics, guiLeft, guiTop, guiLeft + guiWidth, guiTop + guiHeight, canSeeSky, brightness,
                partialTick);
        graphics.flush();
        Random random = getDayRandom();
        if (random != null && canSeeSky) {
            renderStars(graphics, player, random, false, brightness, partialTick);
            int size = guiWidth - Mth.floor(Mth.floor(guiWidth * 0.1F) * 1.5F);
            renderConstellations(graphics, player, random, MAX_DISTANCE, size, size,
                    flicker -> (0.3F + 0.7F * flicker) * getClearSky(partialTick) * brightness, partialTick);
            renderDrawnLines(graphics, random, partialTick);
        }
        graphics.disableScissor();
        drawWHRect(graphics, TexturesAS.TEX_GUI_HAND_TELESCOPE);
    }

    /** The sky gets visible while looking up. */
    private static float getBrightness(@Nonnull LocalPlayer player, float partialTick) {
        float brightness = Mth.clamp((-player.getViewXRot(partialTick) - 10F) / 50F, 0F, 1F);
        return DayTimeHelper.isNight(player.level()) ? brightness * brightness : brightness;
    }
}
