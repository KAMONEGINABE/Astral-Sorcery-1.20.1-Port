package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.util.RenderingFluidUtils;
import hellfirepvp.astralsorcery.common.tile.BlockEntityWell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.Nonnull;

/**
 * Renders the liquid and the catalyst in a lightwell.
 */
@OnlyIn(Dist.CLIENT)
public class RenderWell implements BlockEntityRenderer<BlockEntityWell> {

    public RenderWell(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntityWell well, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        FluidStack fluid = well.getTank().getFluid();
        if (!fluid.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.32 + well.getTank().getPercentageFilled() * 0.6, 0.5);
            RenderingFluidUtils.renderSurface(fluid, 0.375F, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
        ItemStack catalyst = well.getCatalyst();
        if (!catalyst.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.75, 0.5);
            RenderingFluidUtils.renderFloatingItem(catalyst, well.getTicksExisted() + partialTick, poseStack, bufferSource,
                    packedLight, well.getLevel());
            poseStack.popPose();
        }
    }
}
