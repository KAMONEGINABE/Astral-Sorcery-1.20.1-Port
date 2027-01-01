package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.model.builtin.ModelAttunementAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * BER for the Attunement Altar.
 * Renders the altar and the 8 parts that circle around it.
 */
@OnlyIn(Dist.CLIENT)
public class RenderAttunementAltar implements BlockEntityRenderer<BlockEntityAttunementAltar> {

    private static final float RESTING_HEIGHT = -0.5F;
    private static final float RAISED_HEIGHT = 0.2F;

    private final ModelAttunementAltar model;

    public RenderAttunementAltar(@Nonnull BlockEntityRendererProvider.Context context) {
        this.model = new ModelAttunementAltar(context.bakeLayer(ModelAttunementAltar.LAYER));
    }

    @Override
    public void render(@Nonnull BlockEntityAttunementAltar altar, float partialTick,
                        @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                        int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entitySolid(ModelAttunementAltar.TEXTURE));
        model.renderBase(poseStack, buffer, packedLight, packedOverlay);
        poseStack.popPose();

        // The parts around the altar rise and start to circle while it can attune something
        float activation = altar.getActivation(partialTick);
        double spin = altar.getSpin(partialTick);
        poseStack.pushPose();
        poseStack.translate(0.5, Mth.lerp(activation, RESTING_HEIGHT, RAISED_HEIGHT), 0.5);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        for (int i = 0; i < 8; i++) {
            float angle = (float) (spin + i * Math.PI / 4);
            model.renderHovering(poseStack, buffer, packedLight, packedOverlay, Mth.cos(angle), Mth.sin(angle),
                    activation);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(@Nonnull BlockEntityAttunementAltar altar) { return true; }

    @Override
    public int getViewDistance() { return 128; }
}
