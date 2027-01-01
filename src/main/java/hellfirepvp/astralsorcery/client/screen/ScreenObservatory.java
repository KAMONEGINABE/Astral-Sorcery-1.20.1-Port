package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.screen.base.SkyScreen;
import hellfirepvp.astralsorcery.client.screen.base.SkyViewScreen;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.container.ContainerObservatory;
import hellfirepvp.astralsorcery.common.tile.BlockEntityObservatory;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/** The observatory: nearly the whole screen shows the sky, with all constellations of the night in it. */
@OnlyIn(Dist.CLIENT)
public class ScreenObservatory extends SkyViewScreen implements MenuAccess<ContainerObservatory> {

    private static final int FRAME = 16;
    private static final int FRAME_TEXTURE = 40;
    private static final int STARS = 220;
    private static final float MAX_DISTANCE = 150F;
    private static final float MIN_PITCH = -75F;
    private static final float MAX_PITCH = -10F;
    /** In degrees. */
    private static final double CONSTELLATION_GAP = Math.sqrt(12D * 12D * 2D);

    private final ContainerObservatory container;

    public ScreenObservatory(@Nonnull ContainerObservatory container, @Nonnull Inventory inventory,
                             @Nonnull Component title) {
        super(title, Minecraft.getInstance().getWindow().getGuiScaledHeight() - FRAME * 2,
                Minecraft.getInstance().getWindow().getGuiScaledWidth() - FRAME * 2);
        this.container = container;
        BlockEntityObservatory observatory = container.getObservatory();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.setXRot(observatory.getPitch(1F));
            player.xRotO = player.getXRot();
            player.setYRot(observatory.getYaw(1F));
            player.yRotO = player.getYRot();
        }
    }

    @Nonnull
    @Override
    public ContainerObservatory getMenu() {
        return container;
    }

    @Override
    protected void fillConstellations(@Nonnull WorldContext context,
                                      @Nonnull Collection<DisplayedConstellation> constellations) {
        Random random = context.getDayRandom();
        List<Point2D.Float> placed = new ArrayList<>();
        for (IConstellation constellation : getActiveConstellations(context)) {
            Point2D.Float place;
            do {
                place = new Point2D.Float(random.nextFloat() * 360F, -25F - random.nextFloat() * 50F);
            } while (isTooClose(placed, place));
            placed.add(place);
            constellations.add(new InDirection(constellation, place.x, place.y));
        }
        fillStars(random, STARS);
    }

    private static boolean isTooClose(@Nonnull List<Point2D.Float> placed, @Nonnull Point2D.Float place) {
        return placed.stream().anyMatch(other ->
                Math.hypot(Mth.wrapDegrees(other.x - place.x), other.y - place.y) <= CONSTELLATION_GAP);
    }

    @Override
    protected boolean isInDrawArea(double mouseX, double mouseY) {
        return true;
    }

    @Override
    public void onClose() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.closeContainer();
        } else {
            super.onClose();
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        player.setXRot(Mth.clamp(player.getXRot(), MIN_PITCH, MAX_PITCH));
        player.xRotO = Mth.clamp(player.xRotO, MIN_PITCH, MAX_PITCH);

        int left = FRAME - 2;
        int right = guiLeft + guiWidth + 2;
        int bottom = guiTop + guiHeight + 2;
        graphics.enableScissor(left, left, right, bottom);
        boolean canSeeSky = canObserverSeeSky(container.getObservatory().getBlockPos(), 2);
        float brightness = getBrightness(player, partialTick);
        SkyScreen.drawSky(graphics, left, left, right, bottom, canSeeSky, brightness, partialTick);
        graphics.flush();
        Random random = getDayRandom();
        if (random != null && canSeeSky) {
            renderStars(graphics, player, random, true, brightness, partialTick);
            int size = Mth.floor(guiHeight * 0.6F);
            renderConstellations(graphics, player, random, MAX_DISTANCE, size, size,
                    flicker -> (0.2F + 0.7F * flicker * getClearSky(partialTick)) * brightness, partialTick);
            renderDrawnLines(graphics, random, partialTick);
        }
        graphics.disableScissor();
        drawFrame(graphics);
    }

    private static float getBrightness(@Nonnull LocalPlayer player, float partialTick) {
        float up = -player.getViewXRot(partialTick);
        if (up > 30F) return 1F;
        return up < 9F ? 0F : Mth.sqrt(0.2F + 0.8F * ((up - 10F) / 20F));
    }

    private void drawFrame(@Nonnull GuiGraphics graphics) {
        int right = guiWidth + FRAME;
        int bottom = guiHeight + FRAME;
        drawFramePart(graphics, 0, 0, FRAME, FRAME, 0, 0, 16, 16);
        drawFramePart(graphics, right, 0, FRAME, FRAME, 16, 0, 16, 16);
        drawFramePart(graphics, right, bottom, FRAME, FRAME, 16, 16, 16, 16);
        drawFramePart(graphics, 0, bottom, FRAME, FRAME, 0, 16, 16, 16);
        drawFramePart(graphics, FRAME, 0, guiWidth, FRAME, 32, 0, 2, 16);
        drawFramePart(graphics, right, FRAME, FRAME, guiHeight, 0, 34, 16, 2);
        drawFramePart(graphics, FRAME, bottom, guiWidth, FRAME, 34, 0, 2, 16);
        drawFramePart(graphics, 0, FRAME, FRAME, guiHeight, 0, 32, 16, 2);
    }

    private static void drawFramePart(@Nonnull GuiGraphics graphics, int x, int y, int width, int height,
                                      int u, int v, int textureWidth, int textureHeight) {
        ResourceLocation texture = TexturesAS.TEX_GUI_OBSERVATORY.getKey();
        graphics.blit(texture, x, y, width, height, u, v, textureWidth, textureHeight, FRAME_TEXTURE, FRAME_TEXTURE);
    }
}
