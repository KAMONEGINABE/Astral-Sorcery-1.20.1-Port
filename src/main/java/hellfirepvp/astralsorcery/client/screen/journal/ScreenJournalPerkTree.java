/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen.journal;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.screen.helper.ScalingPoint;
import hellfirepvp.astralsorcery.client.screen.helper.ScreenRenderBoundingBox;
import hellfirepvp.astralsorcery.client.screen.helper.SizeHandler;
import hellfirepvp.astralsorcery.client.screen.journal.overlay.ScreenJournalOverlayPerkStatistics;
import hellfirepvp.astralsorcery.client.screen.journal.perk.PerkDrawBatch;
import hellfirepvp.astralsorcery.client.screen.journal.perk.PerkPointRenderer;
import hellfirepvp.astralsorcery.client.screen.journal.perk.PerkTreeSizeHandler;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.client.util.ScreenTextEntry;
import hellfirepvp.astralsorcery.common.data.research.PerkAllocationType;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.item.ItemPerkSeal;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.client.PktPerkGemModification;
import hellfirepvp.astralsorcery.common.network.play.client.PktRequestPerkSealAction;
import hellfirepvp.astralsorcery.common.network.play.client.PktUnlockPerk;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.AllocationStatus;
import hellfirepvp.astralsorcery.common.perk.PerkConverter;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.ProgressGatedPerk;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import hellfirepvp.astralsorcery.common.perk.node.socket.GemSocketItem;
import hellfirepvp.astralsorcery.common.perk.node.socket.GemSocketPerk;
import hellfirepvp.astralsorcery.common.perk.source.AttributeConverterProvider;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The perk tree page of the tome: pan and zoom over the tree, unlock perks, put seals on them,
 * socket gems and search.
 */
@OnlyIn(Dist.CLIENT)
public class ScreenJournalPerkTree extends ScreenJournal {

    private static final Rectangle RECT_SEAL_BOX = new Rectangle(29, 16, 16, 16);
    private static final Rectangle RECT_SEARCH_TEXT = new Rectangle(300, 16, 88, 15);
    private static final int INFO_STAR_SIZE = 16;
    private static final int SOCKET_MENU_COLUMNS = 5;

    public boolean expectReinit = false;

    private final SizeHandler sizeHandler;
    private final ScreenRenderBoundingBox guiBox;
    private final ScalingPoint mousePosition;
    private ScalingPoint previousMousePosition;

    private AbstractPerk unlockPrimed = null;
    private AbstractPerk sealBreakPrimed = null;
    private int tickSealBreak = 0;

    private final Map<AbstractPerk, Rectangle2D.Float> thisFramePerks = new LinkedHashMap<>();
    private final Map<AbstractPerk, Long> unlockEffects = new HashMap<>();
    private final Map<AbstractPerk, Long> breakEffects = new HashMap<>();

    private final ScreenTextEntry searchTextEntry = new ScreenTextEntry();
    private final Set<AbstractPerk> searchMatches = new HashSet<>();
    private PlayerProgress searchedProgress;

    private AbstractPerk socketMenu = null;
    private Rectangle2D.Float rectSocketMenu = null;
    private final Map<Rectangle2D.Float, Integer> slotsSocketMenu = new LinkedHashMap<>();
    private Rectangle rectStatStar = new Rectangle();

    private ItemStack mouseSealStack = ItemStack.EMPTY;
    private ItemStack foundSeals = ItemStack.EMPTY;

    public ScreenJournalPerkTree() {
        super(Component.translatable("screen.astralsorcery.tome.perks"), 30);
        this.closeWithInventoryKey = false;
        this.searchTextEntry.setChangeCallback(this::updateSearchHighlight);

        this.guiBox = new ScreenRenderBoundingBox(10, 10, guiWidth - 10, guiHeight - 10);
        this.sizeHandler = new PerkTreeSizeHandler();
        this.sizeHandler.setScaleSpeed(0.04F);
        this.sizeHandler.setMaxScale(1F);
        this.sizeHandler.setMinScale(0.1F);
        this.sizeHandler.updateSize();
        this.mousePosition = ScalingPoint.createPoint(0, 0, sizeHandler.getScalingFactor(), false);
    }

