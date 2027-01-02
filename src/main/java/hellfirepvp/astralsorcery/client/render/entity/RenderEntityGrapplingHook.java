package hellfirepvp.astralsorcery.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.client.effect.EffectManager;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.lib.SpritesAS;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.resource.SpriteSheetResource;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.common.entity.EntityGrapplingHook;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.Tuple;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** The hook and a rope of light to whoever threw it. */
@OnlyIn(Dist.CLIENT)
public class RenderEntityGrapplingHook extends EntityRenderer<EntityGrapplingHook> {

    private static final ResourceLocation ROPE_TEXTURE =
            AstralSorcery.key("textures/effect/particle_large.png");
    private static final float HOOK_SIZE = 0.65F;
    private static final float ROPE_SIZE = 0.15F;

    public RenderEntityGrapplingHook(@Nonnull EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@Nonnull EntityGrapplingHook entity, float entityYaw, float partialTick,
                       @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers, int packedLight) {
        float alpha = entity.isDespawning() ? Mth.clamp(0.5F - entity.getDespawnProgress(partialTick), 0F, 1F) : 1F;
        if (alpha <= 0F) {
            return;
        }
        SpriteSheetResource sprite = SpritesAS.SPR_GRAPPLING_HOOK;
        Tuple<Float, Float> uv = sprite.getUVOffset(EffectManager.getClientTick() + entity.tickCount);
        RenderingUtils.renderFacingQuad(
                buffers.getBuffer(RenderTypesAS.facingSpriteTranslucent(TexturesAS.TEX_GRAPPLING_HOOK.getKey())),
                poseStack, 0F, 0F, 0F, HOOK_SIZE, uv.getA(), uv.getB(),
                uv.getA() + sprite.getULength(), uv.getB() + sprite.getVLength(), 1F, 1F, 1F, alpha);

        VertexConsumer rope = buffers.getBuffer(RenderTypesAS.facingSprite(ROPE_TEXTURE));
        for (Vec3 pos : entity.buildLine(partialTick)) {
            RenderingUtils.renderFacingQuad(rope, poseStack, (float) pos.x, (float) pos.y, (float) pos.z,
                    ROPE_SIZE, 50F / 255F, 40F / 255F, 180F / 255F, alpha * 0.8F);
        }
    }

    @Nonnull
    @Override
    public ResourceLocation getTextureLocation(@Nonnull EntityGrapplingHook entity) {
        return TexturesAS.TEX_GRAPPLING_HOOK.getKey();
    }
}
