package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRefractionTable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/** What rises from the crystals of a refraction table. */
@OnlyIn(Dist.CLIENT)
public final class RefractionTableEffects {

    private static final List<Color> COLORS = ColorsAS.getRefractionTableColors();
    private static final int CRYSTALS_PER_SIDE = COLORS.size() / 2;

    private RefractionTableEffects() {}

    public static void playAmbient(@Nonnull BlockPos pos, @Nonnull RandomSource random) {
        for (int i = 0; i < random.nextInt(3); i++) {
            int crystal = random.nextInt(COLORS.size());
            EffectHelper.sparkle(getCrystal(pos, crystal, random), COLORS.get(crystal),
                    0.15F + random.nextFloat() * 0.1F, 35 + random.nextInt(30));
        }
    }

    public static void playWorking(@Nonnull BlockEntityRefractionTable table, @Nonnull RandomSource random) {
        BlockPos pos = table.getBlockPos();
        int crystal = random.nextInt(COLORS.size());
        Color color = COLORS.get(crystal);
        Vec3 from = getCrystal(pos, crystal, random);
        EffectHelper.sparkle(from, color, 0.15F + random.nextFloat() * 0.1F, 30 + random.nextInt(30))
                .setGravity(-0.002F);
        if (random.nextFloat() < table.getRunProgress() * 2F) {
            Vec3 target = Vec3.atBottomCenterOf(pos).add(0, 0.9, 0);
            EffectHelper.lightning(from, target, color, 6, 0.12F, 6);
            Vec3 motion = target.subtract(from).normalize().scale(0.05 * random.nextFloat());
            EffectHelper.sparkle(from, color, 0.15F + random.nextFloat() * 0.1F, 45)
                    .setMotion(motion.x, motion.y, motion.z);
        }
        if (random.nextInt(3) == 0) {
            EffectHelper.lightbeam(from, from.add(0, 0.56 + random.nextFloat() * 0.2, 0), color, 0.25F, 64);
        }
        if (random.nextInt(4) == 0) {
            Color beam = switch (random.nextInt(3)) {
                case 0 -> ColorsAS.CONSTELLATION_TYPE_MAJOR;
                case 1 -> ColorsAS.CONSTELLATION_TYPE_WEAK;
                default -> ColorsAS.CONSTELLATION_TYPE_MINOR;
            };
            Vec3 start = Vec3.atLowerCornerOf(pos).add(0.1 + random.nextFloat() * 0.8, 0.8,
                    0.1 + random.nextFloat() * 0.8);
            EffectHelper.lightbeam(start, start.add(0, 1 + random.nextFloat() * 0.5, 0), beam, 0.5F,
                    25 + random.nextInt(5));
        }
    }

    @Nonnull
    private static Vec3 getCrystal(@Nonnull BlockPos pos, int crystal, @Nonnull RandomSource random) {
        double side = crystal >= CRYSTALS_PER_SIDE ? 1.5 : 0;
        return Vec3.atLowerCornerOf(pos).add(-0.3125 + side + random.nextFloat() * 0.1, 1.505,
                -0.1875 + crystal % CRYSTALS_PER_SIDE * 0.25 + random.nextFloat() * 0.1);
    }
}