    @Override
    protected void init() {
        super.init();
        if (expectReinit) {
            expectReinit = false;
            return;
        }

        RootPerk root = PerkTree.PERK_TREE.getRootPerk(LogicalSide.CLIENT,
                ResearchHelper.getClientProgress().getAttunedConstellation());
        if (root != null) {
            Point2D.Float shift = sizeHandler.evRelativePos(root.getOffset());
            moveMouse(Mth.floor(shift.x), Mth.floor(shift.y));
        } else {
            moveMouse(Mth.floor(sizeHandler.getTotalWidth() / 2F), Mth.floor(sizeHandler.getTotalHeight() / 2F));
        }
        applyMovedMouseOffset();
    }

    @Override
    public void tick() {
        super.tick();
        int count = ItemPerkSeal.getPlayerSealCount(Minecraft.getInstance().player);
        this.foundSeals = count > 0 ? new ItemStack(ItemsAS.PERK_SEAL.get(), count) : ItemStack.EMPTY;

        this.tickSealBreak--;
        if (this.tickSealBreak <= 0) {
            this.tickSealBreak = 0;
            this.sealBreakPrimed = null;
        }
        if (searchedProgress != ResearchHelper.getClientProgress()) {
            updateSearchHighlight();
        }
    }

    // ---- Drawing ----

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float pTicks) {
        super.render(graphics, mouseX, mouseY, pTicks);
        thisFramePerks.clear();

        graphics.enableScissor(guiLeft + 39, guiTop + 44, guiLeft + guiWidth - 37, guiTop + guiHeight - 27);
        drawBackground(graphics);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 50);
        drawPerkTree(graphics, pTicks);
        graphics.flush();
        graphics.pose().popPose();
        graphics.disableScissor();

        // Everything from here on lies over the perks, gems included
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        RenderSystem.enableBlend();
        drawDefault(graphics, TexturesAS.TEX_GUI_BOOK_FRAME_FULL, mouseX, mouseY);
        drawSearchBox(graphics);
        drawMiscInfo(graphics, pTicks);
        drawSocketContextMenu(graphics);
        drawSealBox(graphics);
        graphics.pose().translate(0, 0, 200);
        drawHoverTooltips(graphics, mouseX, mouseY);
        if (!mouseSealStack.isEmpty()) {
            graphics.renderItem(mouseSealStack, mouseX - 8, mouseY - 8);
        }
        graphics.pose().popPose();
    }

    private void drawBackground(GuiGraphics graphics) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, TexturesAS.TEX_GUI_BACKGROUND_PERKS.getKey());
        RenderingUtils.drawColorTex(graphics.pose().last().pose(),
                guiLeft - 10, guiTop - 10, guiWidth + 20, guiHeight + 20, 0.5F, 0.5F, 0.5F, 1F);
    }

    private void drawPerkTree(GuiGraphics graphics, float pTicks) {
        LocalPlayer player = Minecraft.getInstance().player;
        PlayerProgress progress = ResearchHelper.getClientProgress();
        Matrix4f matrix = graphics.pose().last().pose();
        long tick = ClientScheduler.getClientTick();
        float scale = sizeHandler.getScalingFactor();

        drawConnections(matrix, player, progress, tick);

        PerkDrawBatch batch = new PerkDrawBatch();
        List<Runnable> overlays = new ArrayList<>();
        for (PerkTreePoint<?> point : PerkTree.PERK_TREE.getPerkPoints(LogicalSide.CLIENT)) {
            AbstractPerk perk = point.getPerk();
            if (!perk.isVisible(progress, player)) {
                continue;
            }
            long frame = frameOf(perk, tick);
            Point2D.Float at = toScreen(perk);
            AllocationStatus status = perk.getPerkStatus(player, LogicalSide.CLIENT);
            float reach = PerkPointRenderer.render(batch, point, status, frame, at.x, at.y, scale);
            overlays.add(() -> PerkPointRenderer.renderOverlay(graphics, point, at.x, at.y, scale));

            if (progress.getPerkData().isPerkSealed(perk)) {
                batch.add(PerkDrawBatch.Layer.SEAL, frame, at.x, at.y, reach * 1.5F, 1F, 1F, 1F, 1F);
            }
            if (searchMatches.contains(perk)) {
                drawSearchHalo(batch, tick, at, reach * 2F);
            }
            if (perk instanceof AttributeConverterProvider provider) {
                for (PerkConverter converter : provider.getConverters(player, LogicalSide.CLIENT, true)) {
                    if (converter instanceof PerkConverter.Radius radius) {
                        drawSearchHalo(batch, tick, at, 28F * radius.getRadius() * scale);
                    }
                }
            }
            thisFramePerks.put(perk, new Rectangle2D.Float(at.x - reach, at.y - reach, reach * 2F, reach * 2F));
        }
        batch.draw(matrix);
        overlays.forEach(Runnable::run);

        PerkDrawBatch effects = new PerkDrawBatch();
        unlockEffects.entrySet().removeIf(e -> !drawPerkUnlock(effects, e.getKey(), tick - e.getValue()));
        breakEffects.entrySet().removeIf(e -> !drawPerkSealBreak(effects, e.getKey(), tick - e.getValue(), pTicks));
        effects.draw(matrix);
    }

    private static long frameOf(AbstractPerk perk, long tick) {
        return Math.max(0, tick + (int) perk.getOffset().x + (int) perk.getOffset().y);
    }

    private Point2D.Float toScreen(AbstractPerk perk) {
        return sizeHandler.scalePointToGui(this, mousePosition, perk.getOffset());
    }

    private static void drawSearchHalo(PerkDrawBatch batch, long tick, Point2D.Float at, float size) {
        batch.add(PerkDrawBatch.Layer.SEARCH, tick, at.x, at.y, size, 0.8F, 0.1F, 0.1F, 1F);
    }

    private float getDrawnWidth(AbstractPerk perk) {
        Rectangle2D.Float rect = thisFramePerks.get(perk);
        return rect == null ? 22F : rect.width;
    }

    private boolean drawPerkUnlock(PerkDrawBatch batch, AbstractPerk perk, long count) {
        if (count >= PerkDrawBatch.Layer.UNLOCK.getSprite().getFrameCount()) {
            return false;
        }
        Point2D.Float at = toScreen(perk);
        batch.add(PerkDrawBatch.Layer.UNLOCK, count, at.x, at.y, getDrawnWidth(perk) * 2.5F, 1F, 1F, 1F, 1F);
        return true;
    }

    private boolean drawPerkSealBreak(PerkDrawBatch batch, AbstractPerk perk, long count, float pTicks) {
        int frames = PerkDrawBatch.Layer.SEAL_BREAK.getSprite().getFrameCount();
        if (count >= frames) {
            return false;
        }
        Point2D.Float at = toScreen(perk);
        float size = getDrawnWidth(perk) * 0.75F;
        float fade = 1F - (count + pTicks) / frames;
        batch.add(PerkDrawBatch.Layer.SEAL, frameOf(perk, ClientScheduler.getClientTick()), at.x, at.y, size,
                1F, 1F, 1F, Mth.clamp(fade * 0.75F, 0F, 1F));
        batch.add(PerkDrawBatch.Layer.SEAL_BREAK, count, at.x, at.y, size, 1F, 1F, 1F, 0.85F);
        return true;
    }

    private void drawConnections(Matrix4f matrix, LocalPlayer player, PlayerProgress progress, long tick) {
        PlayerPerkData perkData = progress.getPerkData();
        Collection<Tuple<AbstractPerk, AbstractPerk>> connections = PerkTree.PERK_TREE.getConnections();
        if (connections.isEmpty()) {
            return;
        }
        boolean hasPoint = perkData.hasFreeAllocationPoint(player, LogicalSide.CLIENT);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, TexturesAS.TEX_GUI_LINE_CONNECTION.getKey());
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        for (Tuple<AbstractPerk, AbstractPerk> connection : connections) {
            AbstractPerk one = connection.getA();
            AbstractPerk two = connection.getB();
            if (!one.isVisible(progress, player) || !two.isVisible(progress, player)) {
                continue;
            }
            int allocated = 0;
            if (perkData.hasPerkAllocation(one, PerkAllocationType.UNLOCKED)) {
                allocated++;
            }
            if (perkData.hasPerkAllocation(two, PerkAllocationType.UNLOCKED)) {
                allocated++;
            }
            AllocationStatus status = allocated == 2 ? AllocationStatus.ALLOCATED
                    : allocated == 1 && hasPoint ? AllocationStatus.UNLOCKABLE : AllocationStatus.UNALLOCATED;
            long effectTick = tick + (int) one.getOffset().x + (int) one.getOffset().y
                    + (int) two.getOffset().x + (int) two.getOffset().y;
            drawConnection(buf, matrix, status.getPerkConnectionColor(), toScreen(one), toScreen(two), effectTick);
        }
        BufferUploader.drawWithShader(buf.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private void drawConnection(BufferBuilder buf, Matrix4f matrix, Color color, Point2D.Float from, Point2D.Float to,
                                long effectTick) {
        float length = (float) from.distance(to);
        if (length <= 0) {
            return;
        }
        double effectPart = (Math.sin(Math.toRadians((effectTick * 8D) % 360D)) + 1D) / 4D;
        float brightness = 0.1F + 0.4F * (2F - (float) effectPart);
        float r = color.getRed() / 255F * brightness;
        float g = color.getGreen() / 255F * brightness;
        float b = color.getBlue() / 255F * brightness;

        float breadth = 4F * sizeHandler.getScalingFactor();
        float offX = (to.y - from.y) / length * breadth;
        float offY = -(to.x - from.x) / length * breadth;
        buf.vertex(matrix, from.x + offX, from.y + offY, 0).color(r, g, b, brightness).uv(0, 0).endVertex();
        buf.vertex(matrix, from.x - offX, from.y - offY, 0).color(r, g, b, brightness).uv(0, 1).endVertex();
        buf.vertex(matrix, to.x - offX, to.y - offY, 0).color(r, g, b, brightness).uv(1, 1).endVertex();
        buf.vertex(matrix, to.x + offX, to.y + offY, 0).color(r, g, b, brightness).uv(1, 0).endVertex();
    }

    private void drawSearchBox(GuiGraphics graphics) {
        RenderingDrawUtils.drawTexturedRect(graphics, TexturesAS.TEX_GUI_TEXT_FIELD.getKey(),
                guiLeft + RECT_SEARCH_TEXT.x, guiTop + RECT_SEARCH_TEXT.y, 89, 15);

        String text = searchTextEntry.getText();
        int length = font.width(text);
        boolean addDots = length > 75;
        while (length > 75) {
            text = text.substring(1);
            length = font.width("..." + text);
        }
        if (addDots) {
            text = "..." + text;
        }
        if (ClientScheduler.getClientTick() % 20 > 10) {
            text += "_";
        }
        graphics.drawString(font, text, guiLeft + 304, guiTop + 20, 0xCCCCCC, false);
    }

    private void drawMiscInfo(GuiGraphics graphics, float pTicks) {
        PlayerProgress progress = ResearchHelper.getClientProgress();
        if (progress.isAttuned()) {
            int points = progress.getPerkData().getAvailablePerkPoints(Minecraft.getInstance().player, LogicalSide.CLIENT);
            if (points > 0) {
                graphics.drawString(font, Component.translatable("perk.info.astralsorcery.points", points),
                        guiLeft + 50, guiTop + 18, 0xCCCCCC, true);
            }
        }
        RenderingDrawUtils.drawInfoStar(graphics, guiLeft + 288, guiTop + 20, INFO_STAR_SIZE, pTicks);
        this.rectStatStar = new Rectangle(guiLeft + 288 - INFO_STAR_SIZE / 2, guiTop + 20 - INFO_STAR_SIZE / 2,
                INFO_STAR_SIZE, INFO_STAR_SIZE);
    }

    private void drawSealBox(GuiGraphics graphics) {
        int x = guiLeft + RECT_SEAL_BOX.x;
        int y = guiTop + RECT_SEAL_BOX.y;
        RenderingDrawUtils.drawTexturedRect(graphics, TexturesAS.TEX_GUI_MENU_SLOT.getKey(), x - 1, y - 1, 18, 18);
        if (!foundSeals.isEmpty()) {
            graphics.renderItem(foundSeals, x, y);
            graphics.renderItemDecorations(font, foundSeals, x, y);
        }
    }

    private void drawSocketContextMenu(GuiGraphics graphics) {
        this.rectSocketMenu = null;
        this.slotsSocketMenu.clear();
        if (socketMenu == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        Map<Integer, ItemStack> found = ItemUtils.findItemsIndexedInPlayerInventory(player, stack ->
                canBeSocketed(stack, socketMenu, player));
        if (found.isEmpty()) {
            closeSocketMenu();
            return;
        }

        Point2D.Float at = toScreen(socketMenu);
        float scale = sizeHandler.getScalingFactor();
        float slotSize = 18F * scale;
        int columns = Math.min(SOCKET_MENU_COLUMNS, found.size());
        int rows = Mth.positiveCeilDiv(found.size(), SOCKET_MENU_COLUMNS);
        float left = Mth.floor(at.x) + 12F * scale;
        float top = Mth.floor(at.y) - 12F * scale;
        Rectangle2D.Float menu = new Rectangle2D.Float(left - 4F, top - 4F,
                columns * slotSize + 4F, rows * slotSize + 4F);
        if (!isInTree(menu.x, menu.y) || !isInTree(menu.x + menu.width, menu.y + menu.height)) {
            closeSocketMenu();
            return;
        }
        this.rectSocketMenu = menu;

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(scale, scale, 1F);
        RenderingDrawUtils.drawBlueTooltipBox(graphics, 0, 0, columns * 18, rows * 18);
        int index = 0;
        for (Map.Entry<Integer, ItemStack> entry : found.entrySet()) {
            int column = index % SOCKET_MENU_COLUMNS;
            int row = index / SOCKET_MENU_COLUMNS;
            RenderingDrawUtils.drawTexturedRect(graphics, TexturesAS.TEX_GUI_MENU_SLOT_GEM_CONTEXT.getKey(),
                    column * 18, row * 18, 18, 18);
            graphics.renderItem(entry.getValue(), column * 18 + 1, row * 18 + 1);
            this.slotsSocketMenu.put(new Rectangle2D.Float(left + column * slotSize, top + row * slotSize,
                    slotSize, slotSize), entry.getKey());
            index++;
        }
        pose.popPose();
    }

    private static boolean canBeSocketed(ItemStack stack, AbstractPerk socket, LocalPlayer player) {
        return stack.getItem() instanceof GemSocketItem gem
                && gem.canBeInserted(stack, socket, player, ResearchHelper.getClientProgress(), LogicalSide.CLIENT);
    }

    private void drawHoverTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        for (Map.Entry<Rectangle2D.Float, Integer> slot : slotsSocketMenu.entrySet()) {
            if (slot.getKey().contains(mouseX, mouseY)) {
                ItemStack in = player.getInventory().getItem(slot.getValue());
                if (!in.isEmpty()) {
                    RenderingDrawUtils.drawBlueTooltip(graphics, mouseX, mouseY, getTooltipFromItem(mc, in), true);
                }
                return;
            }
        }

        if (rectStatStar.contains(mouseX, mouseY)) {
            RenderingDrawUtils.drawBlueTooltip(graphics, rectStatStar.x + rectStatStar.width / 2,
                    rectStatStar.y + rectStatStar.height,
                    List.of(Component.translatable("perk.reader.astralsorcery.infostar")), false);
            return;
        }

        if (!foundSeals.isEmpty() && RECT_SEAL_BOX.contains(mouseX - guiLeft, mouseY - guiTop)) {
            List<Component> toolTip = new ArrayList<>(getTooltipFromItem(mc, foundSeals));
            toolTip.add(Component.empty());
            toolTip.add(Component.translatable("perk.info.astralsorcery.sealed.usage").withStyle(ChatFormatting.GRAY));
            RenderingDrawUtils.drawBlueTooltip(graphics, mouseX, mouseY, toolTip, false);
            return;
        }

        AbstractPerk hovered = getPerkAt(mouseX, mouseY);
        if (hovered != null) {
            RenderingDrawUtils.drawBlueTooltip(graphics, mouseX, mouseY, getPerkTooltip(hovered, player), true);
        }
    }

    private List<Component> getPerkTooltip(AbstractPerk perk, LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        PlayerProgress progress = ResearchHelper.getClientProgress();
        PlayerPerkData perkData = progress.getPerkData();
        List<Component> toolTip = new ArrayList<>();
        for (MutableComponent line : perk.getLocalizedTooltip()) {
            if (line.getStyle().getColor() == null) {
                line.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            }
            toolTip.add(line);
        }

        if (perkData.isPerkSealed(perk)) {
            toolTip.add(Component.translatable("perk.info.astralsorcery.sealed").withStyle(ChatFormatting.RED));
            toolTip.add(Component.translatable("perk.info.astralsorcery.sealed.break").withStyle(ChatFormatting.RED));
        } else if (perkData.hasPerkEffect(perk)) {
            toolTip.add(Component.translatable("perk.info.astralsorcery.active").withStyle(ChatFormatting.GREEN));
        } else if (perk.mayUnlockPerk(progress, player)) {
            toolTip.add(Component.translatable("perk.info.astralsorcery.available").withStyle(ChatFormatting.BLUE));
        } else {
            toolTip.add(Component.translatable("perk.info.astralsorcery.locked").withStyle(ChatFormatting.GRAY));
        }

        if (mc.options.advancedItemTooltips && perk.getCategory() != AbstractPerk.CATEGORY_BASE) {
            toolTip.add(perk.getCategory().getName().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        Collection<MutableComponent> source = perk.getSource();
        if (source != null) {
            for (MutableComponent line : source) {
                toolTip.add(line.withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
            }
        }
        if (mc.options.renderDebug) {
            toolTip.add(Component.empty());
            toolTip.add(Component.literal(perk.getRegistryName().toString()).withStyle(ChatFormatting.GRAY));
            toolTip.add(Component.translatable("astralsorcery.misc.ctrlcopy").withStyle(ChatFormatting.GRAY));
        }
        return toolTip;
    }

    // ---- Moving and zooming ----

    private boolean isInTree(double x, double y) {
        return guiBox.isInBox(x - guiLeft, y - guiTop);
    }

    private AbstractPerk getPerkAt(double mouseX, double mouseY) {
        if (!isInTree(mouseX, mouseY)) {
            return null;
        }
        for (Map.Entry<AbstractPerk, Rectangle2D.Float> entry : thisFramePerks.entrySet()) {
            if (entry.getValue().contains(mouseX, mouseY)) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    protected void mouseDragTick(double mouseX, double mouseY, double mouseDiffX, double mouseDiffY,
                                 double mouseOffsetX, double mouseOffsetY) {
        super.mouseDragTick(mouseX, mouseY, mouseDiffX, mouseDiffY, mouseOffsetX, mouseOffsetY);
        if (mouseSealStack.isEmpty()) {
            moveMouse((float) mouseDiffX, (float) mouseDiffY);
        }
    }

    @Override
    protected void mouseDragStop(double mouseX, double mouseY, double mouseDiffX, double mouseDiffY) {
        super.mouseDragStop(mouseX, mouseY, mouseDiffX, mouseDiffY);
        if (mouseSealStack.isEmpty()) {
            applyMovedMouseOffset();
        }
    }

    private void moveMouse(float changeX, float changeY) {
        float x = changeX;
        float y = changeY;
        if (previousMousePosition != null) {
            x += previousMousePosition.getScaledPosX();
            y += previousMousePosition.getScaledPosY();
        }
        mousePosition.updateScaledPos(sizeHandler.clampX(x), sizeHandler.clampY(y), sizeHandler.getScalingFactor());
    }

    private void applyMovedMouseOffset() {
        this.previousMousePosition = ScalingPoint.createPoint(mousePosition.getScaledPosX(),
                mousePosition.getScaledPosY(), sizeHandler.getScalingFactor(), true);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scroll) {
        if (scroll == 0) {
            return false;
        }
        if (scroll < 0) {
            sizeHandler.handleZoomOut();
        } else {
            sizeHandler.handleZoomIn();
        }
        mousePosition.rescale(sizeHandler.getScalingFactor());
        if (previousMousePosition != null) {
            previousMousePosition.rescale(sizeHandler.getScalingFactor());
        }
        moveMouse(0, 0);
        return true;
    }

    // ---- Clicking ----

    @Override
    protected boolean shouldRightClickCloseScreen(double mouseX, double mouseY) {
        if (RECT_SEARCH_TEXT.contains(mouseX - guiLeft, mouseY - guiTop)) {
            searchTextEntry.setText("");
            return false;
        }
        if (socketMenu != null && rectSocketMenu != null && !rectSocketMenu.contains(mouseX, mouseY)) {
            closeSocketMenu();
            return false;
        }
        return !(getPerkAt(mouseX, mouseY) instanceof GemSocketPerk);
    }

    private void closeSocketMenu() {
        this.socketMenu = null;
        this.rectSocketMenu = null;
        this.slotsSocketMenu.clear();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        if (super.mouseClicked(mouseX, mouseY, mouseButton)) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (socketMenu != null && mouseButton <= 1 && rectSocketMenu != null && !rectSocketMenu.contains(mouseX, mouseY)) {
            closeSocketMenu();
        }

        if (mouseButton == 0) {
            if (socketMenu != null) {
                for (Map.Entry<Rectangle2D.Float, Integer> slot : slotsSocketMenu.entrySet()) {
                    if (slot.getKey().contains(mouseX, mouseY) && tryInsertGem(slot.getValue(), socketMenu)) {
                        return true;
                    }
                }
            }
            if (handleBookmarkClick(mouseX, mouseY)) {
                return true;
            }
            if (RECT_SEAL_BOX.contains(mouseX - guiLeft, mouseY - guiTop)) {
                if (!foundSeals.isEmpty()) {
                    this.mouseSealStack = new ItemStack(ItemsAS.PERK_SEAL.get());
                }
                return true;
            }
            if (rectStatStar.contains(mouseX, mouseY)) {
                this.expectReinit = true;
                mc.setScreen(new ScreenJournalOverlayPerkStatistics(this));
                return true;
            }
        }

        AbstractPerk perk = getPerkAt(mouseX, mouseY);
        if (perk == null) {
            return false;
        }
        if (mouseButton == 1) {
            return clickSocket(perk, mc.player);
        }
        if (mouseButton != 0) {
            return false;
        }
        if (mc.options.renderDebug && hasControlDown()) {
            String key = perk.getRegistryName().toString();
            mc.keyboardHandler.setClipboard(key);
            mc.player.sendSystemMessage(Component.translatable("astralsorcery.misc.ctrlcopy.copied", key));
            return false;
        }

        PlayerProgress progress = ResearchHelper.getClientProgress();
        if (!progress.getPerkData().hasPerkAllocation(perk) && perk.mayUnlockPerk(progress, mc.player)) {
            this.unlockPrimed = perk;
        } else if (sealBreakPrimed != null && tickSealBreak > 0) {
            PacketChannel.sendToServer(new PktRequestPerkSealAction(perk.getRegistryName(), false));
        } else if (progress.getPerkData().isPerkSealed(perk)) {
            this.sealBreakPrimed = perk;
            this.tickSealBreak = 4;
        }
        return true;
    }

    private boolean clickSocket(AbstractPerk perk, LocalPlayer player) {
        if (!(perk instanceof GemSocketPerk socket)
                || !ResearchHelper.getClientProgress().getPerkData().hasPerkEffect(perk)) {
            return false;
        }
        if (socket.hasItem(player, LogicalSide.CLIENT)) {
            PacketChannel.sendToServer(PktPerkGemModification.dropItem(perk.getRegistryName()));
            playSound(SoundEvents.GLASS_PLACE, 0.35F, 9F);
        } else {
            this.socketMenu = perk;
        }
        return true;
    }

    private boolean tryInsertGem(int slotId, AbstractPerk socket) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!(socket instanceof GemSocketPerk gemSocket) || gemSocket.hasItem(player, LogicalSide.CLIENT)
                || !canBeSocketed(player.getInventory().getItem(slotId), socket, player)) {
            return false;
        }
        PacketChannel.sendToServer(PktPerkGemModification.insertItem(socket.getRegistryName(), slotId));
        closeSocketMenu();
        playSound(SoundEvents.GLASS_PLACE, 0.35F, 9F);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int state) {
        if (super.mouseReleased(mouseX, mouseY, state)) {
            return true;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        PlayerProgress progress = ResearchHelper.getClientProgress();
        PlayerPerkData perkData = progress.getPerkData();
        AbstractPerk perk = getPerkAt(mouseX, mouseY);

        if (!mouseSealStack.isEmpty()) {
            this.mouseSealStack = ItemStack.EMPTY;
            if (perk != null && perkData.hasPerkEffect(perk) && !perkData.isPerkSealed(perk)
                    && ItemPerkSeal.useSeal(player, true)) {
                PacketChannel.sendToServer(new PktRequestPerkSealAction(perk.getRegistryName(), true));
                return true;
            }
        }
        if (unlockPrimed == null) {
            return false;
        }
        if (unlockPrimed.equals(perk) && !perkData.hasPerkAllocation(perk) && perk.mayUnlockPerk(progress, player)) {
            PacketChannel.sendToServer(new PktUnlockPerk(perk.getRegistryName()));
        }
        this.unlockPrimed = null;
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int mouseButton, double dragX, double dragY) {
        this.unlockPrimed = null;
        return super.mouseDragged(mouseX, mouseY, mouseButton, dragX, dragY);
    }

    // ---- Searching ----

    /** Gems and seals change what perks say, so this also runs when the server sent new perk data. */
    public void updateSearchHighlight() {
        searchMatches.clear();
        searchedProgress = ResearchHelper.getClientProgress();
        String matchText = searchTextEntry.getText().toLowerCase(Locale.ROOT);
        if (matchText.length() < 3) {
            return;
        }
        for (PerkTreePoint<?> point : PerkTree.PERK_TREE.getPerkPoints(LogicalSide.CLIENT)) {
            AbstractPerk perk = point.getPerk();
            if (perk instanceof ProgressGatedPerk gated && !gated.canSeeClient()) {
                continue;
            }
            if (matches(perk.getCategory().getName(), matchText)
                    || perk.getLocalizedTooltip().stream().anyMatch(line -> matches(line, matchText))) {
                searchMatches.add(perk);
            }
        }
        if (matches(Component.translatable("perk.info.astralsorcery.sealed"), matchText)) {
            searchMatches.addAll(ResearchHelper.getClientProgress().getPerkData().getSealedPerks());
        }
    }

    private static boolean matches(Component text, String search) {
        return text.getString().toLowerCase(Locale.ROOT).contains(search);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key != InputConstants.KEY_ESCAPE && searchTextEntry.keyTyped(key)) {
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char charCode, int keyModifiers) {
        return searchTextEntry.charTyped(charCode) || super.charTyped(charCode, keyModifiers);
    }

    // ---- Answers of the server ----

    public void playUnlockAnimation(AbstractPerk perk) {
        unlockEffects.put(perk, ClientScheduler.getClientTick());
        playSound(SoundsAS.PERK_UNLOCK.get(), 0.3F, 1F);
    }

    public void playSealBreakAnimation(AbstractPerk perk) {
        updateSearchHighlight();
        breakEffects.put(perk, ClientScheduler.getClientTick());
        playSound(SoundsAS.PERK_UNSEAL.get(), 0.3F, 1F);
    }

    public void playSealApplyAnimation(AbstractPerk perk) {
        updateSearchHighlight();
        playSound(SoundsAS.PERK_SEAL.get(), 0.3F, 1F);
    }

    private static void playSound(SoundEvent sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }
}
