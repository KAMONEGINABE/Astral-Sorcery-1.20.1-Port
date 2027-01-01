/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.screen.journal.page;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.structure.StructureGuiRenderer;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.common.data.journal.RenderablePage;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.lib.structure.MatchableState;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Rectangle;
import java.util.List;
import java.util.OptionalInt;

/**
 * Shows a structure that can be turned by dragging it, as a whole or layer by layer,
 * and lists the blocks it takes.
 */
@OnlyIn(Dist.CLIENT)
public class RenderPageStructure implements RenderablePage {

    private static final ResourceLocation STAR = AstralSorcery.key("textures/environment/star_1.png");
    private static final int TEXT_COLOR = 0xDDDDDD;
    private static final float TEXT_SCALE = 1.3F;
    private static final int STAR_SIZE = 15;
    private static final int ICONS_WIDTH = 32;
    private static final int ICONS_HEIGHT = 64;

    private static final Rectangle INFO_STAR = new Rectangle(152, 2, STAR_SIZE, STAR_SIZE);
    private static final Rectangle SWITCH_VIEW = new Rectangle(152, 20, 16, 16);
    private static final Rectangle SWITCH_AIR = new Rectangle(134, 20, 16, 16);
    private static final Rectangle SLICE_UP = new Rectangle(148, 38, 11, 16);
    private static final Rectangle SLICE_DOWN = new Rectangle(160, 38, 11, 16);

    private final PatternBlockArray structure;
    private final StructureGuiRenderer renderer;
    private final List<Component> materials;

    private OptionalInt slice = OptionalInt.empty();
    private boolean showAir = false;
    private int pageX = 0;
    private int pageY = 0;

    public RenderPageStructure(@Nonnull PatternBlockArray structure) {
        this.structure = structure;
        this.renderer = new StructureGuiRenderer(structure);
        this.materials = structure.getMaterials().stream()
                .<Component>map(stack -> Component.literal(stack.getCount() + "x ").append(stack.getHoverName()))
                .toList();
    }

    @Override
    public void render(GuiGraphics graphics, int offsetX, int offsetY, float partialTick, int mouseX, int mouseY) {
        this.pageX = offsetX;
        this.pageY = offsetY;
        renderer.render(graphics, offsetX + 86.75F, offsetY + 132F, slice, showAir);

        BoundingBox box = structure.getBounds();
        drawText(graphics, box.getXSpan() + " - " + box.getYSpan() + " - " + box.getZSpan(), 5);
        slice.ifPresent(y -> drawText(graphics,
                (y - getMinSlice() + 1) + " / " + (getMaxSlice() - getMinSlice() + 1), 19));
        renderButtons(graphics, mouseX, mouseY);
    }

    private void drawText(GuiGraphics graphics, String text, int y) {
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(pageX, pageY + y, 0);
        poseStack.scale(TEXT_SCALE, TEXT_SCALE, 1F);
        graphics.drawString(Minecraft.getInstance().font, text, 0, 0, TEXT_COLOR, true);
        poseStack.popPose();
    }

