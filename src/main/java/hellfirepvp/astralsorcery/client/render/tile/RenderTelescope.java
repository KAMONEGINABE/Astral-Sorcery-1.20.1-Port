package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.model.builtin.ModelTelescope;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** Renders the telescope, turned to where it looks. */
@OnlyIn(Dist.CLIENT)
public class RenderTelescope implements BlockEntityRenderer<BlockEntityTelescope> {

    private static final float DEGREES_PER_ROTATION = 45F;

    private final ModelTelescope model;

    public RenderTelescope(@Nonnull BlockEntityRendererProvider.Context context) {
        this.model = new ModelTelescope(context.bakeLayer(ModelTelescope.LAYER));
    }

    @Override
    public void render(@Nonnull BlockEntityTelescope telescope, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource buffers, int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.mulPose(Axis.XP.rotationDegrees(180F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180F + telescope.getRotation().ordinal() * DEGREES_PER_ROTATION));
        model.render(poseStack, buffers.getBuffer(RenderType.entitySolid(ModelTelescope.TEXTURE)), packedLight,
                packedOverlay);
        poseStack.popPose();
    }
}
