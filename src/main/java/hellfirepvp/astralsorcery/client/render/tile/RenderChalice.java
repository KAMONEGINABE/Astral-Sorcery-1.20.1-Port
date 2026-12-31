package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.util.RenderingFluidUtils;
import hellfirepvp.astralsorcery.common.tile.BlockEntityChalice;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.Nonnull;

/**
 * Renders the liquid that floats above a chalice.
 */
@OnlyIn(Dist.CLIENT)
public class RenderChalice implements BlockEntityRenderer<BlockEntityChalice> {

    private static final float MIN_SIZE = 0.125F;
    private static final float MAX_SIZE = 0.5F;

    public RenderChalice(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntityChalice chalice, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        FluidStack fluid = chalice.getTank().getFluid();
        if (fluid.isEmpty()) return;

        // Every chalice spins around a direction of its own
        long seed = Mth.getSeed(chalice.getBlockPos());
        float time = (chalice.getTicksExisted() + partialTick) * 1.5F;
        poseStack.pushPose();
        poseStack.translate(0.5, 1.4, 0.5);
        poseStack.mulPose(Axis.XP.rotationDegrees(time * getSpin(seed, 0)));
        poseStack.mulPose(Axis.YP.rotationDegrees(time * getSpin(seed, 1)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * getSpin(seed, 2)));
        RenderingFluidUtils.renderCube(fluid, Mth.lerp(chalice.getTank().getPercentageFilled(), MIN_SIZE, MAX_SIZE),
                poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }

    private static float getSpin(long seed, int axis) {
        return ((seed >> axis * 8 & 0xFF) / 255F - 0.5F) * 2F;
    }
}
