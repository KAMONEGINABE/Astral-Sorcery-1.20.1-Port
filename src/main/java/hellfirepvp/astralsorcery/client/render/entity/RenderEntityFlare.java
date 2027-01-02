/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.common.entity.EntityFlare;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** An animated, glowing sprite. */
@OnlyIn(Dist.CLIENT)
public class RenderEntityFlare extends EntityRenderer<EntityFlare> {

    private static final ResourceLocation TEXTURE = AstralSorcery.key("textures/effect/entity_flare.png");
    private static final int COLUMNS = 8;
    private static final int ROWS = 6;
    private static final float SIZE = 0.45F;

    public RenderEntityFlare(@Nonnull EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@Nonnull EntityFlare entity, float entityYaw, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource buffers, int packedLight) {
        if (entity.isAlive()) {
            int frame = entity.tickCount % (COLUMNS * ROWS);
            float u = (float) (frame % COLUMNS) / COLUMNS;
            int row = frame / COLUMNS;
            float v = (float) row / ROWS;
            RenderingUtils.renderFacingQuad(buffers.getBuffer(RenderTypesAS.facingSpriteTranslucent(TEXTURE)), poseStack,
                    0, entity.getBbHeight() / 2, 0, SIZE, u, v, u + 1F / COLUMNS, v + 1F / ROWS, 1F, 1F, 1F, 1F);
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Nonnull
    @Override
    public ResourceLocation getTextureLocation(@Nonnull EntityFlare entity) {
        return TEXTURE;
    }
}
