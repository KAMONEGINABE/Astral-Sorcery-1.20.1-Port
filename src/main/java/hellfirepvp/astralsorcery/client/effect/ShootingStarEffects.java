package hellfirepvp.astralsorcery.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.common.entity.EntityShootingStar;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** The glowing head of shooting stars and the trail behind them. */
@OnlyIn(Dist.CLIENT)
public final class ShootingStarEffects {

    private ShootingStarEffects() {}

    public static void play(@Nonnull EntityShootingStar star) {
        RandomSource random = star.level().getRandom();
        Vec3 pos = star.position();
        for (int i = 0; i < 4; i++) {
            if (random.nextFloat() > 0.75F) continue;
            Vec3 motion = star.getDeltaMovement().scale(random.nextFloat() * -0.6)
                    .add((random.nextFloat() - 0.5) * 0.016, 0, (random.nextFloat() - 0.5) * 0.016);
            spawn(pos, Color.WHITE, 1.2F + random.nextFloat() * 0.5F, 0.85F, 90 + random.nextInt(40))
                    .setMotion(motion.x, motion.y, motion.z);
        }
        float scale = 4F + random.nextFloat() * 3F;
        int maxAge = 5 + random.nextInt(2);
        Color color = Color.getHSBColor(RandomSource.create(star.getEffectSeed()).nextFloat(), 1F, 1F);
        spawn(pos, color, scale, 1F, maxAge);
        spawn(pos, Color.WHITE, scale * 0.6F, 1F, Math.round(maxAge * 1.5F));
    }

    @Nonnull
    private static EntityVisualFX spawn(@Nonnull Vec3 pos, @Nonnull Color color, float scale, float alpha, int maxAge) {
        EntityVisualFX particle = new DistantParticle(pos);
        particle.setColor(color).setScale(scale).setAlpha(alpha).setMaxAge(maxAge)
                .setScaleController(fx -> fx.setScale(scale * (1F - fx.getAgeProgress())))
                .setAlphaController(fx -> fx.setAlpha(alpha * (1F - fx.getAgeProgress())));
        return EffectManager.getInstance().spawn(particle);
    }

    /** Is drawn closer and smaller when it is far away, so that it stays visible. */
    private static final class DistantParticle extends FXParticle {

        private static final double MAX_DISTANCE = 96;

        private DistantParticle(@Nonnull Vec3 pos) {
            super(pos.x, pos.y, pos.z);
        }

        @Override
        public void renderEffect(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, float partialTick) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 pos = new Vec3(getInterpolatedX(partialTick), getInterpolatedY(partialTick),
                    getInterpolatedZ(partialTick));
            Vec3 offset = pos.subtract(camera);
            double closer = Math.min(1, MAX_DISTANCE / Math.max(offset.length(), 0.01));
            Vec3 at = camera.add(offset.scale(closer));
            RenderingUtils.renderFacingQuad(buffer, poseStack, (float) at.x, (float) at.y, (float) at.z,
                    (float) (getScaleX() * closer), getColor().getRed() / 255F, getColor().getGreen() / 255F,
                    getColor().getBlue() / 255F, getAlpha());
        }
    }
}
