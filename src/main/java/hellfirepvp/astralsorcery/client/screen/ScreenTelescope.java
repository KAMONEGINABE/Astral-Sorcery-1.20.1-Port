package hellfirepvp.astralsorcery.client.screen;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.screen.base.ConstellationDiscoveryScreen;
import hellfirepvp.astralsorcery.client.screen.base.NavigationArrowScreen;
import hellfirepvp.astralsorcery.client.screen.base.SkyScreen;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.client.PktRotateTelescope;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope.TelescopeRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The telescope. The bright and dim constellations of the night are spread over the directions it can be turned to. */
@OnlyIn(Dist.CLIENT)
public class ScreenTelescope extends ConstellationDiscoveryScreen implements NavigationArrowScreen {

    private static final int SIZE = 280;
    private static final int FRAME = 5;
    private static final int PLACEMENT_BORDER = 6;
    private static final float STAR_SIZE = 5F;

    private final BlockEntityTelescope telescope;
    private TelescopeRotation rotation;
    private Rectangle arrowClockwise = new Rectangle();
    private Rectangle arrowCounterClockwise = new Rectangle();

    public ScreenTelescope(@Nonnull BlockEntityTelescope telescope) {
        super(Component.translatable("screen.astralsorcery.telescope"), SIZE, SIZE);
        this.telescope = telescope;
        this.rotation = telescope.getRotation();
    }

    @Override
    protected void fillConstellations(@Nonnull WorldContext context,
                                      @Nonnull Collection<DisplayedConstellation> constellations) {
        Random random = context.getDayRandom();
        TelescopeRotation[] rotations = TelescopeRotation.values();
        List<IConstellation> available = new ArrayList<>(getActiveConstellations(context));
        available.removeIf(cst -> !(cst instanceof IWeakConstellation) || !canDiscover(cst));
        Collections.shuffle(available, random);

        List<InRotation> placed = new ArrayList<>();
        for (IConstellation constellation : available.subList(0, Math.min(rotations.length, available.size()))) {
            InRotation place;
            do {
                place = new InRotation(constellation, rotations[random.nextInt(rotations.length)],
                        new Point(getRandomPlace(random, guiWidth), getRandomPlace(random, guiHeight)));
            } while (placed.stream().anyMatch(place::overlaps));
            placed.add(place);
        }
        constellations.addAll(placed);
    }

    private static int getRandomPlace(@Nonnull Random random, int guiSize) {
        return PLACEMENT_BORDER + random.nextInt(guiSize - PLACEMENT_BORDER - DEFAULT_CONSTELLATION_SIZE);
    }

    @Override
    protected boolean isShown(@Nonnull DisplayedConstellation constellation) {
        return constellation instanceof InRotation inRotation && inRotation.rotation == rotation;
    }

    @Override
    protected boolean isLookingAround() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        LocalPlayer player = Minecraft.getInstance().player;
        if (telescope.isRemoved() || player == null || player.level() != telescope.getLevel()
                || player.distanceToSqr(Vec3.atCenterOf(telescope.getBlockPos())) > PktRotateTelescope.MAX_DISTANCE_SQ) {
            onClose();
        } else if (rotation != telescope.getRotation()) {
            rotation = telescope.getRotation();
            clearDrawing();
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        boolean canSeeSky = canObserverSeeSky(telescope.getBlockPos(), 1);
        SkyScreen.drawSky(graphics, guiLeft + FRAME, guiTop + FRAME, guiLeft + guiWidth - FRAME,
                guiTop + guiHeight - FRAME, canSeeSky, 1F, partialTick);
        graphics.flush();
        WorldContext context = getContext();
        if (context != null && canSeeSky) {
            Random random = context.getDayRandom();
            for (int i = 0; i < rotation.ordinal(); i++) {
                random.nextFloat(); // Other stars in each direction
            }
            renderStars(graphics, random, partialTick);
            renderConstellations(graphics, random, partialTick);
            renderDrawnLines(graphics, random, partialTick);
        }
        drawWHRect(graphics, TexturesAS.TEX_GUI_TELESCOPE);
        arrowCounterClockwise = drawArrow(graphics, guiLeft - 40, guiTop + guiHeight / 2, Type.LEFT, mouseX, mouseY,
                partialTick);
        arrowClockwise = drawArrow(graphics, guiLeft + guiWidth + 10, guiTop + guiHeight / 2, Type.RIGHT, mouseX,
                mouseY, partialTick);
    }

    private void renderStars(@Nonnull GuiGraphics graphics, @Nonnull Random random, float partialTick) {
        int count = 72 + random.nextInt(108);
        RenderingConstellationUtils.renderBackgroundStars(graphics, stars -> {
            for (int i = 0; i < count; i++) {
                float x = guiLeft + STAR_SIZE + random.nextFloat() * (guiWidth - STAR_SIZE * 3);
                float y = guiTop + STAR_SIZE + random.nextFloat() * (guiHeight - STAR_SIZE * 3);
                stars.draw(x, y, STAR_SIZE, withSkyBrightness(partialTick, starFlicker(random, partialTick)));
            }
        });
    }

    private void renderConstellations(@Nonnull GuiGraphics graphics, @Nonnull Random random, float partialTick) {
        for (DisplayedConstellation displayed : getVisibleConstellations()) {
            if (displayed instanceof InRotation inRotation) {
                displayed.setStars(RenderingConstellationUtils.renderConstellationThroughTelescope(graphics,
                        displayed.getConstellation(), guiLeft + inRotation.place.x, guiTop + inRotation.place.y,
                        DEFAULT_CONSTELLATION_SIZE, DEFAULT_CONSTELLATION_SIZE, 2.5F,
                        () -> constellationFlicker(random, partialTick) * getClearSky(partialTick),
                        displayed.isKnown()));
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        boolean clockwise = arrowClockwise.contains(mouseX, mouseY);
        if (clockwise || arrowCounterClockwise.contains(mouseX, mouseY)) {
            PacketChannel.sendToServer(new PktRotateTelescope(telescope.getBlockPos(), clockwise));
            return true;
        }
        return false;
    }

    /** A constellation that is visible when the telescope is turned towards it. */
    public static class InRotation extends DisplayedConstellation {

        private final TelescopeRotation rotation;
        private final Point place;

        private InRotation(@Nonnull IConstellation constellation, @Nonnull TelescopeRotation rotation,
                           @Nonnull Point place) {
            super(constellation);
            this.rotation = rotation;
            this.place = place;
        }

        @Nonnull
        public TelescopeRotation getRotation() {
            return rotation;
        }

        private boolean overlaps(@Nonnull InRotation other) {
            return rotation == other.rotation && getBox().intersects(other.getBox());
        }

        private Rectangle getBox() {
            return new Rectangle(place.x, place.y, DEFAULT_CONSTELLATION_SIZE, DEFAULT_CONSTELLATION_SIZE);
        }
    }
}
