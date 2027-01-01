/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityFakedState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Draws the block that is imitated half transparent and in the color of the {@link BlockEntityFakedState}. */
@OnlyIn(Dist.CLIENT)
public class RenderTileFakedState implements BlockEntityRenderer<BlockEntityFakedState> {

    public RenderTileFakedState(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntityFakedState tile, float partialTick,
                       @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {
        BlockState fakedState = tile.getFakedState();
        if (fakedState.is(Blocks.AIR)) return;

        Color color = tile.getOverlayColor();
        VertexConsumer colored = new VertexConsumerWrapper(
                bufferSource.getBuffer(RenderType.translucentMovingBlock())) {
            @Override
            public VertexConsumer color(int r, int g, int b, int a) {
                parent.color(color.getRed(), color.getGreen(), color.getBlue(), 128);
                return this;
            }
        };
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                fakedState, poseStack,
                renderType -> colored,
                packedLight, packedOverlay,
                ModelData.EMPTY, RenderType.translucentMovingBlock());
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
