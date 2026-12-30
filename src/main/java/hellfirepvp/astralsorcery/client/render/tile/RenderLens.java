/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.model.builtin.ModelLens;
import hellfirepvp.astralsorcery.client.model.builtin.ModelLensColored;
import hellfirepvp.astralsorcery.common.block.tile.BlockLens;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/**
 * Block entity renderer for the lens. The block model is only the foot; this draws the frame and
 * glass on top, turned towards the linked block, and the colored pane if one is attached.
 */
@OnlyIn(Dist.CLIENT)
public class RenderLens implements BlockEntityRenderer<BlockEntityLens> {

    private final ModelLens lensModel;
    private final ModelLensColored coloredModel;

    public RenderLens(@Nonnull BlockEntityRendererProvider.Context context) {
        this.lensModel = new ModelLens(context.bakeLayer(ModelLens.LAYER));
        this.coloredModel = new ModelLensColored(context.bakeLayer(ModelLensColored.LAYER));
    }

    @Override
    public void render(@Nonnull BlockEntityLens lens,
                        float partialTick,
                        @Nonnull PoseStack poseStack,
                        @Nonnull MultiBufferSource bufferSource,
                        int packedLight,
                        int packedOverlay) {
        Direction against = lens.getBlockState().getValue(BlockLens.FACING).getOpposite();
        List<BlockPos> linked = lens.getLinkedPositions();
        BlockPos offset = linked.size() == 1 ? linked.get(0).subtract(lens.getBlockPos()) : null;

        // Height of the target along the axis the lens stands on, and its position across that axis
        float yaw = 0F;
        float pitch = 0F;
        if (offset != null) {
            int height = offset.get(against.getAxis());
            int across = against.getAxis() == Direction.Axis.X ? offset.getZ() : offset.getX();
            int along = against.getAxis() == Direction.Axis.Y ? offset.getZ() : offset.getY();
            yaw = 180F - degrees(Mth.atan2(across, along));
            pitch = degrees(Mth.atan2(height, Math.sqrt(across * across + along * along)));
        }

        poseStack.pushPose();
        // The models are built upside down, hanging from the block opposite of the mounting side
        poseStack.translate(0.5 - against.getStepX(), 0.5 - against.getStepY(), 0.5 - against.getStepZ());
        switch (against) {
            case DOWN -> {
                poseStack.mulPose(Axis.XP.rotationDegrees(180F));
                poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            }
            case UP -> poseStack.mulPose(Axis.YP.rotationDegrees(180F - yaw));
            case NORTH -> {
                poseStack.mulPose(Axis.XP.rotationDegrees(270F));
                poseStack.mulPose(Axis.YP.rotationDegrees(180F - yaw));
            }
            case SOUTH -> {
                poseStack.mulPose(Axis.XP.rotationDegrees(90F));
                poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
            }
            case WEST -> {
                poseStack.mulPose(Axis.ZP.rotationDegrees(90F));
                poseStack.mulPose(Axis.YP.rotationDegrees(yaw + 270F));
            }
            case EAST -> {
                poseStack.mulPose(Axis.ZP.rotationDegrees(270F));
                poseStack.mulPose(Axis.YP.rotationDegrees(90F - yaw));
            }
            default -> throw new IllegalStateException("Unknown direction: " + against);
        }
        if (against.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            pitch = -pitch;
        }
        renderModels(lens, poseStack, bufferSource, packedLight, packedOverlay, pitch);
        poseStack.popPose();
    }

    private void renderModels(BlockEntityLens lens, PoseStack poseStack, MultiBufferSource buffers,
                              int light, int overlay, float pitch) {
        Color color = lens.getBeamColor();
        if (color != null) {
            // The colored pane sits on the far side of the glass
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180F));
            coloredModel.render(poseStack, buffers, light, overlay, color, -pitch);
            poseStack.popPose();
        }
        lensModel.render(poseStack, buffers, light, overlay, pitch);
    }

    private static float degrees(double radians) {
        return (float) Math.toDegrees(radians);
    }
}
