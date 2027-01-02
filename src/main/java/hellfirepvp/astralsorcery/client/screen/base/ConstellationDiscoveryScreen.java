package hellfirepvp.astralsorcery.client.screen.base;

import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.util.MouseUtil;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.star.StarConnection;
import hellfirepvp.astralsorcery.common.constellation.star.StarLocation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.client.PktDiscoverConstellation;
import hellfirepvp.astralsorcery.common.util.MiscUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Point;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Shows the sky, where the player discovers constellations by drawing the lines between their stars. It has to be a
 * constellation the player has seen a drawing of.
 */
@OnlyIn(Dist.CLIENT)
public abstract class ConstellationDiscoveryScreen extends WidthHeightScreen {

    protected static final int DEFAULT_CONSTELLATION_SIZE = 150;
    private static final float DRAWN_LINE_BREADTH = 2F;
    private static final int MIN_LINE_LENGTH = 2;

    private final List<DisplayedConstellation> constellations = new ArrayList<>();
    private final List<DrawnLine> drawnLines = new ArrayList<>();
    @Nullable
    private Point dragStart = null;
    private Point dragEnd = new Point();
    private boolean initialized = false;

    protected ConstellationDiscoveryScreen(@Nonnull Component title, int guiHeight, int guiWidth) {
        super(title, guiHeight, guiWidth);
    }

    // =========================================================================
    // Constellations
    // =========================================================================

    /** Places the constellations of this day in the sky. */
    protected abstract void fillConstellations(@Nonnull WorldContext context,
                                               @Nonnull Collection<DisplayedConstellation> constellations);

    /** Whether the player looks around with the mouse, and has to hold shift to get a cursor. */
    protected abstract boolean isLookingAround();

    /** The constellations that are in the sky today, always in the same order. */
    @Nonnull
    protected static List<IConstellation> getActiveConstellations(@Nonnull WorldContext context) {
        List<IConstellation> active = new ArrayList<>(context.getActiveCelestialsHandler().getActiveConstellations());
        active.sort(Comparator.comparing(IConstellation::getRegistryName));
        return active;
    }

    protected static boolean canDiscover(@Nonnull IConstellation constellation) {
        return constellation.canDiscover(Minecraft.getInstance().player, ResearchHelper.getClientProgress());
    }

    @Nullable
    protected static WorldContext getContext() {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? null : SkyHandler.getContext(level);
    }

    /** What is shown at the moment. */
    @Nonnull
    public List<DisplayedConstellation> getVisibleConstellations() {
        return constellations.stream().filter(this::isShown).toList();
    }

    protected boolean isShown(@Nonnull DisplayedConstellation constellation) {
        return true;
    }

    @Override
    protected void init() {
        super.init();
        initialized = false;
        initConstellations();
    }

    @Override
    public void tick() {
        super.tick();
        initConstellations();
    }

    private void initConstellations() {
        WorldContext context = getContext();
        if (initialized || context == null) return;
        constellations.clear();
        fillConstellations(context, constellations);
        initialized = true;
    }

