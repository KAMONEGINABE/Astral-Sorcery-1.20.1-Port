package hellfirepvp.astralsorcery.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.screen.base.WidthHeightScreen;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.client.util.world.WorldSeedCache;
import hellfirepvp.astralsorcery.common.constellation.DrawnConstellation;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.engraving.EngravedStarMap;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.item.ItemInfusedGlass;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.client.PktEngraveGlass;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRefractionTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Shows what lies on the refraction table. With parchment and glass on it, three of the constellations that are in
 * the sky can be drawn onto the glass.
 */
@OnlyIn(Dist.CLIENT)
public class ScreenRefractionTable extends WidthHeightScreen {

    private static final Rectangle GLASS = new Rectangle(98, 75, EngravedStarMap.GLASS_SIZE, EngravedStarMap.GLASS_SIZE);
    private static final int DRAWN_SIZE = DrawnConstellation.CONSTELLATION_DRAW_SIZE;
    private static final int MAX_OPTIONS = 12;
    private static final int OPTION_SIZE = 16;
    private static final float MIN_NIGHT = 0.05F;
    private static final double MAX_DISTANCE_SQ = 64;
    private static final long DEFAULT_SEED = 0x515F1EB654AB915EL;
    private static final int HALO_FRAMES = 8;
    private static final int HALO_SIZE = 160;

    private final BlockEntityRefractionTable table;
    private final List<DrawnConstellation> drawn = new ArrayList<>();
    @Nullable
    private IConstellation dragging = null;

    public ScreenRefractionTable(@Nonnull BlockEntityRefractionTable table) {
        super(Component.translatable("screen.astralsorcery.refraction_table"), 188, 256);
        this.table = table;
    }

