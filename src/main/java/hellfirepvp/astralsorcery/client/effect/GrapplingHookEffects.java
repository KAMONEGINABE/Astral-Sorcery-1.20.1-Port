package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.entity.EntityGrapplingHook;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** What is left of the rope when a hook hits nothing. */
@OnlyIn(Dist.CLIENT)
public final class GrapplingHookEffects {

    private GrapplingHookEffects() {}

    public static void playDespawn(@Nonnull EntityGrapplingHook hook) {
        RandomSource random = hook.level().getRandom();
        for (Vec3 pos : hook.buildLine(1F)) {
            if (!random.nextBoolean()) continue;
            EffectHelper.sparkle(hook.position().add(pos),
                            random.nextBoolean() ? Color.WHITE : ColorsAS.DEFAULT_GENERIC_PARTICLE,
                            0.3F + random.nextFloat() * 0.3F, 25 + random.nextInt(20))
                    .setMotion(motion(random), motion(random), motion(random));
        }
    }

    private static double motion(@Nonnull RandomSource random) {
        return (random.nextDouble() - 0.5) * 0.01;
    }
}
