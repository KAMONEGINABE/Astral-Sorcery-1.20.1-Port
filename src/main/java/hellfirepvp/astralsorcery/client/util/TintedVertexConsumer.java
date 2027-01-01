/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.util;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Passes vertices on in another color. */
@OnlyIn(Dist.CLIENT)
public final class TintedVertexConsumer implements VertexConsumer {

    private final VertexConsumer delegate;
    private final float tintR, tintG, tintB, alpha;

    public TintedVertexConsumer(@Nonnull VertexConsumer delegate, @Nonnull Color tint, float alpha) {
        this.delegate = delegate;
        this.tintR = tint.getRed() / 255F;
        this.tintG = tint.getGreen() / 255F;
        this.tintB = tint.getBlue() / 255F;
        this.alpha = alpha;
    }

    // --- builder delegates ---

    @Override @Nonnull
    public VertexConsumer vertex(double x, double y, double z) {
        delegate.vertex(x, y, z); return this;
    }

    @Override @Nonnull
    public VertexConsumer color(int r, int g, int b, int a) {
        delegate.color(
                (int) (r * tintR),
                (int) (g * tintG),
                (int) (b * tintB),
                (int) (a * alpha));
        return this;
    }

    @Override @Nonnull
    public VertexConsumer uv(float u, float v) {
        delegate.uv(u, v); return this;
    }

    @Override @Nonnull
    public VertexConsumer overlayCoords(int u, int v) {
        delegate.overlayCoords(u, v); return this;
    }

    @Override @Nonnull
    public VertexConsumer uv2(int u, int v) {
        delegate.uv2(u, v); return this;
    }

    @Override @Nonnull
    public VertexConsumer normal(float x, float y, float z) {
        delegate.normal(x, y, z); return this;
    }

    @Override
    public void endVertex() {
        delegate.endVertex();
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        delegate.defaultColor(
                (int) (r * tintR), (int) (g * tintG),
                (int) (b * tintB), (int) (a * alpha));
    }

    @Override
    public void unsetDefaultColor() {
        delegate.unsetDefaultColor();
    }
}