    /** Whether the blocks around and above a telescope leave its view open. */
    protected static boolean canObserverSeeSky(@Nonnull BlockPos pos, int radius) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return false;
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-radius, 0, -radius), pos.offset(radius, 0, radius))) {
            if (!other.equals(pos) && !MiscUtils.canSeeSky(level, other)) {
                return false;
            }
        }
        return MiscUtils.canSeeSky(level, pos.above());
    }

    // =========================================================================
    // Drawing
    // =========================================================================

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (isLookingAround()) {
            boolean grabbed = Minecraft.getInstance().mouseHandler.isMouseGrabbed();
            if (hasShiftDown() && grabbed) {
                MouseUtil.ungrab();
            } else if (!hasShiftDown() && !grabbed) {
                MouseUtil.grab();
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    protected static float withSkyBrightness(float partialTick, float brightness) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return 0F;
        return Mth.clamp(brightness * level.getStarBrightness(partialTick) * 2F * getClearSky(partialTick), 0F, 1F);
    }

    protected static float getClearSky(float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? 1F : 1F - level.getRainLevel(partialTick);
    }

    protected static float starFlicker(@Nonnull Random random, float partialTick) {
        return 0.4F + RenderingConstellationUtils.stdFlicker(ClientScheduler.getClientTick(), partialTick,
                10 + random.nextInt(20)) * 0.5F;
    }

    protected static float constellationFlicker(@Nonnull Random random, float partialTick) {
        return RenderingConstellationUtils.conCFlicker(ClientScheduler.getClientTick(), partialTick,
                5 + random.nextInt(15));
    }

    protected void renderDrawnLines(@Nonnull GuiGraphics graphics, @Nonnull Random random, float partialTick) {
        if (!canDraw()) {
            clearDrawing();
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(guiLeft, guiTop, 0);
        RenderingConstellationUtils.renderLines(graphics, lines -> {
            for (DrawnLine line : drawnLines) {
                lines.draw(line.from(), line.to(), DRAWN_LINE_BREADTH,
                        getLineBrightness(partialTick, constellationFlicker(random, partialTick)));
            }
            Point start = dragStart;
            if (start != null) {
                lines.draw(start, dragEnd, DRAWN_LINE_BREADTH, getLineBrightness(partialTick, 0.8F));
            }
        });
        graphics.pose().popPose();
    }

    private static float getLineBrightness(float partialTick, float brightness) {
        float visible = withSkyBrightness(partialTick, brightness);
        return visible <= 0 ? 0 : visible * 0.75F + 0.25F;
    }

    // =========================================================================
    // Input
    // =========================================================================

    /** Whether lines can be drawn here. */
    protected boolean isInDrawArea(double mouseX, double mouseY) {
        return getGuiBox().contains(mouseX, mouseY);
    }

    protected boolean canDraw() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && !mc.mouseHandler.isMouseGrabbed() && DayTimeHelper.isNight(mc.level)
                && mc.level.getRainLevel(1F) <= 0.1F;
    }

    protected void clearDrawing() {
        drawnLines.clear();
        dragStart = null;
    }

    private Point toGuiPoint(double mouseX, double mouseY) {
        return new Point((int) mouseX - guiLeft, (int) mouseY - guiTop);
    }

    @Override
    protected void mouseDragStart(double mouseX, double mouseY) {
        if (!canDraw()) return;
        if (!isInDrawArea(mouseX, mouseY)) {
            clearDrawing();
            return;
        }
        dragStart = toGuiPoint(mouseX, mouseY);
        dragEnd = toGuiPoint(mouseX, mouseY);
    }

    @Override
    protected void mouseDragTick(double mouseX, double mouseY, double mouseDiffX, double mouseDiffY,
                                 double mouseOffsetX, double mouseOffsetY) {
        if (!canDraw() || dragStart == null) return;
        if (!isInDrawArea(mouseX, mouseY)) {
            clearDrawing();
            return;
        }
        dragEnd = toGuiPoint(mouseX, mouseY);
    }

    @Override
    protected void mouseDragStop(double mouseX, double mouseY, double mouseDiffX, double mouseDiffY) {
        Point start = dragStart;
        if (!canDraw() || start == null) return;
        if (!isInDrawArea(mouseX, mouseY)) {
            clearDrawing();
            return;
        }
        Point end = toGuiPoint(mouseX, mouseY);
        if (Math.abs(start.x - end.x) > MIN_LINE_LENGTH || Math.abs(start.y - end.y) > MIN_LINE_LENGTH) {
            drawnLines.add(new DrawnLine(start, end));
        }
        dragStart = null;
        checkConstellationMatch();
    }

    private void checkConstellationMatch() {
        LocalPlayer player = Minecraft.getInstance().player;
        PlayerProgress progress = ResearchHelper.getClientProgress();
        for (DisplayedConstellation displayed : getVisibleConstellations()) {
            IConstellation constellation = displayed.constellation;
            if (!progress.hasDiscovered(constellation.getRegistryName()) && progress.hasSeen(constellation.getRegistryName())
                    && constellation.canDiscover(player, progress) && matchesDrawing(displayed)) {
                PacketChannel.sendToServer(new PktDiscoverConstellation(constellation.getRegistryName()));
                clearDrawing();
                return;
            }
        }
    }

    private boolean matchesDrawing(@Nonnull DisplayedConstellation displayed) {
        List<StarConnection> connections = displayed.constellation.getStarConnections();
        return connections.size() == drawnLines.size() && connections.stream().allMatch(connection -> {
            Rectangle2D.Float from = displayed.stars.get(connection.from);
            Rectangle2D.Float to = displayed.stars.get(connection.to);
            return from != null && to != null && drawnLines.stream().anyMatch(line ->
                    isOn(from, line.from()) && isOn(to, line.to()) || isOn(to, line.from()) && isOn(from, line.to()));
        });
    }

    private boolean isOn(@Nonnull Rectangle2D.Float star, @Nonnull Point point) {
        return star.contains(point.x + guiLeft, point.y + guiTop);
    }

    @Override
    protected boolean shouldRightClickCloseScreen(double mouseX, double mouseY) {
        return true;
    }

    /** From the corner of the gui, so it stays right when the window is resized. */
    private record DrawnLine(@Nonnull Point from, @Nonnull Point to) {}

    /** A constellation and its place in the sky of this screen. */
    public static class DisplayedConstellation {

        private final IConstellation constellation;
        private final Map<StarLocation, Rectangle2D.Float> stars = new HashMap<>();

        public DisplayedConstellation(@Nonnull IConstellation constellation) {
            this.constellation = constellation;
        }

        @Nonnull
        public IConstellation getConstellation() {
            return constellation;
        }

        /** Where its stars were drawn on the screen. Empty if it is out of sight. */
        @Nonnull
        public Map<StarLocation, Rectangle2D.Float> getStars() {
            return stars;
        }

        /** To be called each frame, with what was drawn. */
        public void setStars(@Nonnull Map<StarLocation, Rectangle2D.Float> drawn) {
            stars.clear();
            stars.putAll(drawn);
        }

        public boolean isKnown() {
            return ResearchHelper.getClientProgress().hasDiscovered(constellation.getRegistryName());
        }
    }
}
