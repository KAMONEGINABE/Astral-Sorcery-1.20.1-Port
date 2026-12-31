package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.util.RenderingFluidUtils;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Renders the item on the infuser.
 */
@OnlyIn(Dist.CLIENT)
public class RenderInfuser implements BlockEntityRenderer<BlockEntityInfuser> {

    public RenderInfuser(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntityInfuser infuser, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack input = infuser.getItemInput();
        if (!input.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.75, 0.5);
            RenderingFluidUtils.renderFloatingItem(input, infuser.getTicksExisted() + partialTick, poseStack, bufferSource,
                    packedLight, infuser.getLevel());
            poseStack.popPose();
        }
    }
}
