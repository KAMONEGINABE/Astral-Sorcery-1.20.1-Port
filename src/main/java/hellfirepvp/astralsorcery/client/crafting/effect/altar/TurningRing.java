package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import hellfirepvp.astralsorcery.client.effect.EffectManager;
import hellfirepvp.astralsorcery.client.effect.EntityVisualFX;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.util.Random;

/** A ring of particles that tilts from one random direction to the next. */
@OnlyIn(Dist.CLIENT)
final class TurningRing {

    private static final Random RAND = new Random();
    private static final int MAX_TURN_TICKS = 55;

    private final float size;
    private Vector3 previousAxis = Vector3.positiveYRandom();
    private Vector3 nextAxis = Vector3.positiveYRandom();
    private long turnStart = EffectManager.getClientTick();
    private long turnEnd = turnStart + RAND.nextInt(MAX_TURN_TICKS);

    TurningRing(float size) {
        this.size = size;
    }

    /** Moves the particle with the ring around the point that it would be at without it. */
    void attach(@Nonnull EntityVisualFX fx) {
        double angle = RAND.nextFloat() * 2 * Math.PI;
        float distance = size * (0.9F + RAND.nextFloat() * 0.2F);
        Vec3 drift = new Vec3(fx.getMotionX(), fx.getMotionY(), fx.getMotionZ());
        Vec3[] center = {new Vec3(fx.getPosX(), fx.getPosY(), fx.getPosZ())};
        Vec3 start = center[0].add(getOffset(angle, distance));
        fx.setPosition(start.x, start.y, start.z);
        fx.setMotionController(particle -> {
            center[0] = center[0].add(drift);
            Vec3 motion = center[0].add(getOffset(angle, distance))
                    .subtract(particle.getPosX(), particle.getPosY(), particle.getPosZ());
            particle.setMotion(motion.x, motion.y, motion.z);
        });
    }

    @Nonnull
    private Vec3 getOffset(double angle, float distance) {
        Vector3 axis = getAxis();
        return axis.clone().perpendicular().normalize().multiply(distance).rotate(angle, axis).toVec3();
    }

    @Nonnull
    private Vector3 getAxis() {
        long tick = EffectManager.getClientTick();
        if (tick >= turnEnd) {
            previousAxis = nextAxis;
            nextAxis = Vector3.positiveYRandom();
            turnStart = tick;
            turnEnd = tick + RAND.nextInt(MAX_TURN_TICKS);
        }
        double part = turnEnd <= turnStart ? 1 : Mth.clamp((double) (tick - turnStart) / (turnEnd - turnStart), 0, 1);
        double turned = Mth.clamp(Math.atan(20 * part - 10) / 2.9423 + 0.5, 0, 1);
        return new Vector3(Mth.lerp(turned, previousAxis.getX(), nextAxis.getX()),
                Mth.lerp(turned, previousAxis.getY(), nextAxis.getY()),
                Mth.lerp(turned, previousAxis.getZ(), nextAxis.getZ()));
    }
}