    private void renderButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        drawIcon(graphics, SWITCH_VIEW, slice.isPresent() ? 16 : 0, 0, false);
        drawIcon(graphics, SWITCH_AIR, 0, 48, false);
        if (showAir) {
            PoseStack poseStack = graphics.pose();
            poseStack.pushPose();
            poseStack.translate(pageX + SWITCH_AIR.x + 4, pageY + SWITCH_AIR.y + 4, 0);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            graphics.renderFakeItem(new ItemStack(Blocks.BLACK_STAINED_GLASS), 0, 0);
            poseStack.popPose();
        }
        if (canMoveSlice(-1)) {
            boolean hovered = isOver(SLICE_DOWN, mouseX, mouseY);
            drawIcon(graphics, SLICE_DOWN, 12, hovered ? 16 : 32, hovered);
        }
        if (canMoveSlice(1)) {
            boolean hovered = isOver(SLICE_UP, mouseX, mouseY);
            drawIcon(graphics, SLICE_UP, 0, hovered ? 16 : 32, hovered);
        }
        RenderSystem.disableBlend();
    }

    private void drawIcon(GuiGraphics graphics, Rectangle area, int u, int v, boolean larger) {
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(pageX + area.getCenterX(), pageY + area.getCenterY(), 0);
        if (larger) {
            poseStack.scale(1.1F, 1.1F, 1F);
        }
        poseStack.translate(-area.width / 2F, -area.height / 2F, 0);
        graphics.blit(TexturesAS.TEX_GUI_BOOK_STRUCTURE_ICONS.getKey(), 0, 0, u, v, area.width, area.height,
                ICONS_WIDTH, ICONS_HEIGHT);
        poseStack.popPose();
    }

    @Override
    public void postRender(GuiGraphics graphics, int offsetX, int offsetY, float partialTick, int mouseX, int mouseY) {
        float tick = ClientScheduler.getClientTick() + partialTick;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        drawStar(graphics, tick * 4F, tick * 2F);
        drawStar(graphics, (tick + 45F) * 4F, (tick + 22.5F) * 2F);
        RenderSystem.disableBlend();

        if (isOver(INFO_STAR, mouseX, mouseY)) {
            RenderingDrawUtils.drawTooltip(graphics, materials, mouseX, mouseY);
        } else if (isOver(SWITCH_VIEW, mouseX, mouseY)) {
            drawHint(graphics, "astralsorcery.journal.structure.switch_view", mouseX, mouseY);
        } else if (isOver(SWITCH_AIR, mouseX, mouseY)) {
            drawHint(graphics, "astralsorcery.journal.structure.required_air", mouseX, mouseY);
        }
    }

    private void drawStar(GuiGraphics graphics, float pulse, float angle) {
        PoseStack poseStack = graphics.pose();
        float scale = 1F - (Mth.sin((float) Math.toRadians(pulse % 360F)) + 1F) / 6F;
        poseStack.pushPose();
        poseStack.translate(pageX + INFO_STAR.getCenterX(), pageY + INFO_STAR.getCenterY(), 0);
        poseStack.mulPose(Axis.ZP.rotationDegrees(angle % 360F));
        poseStack.scale(scale, scale, 1F);
        poseStack.translate(-STAR_SIZE / 2F, -STAR_SIZE / 2F, 0);
        RenderingDrawUtils.drawTexturedRect(graphics, STAR, 0, 0, STAR_SIZE, STAR_SIZE);
        poseStack.popPose();
    }

    private static void drawHint(GuiGraphics graphics, String key, int mouseX, int mouseY) {
        RenderingDrawUtils.drawTooltip(graphics, List.of(Component.translatable(key)), mouseX, mouseY);
    }

    private boolean isOver(Rectangle area, double mouseX, double mouseY) {
        return area.contains(mouseX - pageX, mouseY - pageY);
    }

    private int getMinSlice() {
        return structure.getPattern().entrySet().stream()
                .filter(entry -> showAir || entry.getValue() != MatchableState.REQUIRES_AIR)
                .mapToInt(entry -> entry.getKey().getY()).min().orElse(0);
    }

    private int getMaxSlice() {
        return structure.getPattern().entrySet().stream()
                .filter(entry -> showAir || entry.getValue() != MatchableState.REQUIRES_AIR)
                .mapToInt(entry -> entry.getKey().getY()).max().orElse(0);
    }

    private boolean canMoveSlice(int direction) {
        if (slice.isEmpty()) return false;
        int target = slice.getAsInt() + direction;
        return target >= getMinSlice() && target <= getMaxSlice();
    }

    @Override
    public boolean propagateMouseDrag(double dx, double dy) {
        renderer.rotateFromMouseDrag(dx, dy);
        return true;
    }

    @Override
    public boolean propagateMouseClick(double mouseX, double mouseY) {
        if (isOver(SWITCH_VIEW, mouseX, mouseY)) {
            slice = slice.isPresent() ? OptionalInt.empty() : OptionalInt.of(getMinSlice());
        } else if (isOver(SWITCH_AIR, mouseX, mouseY)) {
            showAir = !showAir;
            if (slice.isPresent()) {
                slice = OptionalInt.of(Mth.clamp(slice.getAsInt(), getMinSlice(), getMaxSlice()));
            }
        } else if (isOver(SLICE_UP, mouseX, mouseY) && canMoveSlice(1)) {
            slice = OptionalInt.of(slice.getAsInt() + 1);
        } else if (isOver(SLICE_DOWN, mouseX, mouseY) && canMoveSlice(-1)) {
            slice = OptionalInt.of(slice.getAsInt() - 1);
        } else {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundsAS.GUI_JOURNAL_PAGE.get(), 1F, 1F));
        return true;
    }
}
