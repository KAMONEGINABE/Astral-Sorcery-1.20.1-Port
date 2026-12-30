/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * The beam along a link of the starlight network: three crossed, animated strips that keep their
 * brightness over the full distance, unlike {@link FXLightbeam}, which fades out towards its end.
 */
@OnlyIn(Dist.CLIENT)
public class FXStarlightBeam extends EntityVisualFX {

    /** The beam texture is a sprite sheet of animation frames laid out in this grid. */
    private static final int SHEET_COLS = 16;
    private static final int SHEET_ROWS = 4;
    private static final int STRIPS = 3;
    private static final float HALF_WIDTH = 0.4F;

    private final Vec3 aim;

    public FXStarlightBeam(@Nonnull Vec3 from, @Nonnull Vec3 to) {
        super(from.x, from.y, from.z);
        this.aim = to.subtract(from);
    }

    @Override
    @Nonnull
    public RenderType getRenderType() {
        return RenderTypesAS.EFFECT_FX_STARLIGHT_BEAM;
    }

    @Override
    public void renderEffect(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, float partialTick) {
        if (aim.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 axis = aim.normalize();
        Vec3 side = axis.cross(Math.abs(axis.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 up = axis.cross(side);

        int frame = getAge() % (SHEET_COLS * SHEET_ROWS);
        int column = frame % SHEET_COLS;
        int row = frame / SHEET_COLS;
        float u = (float) column / SHEET_COLS;
        float v = (float) row / SHEET_ROWS;
        float uEnd = u + 1F / SHEET_COLS;
        float vEnd = v + 1F / SHEET_ROWS;

        // Fade the color instead of the alpha. The result is the same with additive blending, but the
        // vanilla shader discards low alpha values, which would cut off the soft edges of the beam.
        Color color = getColor();
        float r = color.getRed() / 255F * getAlpha();
        float g = color.getGreen() / 255F * getAlpha();
        float b = color.getBlue() / 255F * getAlpha();

        poseStack.pushPose();
        poseStack.translate(getPosX(), getPosY(), getPosZ());
        Matrix4f matrix = poseStack.last().pose();
        for (int i = 0; i < STRIPS; i++) {
            double angle = Math.PI * 2 * i / STRIPS;
            Vec3 edge = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(HALF_WIDTH);
            vertex(buffer, matrix, aim.subtract(edge), r, g, b, u, vEnd);
            vertex(buffer, matrix, aim.add(edge), r, g, b, uEnd, vEnd);
            vertex(buffer, matrix, edge, r, g, b, uEnd, v);
            vertex(buffer, matrix, edge.reverse(), r, g, b, u, v);
        }
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3 pos,
                               float r, float g, float b, float u, float v) {
        RenderingUtils.vertex(buffer, matrix, (float) pos.x, (float) pos.y, (float) pos.z, r, g, b, 1F, u, v);
    }
}
