package hellfirepvp.astralsorcery.client.util;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;

import javax.annotation.Nonnull;

/**
 * Renders item models see-through.
 */
@OnlyIn(Dist.CLIENT)
public record TranslucentBufferSource(@Nonnull MultiBufferSource buffers, float alpha) implements MultiBufferSource {

    @Override
    @Nonnull
    public VertexConsumer getBuffer(@Nonnull RenderType type) {
        return new VertexConsumerWrapper(buffers.getBuffer(Sheets.translucentCullBlockSheet())) {
            @Override
            public VertexConsumer color(int r, int g, int b, int a) {
                return super.color(r, g, b, (int) (a * alpha));
            }
        };
    }
}
