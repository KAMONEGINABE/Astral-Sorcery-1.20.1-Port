package hellfirepvp.astralsorcery.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.common.entity.EntityItemHighlighted;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** A dropped item with rays of light around it. */
@OnlyIn(Dist.CLIENT)
public class RenderEntityItemHighlighted extends ItemEntityRenderer {

    public RenderEntityItemHighlighted(@Nonnull EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@Nonnull ItemEntity entity, float entityYaw, float partialTick,
                       @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers, int packedLight) {
        Color color = entity instanceof EntityItemHighlighted highlighted ? highlighted.getHighlightColor() : null;
        if (color != null) {
            poseStack.pushPose();
            poseStack.translate(0, 0.35, 0);
            RenderingDrawUtils.renderLightRayFan(poseStack, buffers, color, 160420L + entity.getId(), partialTick,
                    16F, 15);
            poseStack.popPose();
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }
}
