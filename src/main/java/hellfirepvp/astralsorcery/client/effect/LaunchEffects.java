package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** A swarm of sparkles in the way of someone that is launched with the blink wand. */
@OnlyIn(Dist.CLIENT)
public final class LaunchEffects {

    private static final int AMOUNT = 300;

    private LaunchEffects() {}

    public static void play(@Nonnull Entity entity, float strength) {
        RandomSource random = RandomSource.create();
        Vec3 look = entity.getLookAngle();
        Vec3 origin = entity.position().add(0, entity.getBbHeight(), 0);
        Vec3 motion = look.scale(-0.4 * strength);
        Vector3 axis = new Vector3(look.x, look.y, look.z);
        Vector3 side = axis.clone().perpendicular().normalize().multiply(6F);
        for (int i = 0; i < AMOUNT; i++) {
            Vector3 offset = side.clone().rotate(random.nextFloat() * Math.PI * 2, axis)
                    .multiply(0.5F + random.nextFloat());
            Vec3 at = origin.add(look.scale(strength * 18 * (0.5 + random.nextFloat() * 2)))
                    .add(offset.getX(), offset.getY(), offset.getZ());
            boolean white = random.nextBoolean();
            EffectHelper.sparkle(at, white ? Color.WHITE : ColorsAS.CONSTELLATION_VICIO,
                            white ? 0.3F + random.nextFloat() * 0.15F : 0.7F + random.nextFloat() * 0.35F,
                            20 + random.nextInt(15))
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }
}
