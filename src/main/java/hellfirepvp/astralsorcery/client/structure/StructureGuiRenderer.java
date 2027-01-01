/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.structure;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.common.lib.structure.MatchableState;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import java.util.OptionalInt;

/** Draws a structure in a GUI, where it can be turned. */
@OnlyIn(Dist.CLIENT)
public class StructureGuiRenderer {

    private static final float BLOCK_SIZE = 10.5F;
    private static final float DRAG_SPEED = 0.5F;
    /** In front of the page, but behind tooltips. */
    private static final int DEPTH = 200;

    private final PatternBlockArray structure;
    private float rotationX = 30F;
    private float rotationY = 225F;

    public StructureGuiRenderer(@Nonnull PatternBlockArray structure) {
        this.structure = structure;
    }

    public void rotateFromMouseDrag(double dx, double dy) {
        rotationX += (float) dy * DRAG_SPEED;
        rotationY += (float) dx * DRAG_SPEED;
    }

    /**
     * @param centerX where the middle of the structure is
     * @param slice   the only layer to draw, all if empty
     * @param showAir whether to show the blocks that must be empty
     */
    public void render(@Nonnull GuiGraphics graphics, float centerX, float centerY, @Nonnull OptionalInt slice,
                       boolean showAir) {
        BoundingBox box = structure.getBounds();
        float scale = getScale(box);
        PoseStack poseStack = graphics.pose();
        graphics.flush();
        poseStack.pushPose();
        poseStack.translate(centerX, centerY, DEPTH);
        // Up is down in GUIs, but the light should still come from above
        poseStack.mulPoseMatrix(new Matrix4f().scaling(scale, -scale, scale));
        poseStack.mulPose(Axis.XP.rotationDegrees(rotationX));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotationY));
        poseStack.translate(-(box.minX() + box.maxX() + 1) / 2F,
                -(slice.isPresent() ? slice.getAsInt() + 0.5F : (box.minY() + box.maxY() + 1) / 2F),
                -(box.minZ() + box.maxZ() + 1) / 2F);
        Lighting.setupFor3DItems();
        structure.getPattern().forEach((pos, state) -> {
            boolean air = state == MatchableState.REQUIRES_AIR;
            if (slice.isPresent() && slice.getAsInt() != pos.getY() || air && !showAir) return;
            BlockState display = air ? Blocks.BLACK_STAINED_GLASS.defaultBlockState() : state.getDescriptiveState(0);
            poseStack.pushPose();
            poseStack.translate(pos.getX(), pos.getY(), pos.getZ());
            if (air) {
                poseStack.translate(0.375, 0.375, 0.375);
                poseStack.scale(0.25F, 0.25F, 0.25F);
            }
            StructureBlockRenderer.render(display, poseStack, graphics.bufferSource());
            poseStack.popPose();
        });
        graphics.flush();
        poseStack.popPose();
    }

    private static float getScale(BoundingBox box) {
        int length = Math.max(box.getXSpan(), Math.max(box.getYSpan(), box.getZSpan())) - 1;
        float size = length <= 5 ? 2F : Math.max(0.5F, 1.5F * (1F - (length - 5) / 20F));
        return size * BLOCK_SIZE;
    }
}
