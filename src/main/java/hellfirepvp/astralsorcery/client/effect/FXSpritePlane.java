package hellfirepvp.astralsorcery.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import java.util.function.BooleanSupplier;

/** An animated picture that lies on the ground for as long as the condition is met. */
public class FXSpritePlane extends EntityVisualFX {

    private static final int ANIMATION_TICKS = 40;

    private final ResourceLocation texture;
    private final int columns;
    private final int rows;
    private final BooleanSupplier condition;
    private float rotation = 25F;

    /** @param columns number of frames next to each other in the texture, all frames are shown every 40 ticks */
    public FXSpritePlane(@Nonnull Vec3 pos, @Nonnull ResourceLocation texture, int columns, int rows,
                         @Nonnull BooleanSupplier condition) {
        super(pos.x, pos.y, pos.z);
        this.texture = texture;
        this.columns = columns;
        this.rows = rows;
        this.condition = condition;
        setMaxAge(Integer.MAX_VALUE);
    }

    @Nonnull
    public FXSpritePlane setRotation(float degrees) {
        this.rotation = degrees;
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        if (!condition.getAsBoolean()) {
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
        poseStack.pushPose();
        poseStack.translate(getInterpolatedX(partialTick), getInterpolatedY(partialTick),
                getInterpolatedZ(partialTick));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation + 45F));
        Matrix4f matrix = poseStack.last().pose();
        // The scale is the distance to the corners
        float half = getScaleX() / Mth.SQRT_OF_TWO;
        int color = FastColor.ARGB32.color((int) (getAlpha() * 255F), getColor().getRed(), getColor().getGreen(),
                getColor().getBlue());
        int frames = columns * rows;
        int frame = (int) ((getAge() % ANIMATION_TICKS + partialTick) / ANIMATION_TICKS * frames) % frames;
        float u = (float) (frame % columns) / columns;
        int row = frame / columns;
        float v = (float) row / rows;
        float uEnd = u + 1F / columns;
        float vEnd = v + 1F / rows;
        buffer.vertex(matrix, -half, 0, -half).color(color).uv(u, v).endVertex();
        buffer.vertex(matrix, -half, 0, half).color(color).uv(u, vEnd).endVertex();
        buffer.vertex(matrix, half, 0, half).color(color).uv(uEnd, vEnd).endVertex();
        buffer.vertex(matrix, half, 0, -half).color(color).uv(uEnd, v).endVertex();
        poseStack.popPose();
    }
}
