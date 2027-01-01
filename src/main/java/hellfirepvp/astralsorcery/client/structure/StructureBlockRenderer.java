/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.client.util.RenderingFluidUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

import javax.annotation.Nonnull;

/** Draws single blocks of a structure that isn't in the world. */
@OnlyIn(Dist.CLIENT)
final class StructureBlockRenderer {

    private StructureBlockRenderer() {}

    /** Draws the block, or the fluid it consists of, from the current position to one block further. */
    static void render(@Nonnull BlockState state, @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers) {
        Fluid fluid = state.getFluidState().getType();
        if (fluid != Fluids.EMPTY) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.5, 0.5);
            RenderingFluidUtils.renderCube(new FluidStack(fluid, FluidType.BUCKET_VOLUME), 0.999F, poseStack, buffers,
                    LightTexture.FULL_BRIGHT);
            poseStack.popPose();
        }
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, poseStack, buffers,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** Has everything drawn in the given type instead of its own, in red if wanted. */
    @Nonnull
    static MultiBufferSource ghost(@Nonnull MultiBufferSource buffers, @Nonnull RenderType type, int alpha, boolean red) {
        return ignored -> new VertexConsumerWrapper(buffers.getBuffer(type)) {
            @Override
            public VertexConsumer color(int r, int g, int b, int a) {
                return red ? super.color(255, 0, 0, alpha) : super.color(r, g, b, alpha);
            }
        };
    }
}
