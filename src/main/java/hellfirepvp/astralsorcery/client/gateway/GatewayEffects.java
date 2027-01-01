/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.gateway;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.effect.EntityVisualFX;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityGateway;
import hellfirepvp.astralsorcery.common.util.ColorUtils;
import hellfirepvp.astralsorcery.common.util.data.RandomUtils;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.data.VectorUtils;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The particles of gateways. */
@OnlyIn(Dist.CLIENT)
public final class GatewayEffects {

    /** In ticks; how long it takes to draw the circle around the chosen star. */
    private static final int CIRCLE_TICKS = 40;

    private static final Random RAND = new Random();

    private GatewayEffects() {}

    /** Called every tick for loaded gateways. */
    public static void tick(@Nonnull BlockEntityGateway gateway) {
        if (!gateway.isComplete()) return;
        GatewayUIHandler.INSTANCE.onGatewayTick(gateway);

        Color color = getColor(gateway.getColor());
        Vector3 corner = new Vector3(gateway.getBlockPos());
        for (int i = 0; i < 3; i++) { // Along the edge of the structure
            float along = RAND.nextFloat() * 5F;
            int side = RAND.nextBoolean() ? 5 : 0;
            boolean alongZ = RAND.nextBoolean();
            EffectHelper.sparkle(corner.clone().add(-2, 0.05, -2)
                            .add(alongZ ? side : along, 0, alongZ ? along : side).toVec3(),
                    varyColor(color), 0.25F + RAND.nextFloat() * 0.15F, 30 + RAND.nextInt(30))
                    .setGravity(-1.0E-4F).setAlphaController(GatewayEffects::fadeInAndOut);
        }
        for (int i = 0; i < 2; i++) {
            Vector3 at = new Vector3();
            VectorUtils.applyRandomOffset(at, RAND, 3F);
            at.add(corner).add(0.5, 0, 0.5).setY(corner.getY() + 0.05);
            EffectHelper.sparkle(at.toVec3(), varyColor(color), 0.15F + RAND.nextFloat() * 0.1F, 15 + RAND.nextInt(10))
                    .setGravity(-4.0E-5F).setAlphaController(GatewayEffects::fadeInAndOut);
        }
        if (gateway.isLocked() && gateway.getOwner() != null) {
            Vector3 center = corner.clone().add(0.5, 0.2, 0.5);
            playLock(center, 1.7, RAND.nextInt(5) + 2);
            playLock(center.clone().addY(0.3), 1.1, RAND.nextInt(3) + 1);
        }
    }

    private static void playLock(@Nonnull Vector3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            Vector3 at = VectorUtils.getRandomCirclePosition(center, Vector3.RotAxis.Y_AXIS, radius);
            VectorUtils.applyRandomOffset(at, RAND, 0.05F);
            Color color = RandomUtils.eitherOf(RAND, Color.WHITE, ColorsAS.EFFECT_BLUE_LIGHT, ColorsAS.EFFECT_BLUE_DARK);
            EffectHelper.sparkle(at.toVec3(), color, 0.25F + RAND.nextFloat() * 0.15F, 15 + RAND.nextInt(10))
                    .setAlphaController(fx -> fx.setAlpha((1F - fx.getAgeProgress()) * 0.85F));
        }
    }

    /**
     * Shows that the player is choosing a star: first a circle closes around it, then it comes closer.
     *
     * @param ticks how long they have been looking at it
     */
    static void playFocus(@Nonnull GatewayUI ui, @Nonnull GatewayUI.Entry entry, @Nonnull Vec3 eyes, int ticks) {
        Color color = getColor(entry.node().color());
        Vec3 star = ui.getCenter().add(entry.offset());
        Vector3 direction = new Vector3(star.subtract(eyes));
        if (ticks <= CIRCLE_TICKS) {
            Vector3 center = new Vector3(ui.getCenter().add(entry.offset().scale(0.8)));
            float part = ticks / (float) CIRCLE_TICKS;
            playCircle(center, VectorUtils.getCirclePositions(center, direction.clone().negate(),
                    RAND.nextFloat() * 0.2 + 0.4, RAND.nextInt(6) + 25), part, color);
            List<Vector3> opposite = VectorUtils.getCirclePositions(center, direction,
                    RAND.nextFloat() * 0.2 + 0.4, RAND.nextInt(6) + 25);
            Collections.reverse(opposite);
            playCircle(center, opposite, part, color);
            return;
        }
        Vector3 motion = direction.clone().normalize().multiply(-0.25);
        for (Vector3 at : VectorUtils.getCirclePositions(new Vector3(star), direction,
                RAND.nextFloat() * 0.3 + 0.2, RAND.nextInt(20) + 30)) {
            Vector3 moving = motion.clone().multiply(0.5 + RAND.nextFloat() * 0.5);
            EffectHelper.sparkle(at.toVec3(), varyColor(color), 0.1F, 40)
                    .setMotion(moving.getX(), moving.getY(), moving.getZ())
                    .setAlphaController(GatewayEffects::fadeInAndOut);
        }
    }

    private static void playCircle(@Nonnull Vector3 center, @Nonnull List<Vector3> circle, float part,
                                   @Nonnull Color color) {
        for (Vector3 at : circle.subList(0, Math.min(circle.size(), (int) Math.ceil(circle.size() * part)))) {
            EntityVisualFX particle = EffectHelper.sparkle(at.toVec3(), varyColor(color), 0.08F, 40)
                    .setAlphaController(GatewayEffects::fadeInAndOut);
            if (RAND.nextInt(3) == 0) {
                Vector3 motion = center.clone().subtract(at).normalize().multiply(0.02);
                particle.setMotion(motion.getX(), motion.getY(), motion.getZ())
                        .setAlphaController(fx -> fx.setAlpha(pyramid(fx) * 0.1F));
            }
        }
    }

    private static void fadeInAndOut(@Nonnull EntityVisualFX fx) {
        fx.setAlpha(pyramid(fx) * 0.85F);
    }

    private static float pyramid(@Nonnull EntityVisualFX fx) {
        return 1F - Math.abs(1F - fx.getAgeProgress() * 2F);
    }

    @Nonnull
    private static Color getColor(@Nullable DyeColor color) {
        return ColorUtils.flareColorFromDye(color != null ? color : DyeColor.YELLOW);
    }

    @Nonnull
    private static Color varyColor(@Nonnull Color color) {
        return RandomUtils.eitherOf(RAND, Color.WHITE, color, color.brighter());
    }
}
