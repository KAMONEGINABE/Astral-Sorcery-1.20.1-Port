package hellfirepvp.astralsorcery.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.function.Predicate;

/** An animated sprite that faces the camera, and stays until its condition isn't met anymore. */
@OnlyIn(Dist.CLIENT)
public class FXFacingSprite extends EntityVisualFX {

    private final ResourceLocation texture;
    private final int columns;
    private final int rows;
    private final Predicate<FXFacingSprite> condition;

    /** @param columns number of frames next to each other in the texture, which are shown one per tick */
    public FXFacingSprite(double x, double y, double z, @Nonnull ResourceLocation texture, int columns, int rows,
                          @Nonnull Predicate<FXFacingSprite> condition) {
        super(x, y, z);
        this.texture = texture;
        this.columns = columns;
        this.rows = rows;
        this.condition = condition;
        setMaxAge(Integer.MAX_VALUE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!condition.test(this)) {
            setDead();
        }
    }

    @Nonnull
    @Override
    public RenderType getRenderType() {
        return RenderTypesAS.facingSpriteTranslucent(texture);
    }

    @Override
    public void renderEffect(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, float partialTick) {
        int frame = getAge() % (columns * rows);
        float u = (float) (frame % columns) / columns;
        int row = frame / columns;
        float v = (float) row / rows;
        Color color = getColor();
        RenderingUtils.renderFacingQuad(buffer, poseStack, (float) getInterpolatedX(partialTick),
                (float) getInterpolatedY(partialTick), (float) getInterpolatedZ(partialTick), getScaleX(),
                u, v, u + 1F / columns, v + 1F / rows, color.getRed() / 255F, color.getGreen() / 255F,
                color.getBlue() / 255F, getAlpha());
    }
}
