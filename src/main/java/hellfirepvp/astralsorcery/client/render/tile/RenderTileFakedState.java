/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.client.util.TintedVertexConsumer;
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

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * BER for blocks that display a ghost (faked) block state — TranslucentBlock and
 * VanishingBlock. Renders the stored {@link BlockEntityFakedState#getFakedState()} at
 * 50% alpha tinted with {@link BlockEntityFakedState#getOverlayColor()}.
 *
 * <p>Uses a VertexConsumer wrapper that intercepts the color channel and applies
 * the overlay tint, then routes all vertices through {@link RenderType#translucent()}.
 * This avoids the ObserverLib dependency from 1.16.</p>
 */
@OnlyIn(Dist.CLIENT)
public class RenderTileFakedState implements BlockEntityRenderer<BlockEntityFakedState> {

    public RenderTileFakedState(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntityFakedState tile, float partialTick,
                       @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {
        BlockState fakedState = tile.getFakedState();
        if (fakedState.is(Blocks.AIR)) return;

        Color overlay = tile.getOverlayColor();
        VertexConsumer translucentConsumer = bufferSource.getBuffer(RenderType.translucent());
        TintedVertexConsumer tinted = new TintedVertexConsumer(translucentConsumer, overlay, 0.5F);

        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                fakedState, poseStack,
                (renderType) -> tinted,   // MultiBufferSource lambda: always route to our tinted consumer
                packedLight, packedOverlay,
                net.minecraftforge.client.model.data.ModelData.EMPTY, RenderType.translucent());
    }
}