    @Override
    public void tick() {
        super.tick();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || table.isRemoved()
                || player.distanceToSqr(Vec3.atCenterOf(table.getBlockPos())) > MAX_DISTANCE_SQ) {
            onClose();
            return;
        }
        if (getNight() <= MIN_NIGHT || !canDraw()) {
            drawn.clear();
            dragging = null;
        }
        if (drawn.size() >= EngravedStarMap.CONSTELLATIONS) {
            PacketChannel.sendToServer(new PktEngraveGlass(player.level().dimension(), table.getBlockPos(),
                    new ArrayList<>(drawn)));
            drawn.clear();
        }
    }

    private boolean canDraw() {
        return table.hasParchment() && table.hasUnengravedGlass();
    }

    private float getNight() {
        Level level = table.getLevel();
        return level != null ? DayTimeHelper.getCurrentDaytimeDistribution(level) : 0F;
    }

    // =========================================================================
    // Drawing
    // =========================================================================

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        drawWHRect(graphics, table.hasParchment()
                ? TexturesAS.TEX_GUI_REFRACTION_TABLE_PARCHMENT : TexturesAS.TEX_GUI_REFRACTION_TABLE_EMPTY);

        ItemStack input = table.getInputStack();
        graphics.renderItem(input, guiLeft + 111, guiTop + 8);
        graphics.renderItemDecorations(font, input, guiLeft + 111, guiTop + 8);
        graphics.renderItem(table.getGlassStack(), guiLeft + 129, guiTop + 8);
        graphics.renderItemDecorations(font, table.getGlassStack(), guiLeft + 129, guiTop + 8);

        float night = getNight();
        Map<Rectangle, IConstellation> options = getOptions();
        options.forEach((box, constellation) -> RenderingConstellationUtils.renderConstellationIntoGUI(graphics,
                Color.WHITE, constellation, box.x, box.y, box.width, box.height, 0.5F, () -> night));
        renderHalo(graphics);
        if (!input.isEmpty() && !table.hasParchment()) {
            graphics.pose().pushPose();
            graphics.pose().translate(guiLeft + 79.25F, guiTop + 58.25F, 0);
            graphics.pose().scale(6, 6, 1);
            graphics.renderItem(input, 0, 0);
            graphics.pose().popPose();
        }

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        EngravedStarMap map = ItemInfusedGlass.getEngraving(table.getGlassStack());
        if (map != null && table.doesSeeSky() && night > MIN_NIGHT) {
            map.getDrawnConstellations().forEach(cst -> renderDrawn(graphics, cst, 1.6F, night * 0.8F));
        }
        drawn.forEach(cst -> renderDrawn(graphics, cst, 1.4F, night));
        IConstellation dragged = dragging;
        if (dragged != null) {
            renderConstellation(graphics, dragged, mouseX, mouseY, 1.4F, night);
            Color color = dragged.getTierRenderColor();
            renderBox(graphics, new Rectangle(mouseX - DRAWN_SIZE, mouseY - DRAWN_SIZE, DRAWN_SIZE * 2, DRAWN_SIZE * 2),
                    color);
            Rectangle area = new Rectangle(GLASS);
            area.grow(DRAWN_SIZE, DRAWN_SIZE);
            area.translate(guiLeft, guiTop);
            renderBox(graphics, area, color);
        }
        graphics.pose().popPose();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltips(graphics, options, mouseX, mouseY);
    }

    private void renderTooltips(@Nonnull GuiGraphics graphics, @Nonnull Map<Rectangle, IConstellation> options,
                                int mouseX, int mouseY) {
        if (isHovering(111, mouseX, mouseY) && !table.getInputStack().isEmpty()) {
            graphics.renderTooltip(font, table.getInputStack(), mouseX, mouseY);
        } else if (isHovering(129, mouseX, mouseY) && !table.getGlassStack().isEmpty()) {
            graphics.renderTooltip(font, table.getGlassStack(), mouseX, mouseY);
        } else if (dragging == null) {
            options.forEach((box, constellation) -> {
                if (box.contains(mouseX, mouseY)) {
                    graphics.renderTooltip(font, constellation.getConstellationName(), mouseX, mouseY);
                }
            });
        }
    }

    private boolean isHovering(int slotX, int mouseX, int mouseY) {
        return new Rectangle(guiLeft + slotX, guiTop + 8, 16, 16).contains(mouseX, mouseY);
    }

    /** Where the constellations that are in the sky tonight, and the player knows, are on both sides. */
    @Nonnull
    private Map<Rectangle, IConstellation> getOptions() {
        Level level = table.getLevel();
        WorldContext context = SkyHandler.getContext(level);
        if (level == null || context == null || table.getGlassStack().isEmpty() || !table.doesSeeSky()
                || getNight() <= MIN_NIGHT) {
            return Map.of();
        }
        List<IConstellation> visible = new ArrayList<>(context.getActiveCelestialsHandler().getActiveConstellations());
        visible.removeIf(cst -> !ResearchHelper.getClientProgress().hasDiscovered(cst.getRegistryName()));
        // They are in another order each day
        Random random = new Random(WorldSeedCache.getSeedIfPresent(level.dimension()).orElse(DEFAULT_SEED)
                + context.getConstellationHandler().getLastTrackedDay());
        Collections.shuffle(visible, random);

        Map<Rectangle, IConstellation> options = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(visible.size(), MAX_OPTIONS); i++) {
            int row = i / 2;
            options.put(new Rectangle(guiLeft + (i % 2 == 0 ? 8 : 232), guiTop + 40 + row * 23,
                    OPTION_SIZE, OPTION_SIZE), visible.get(i));
        }
        return options;
    }

    private void renderDrawn(@Nonnull GuiGraphics graphics, @Nonnull DrawnConstellation cst, float line,
                             float brightness) {
        renderConstellation(graphics, cst.getConstellation(), guiLeft + GLASS.x + cst.getPoint().x,
                guiTop + GLASS.y + cst.getPoint().y, line, brightness);
    }

    private static void renderConstellation(@Nonnull GuiGraphics graphics, @Nonnull IConstellation constellation,
                                            int centerX, int centerY, float line, float brightness) {
        RenderingConstellationUtils.renderConstellationIntoGUI(graphics, constellation.getTierRenderColor(),
                constellation, centerX - DRAWN_SIZE, centerY - DRAWN_SIZE, DRAWN_SIZE * 2, DRAWN_SIZE * 2, line,
                () -> brightness);
    }

    private static void renderBox(@Nonnull GuiGraphics graphics, @Nonnull Rectangle box, @Nonnull Color color) {
        float pulse = (Mth.sin(ClientScheduler.getClientTick() / 20F) + 1F) / 2F;
        int alpha = Math.round((0.1F + 0.4F * pulse) * 255F);
        graphics.renderOutline(box.x, box.y, box.width, box.height, alpha << 24 | color.getRGB() & 0xFFFFFF);
    }

    private void renderHalo(@Nonnull GuiGraphics graphics) {
        float progress = table.getRunProgress();
        if (progress <= 0) return;
        int frame = (int) (ClientScheduler.getClientTick() % (HALO_FRAMES * HALO_FRAMES));
        int row = frame / HALO_FRAMES;
        RenderSystem.enableBlend();
        graphics.setColor(1F, 1F, 1F, progress);
        graphics.blit(TexturesAS.TEX_HALO_INFUSION.getKey(), guiLeft + (guiWidth - HALO_SIZE) / 2,
                guiTop + (guiHeight - HALO_SIZE) / 2, frame % HALO_FRAMES * HALO_SIZE, row * HALO_SIZE,
                HALO_SIZE, HALO_SIZE, HALO_SIZE * HALO_FRAMES, HALO_SIZE * HALO_FRAMES);
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    // =========================================================================
    // Input
    // =========================================================================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && dragging == null && canDraw() && drawn.size() < EngravedStarMap.CONSTELLATIONS) {
            getOptions().forEach((box, constellation) -> {
                if (box.contains(mouseX, mouseY)) {
                    dragging = constellation;
                }
            });
        }
        return dragging != null;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        IConstellation dragged = dragging;
        if (button == 0 && dragged != null) {
            Point point = new Point((int) Math.round(mouseX) - guiLeft - GLASS.x,
                    (int) Math.round(mouseY) - guiTop - GLASS.y);
            if (EngravedStarMap.isOnGlass(point)) {
                drawn.add(new DrawnConstellation(point, dragged));
            }
            dragging = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
