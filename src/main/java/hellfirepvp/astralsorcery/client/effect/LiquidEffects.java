package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.client.util.RenderingFluidUtils;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.infusion.ActiveLiquidInfusionRecipe;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityChalice;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.Random;
import java.util.function.Function;

/**
 * Particles of liquids that move around.
 */
@OnlyIn(Dist.CLIENT)
public final class LiquidEffects {

    private static final Random RAND = new Random();
    private static final int INFUSION_PULL_TICKS = 20;
    private static final int CHALICE_PULL_TICKS = 30;
    private static final int ORBIT_ARMS = 4;
    private static final double ORBIT_RADIUS = 2.0;

    private LiquidEffects() {}

    /** Draws the liquid out of the pools and chalices to the item on the infuser. */
    public static void playInfusion(@Nonnull BlockEntityInfuser infuser, @Nonnull ActiveLiquidInfusionRecipe craft) {
        Color color = RenderingFluidUtils.getParticleColor(
                new FluidStack(craft.getRecipe().getLiquidInput(), FluidType.BUCKET_VOLUME));
        BlockPos pos = infuser.getBlockPos();
        Vec3 target = Vec3.atBottomCenterOf(pos).add(0, 1.1, 0);

        for (int i = 0; i < 2; i++) {
            float along = RAND.nextBoolean() ? 0.375F : -0.375F;
            Vec3 edge = Vec3.atBottomCenterOf(pos).add(RAND.nextBoolean()
                    ? new Vec3(along, 0.8, 0) : new Vec3(0, 0.8, along));
            pull(edge.add(randomOffset(0.05)), target, color, 0.1F + RAND.nextFloat() * 0.05F, INFUSION_PULL_TICKS);
        }
        for (int i = 0; i < 7; i++) {
            BlockPos pool = pos.offset(BlockEntityInfuser.LIQUID_OFFSETS.get(
                    RAND.nextInt(BlockEntityInfuser.LIQUID_OFFSETS.size())));
            EffectHelper.sparkle(Vec3.atLowerCornerOf(pool).add(RAND.nextFloat(), 1, RAND.nextFloat()), color,
                    0.1F + RAND.nextFloat() * 0.15F, 30).setMotion(0, 0.03 + RAND.nextFloat() * 0.03, 0);
        }
        for (int arm = 0; arm < ORBIT_ARMS; arm++) {
            double angle = infuser.getTicksExisted() * 0.1 + arm * Math.PI * 2 / ORBIT_ARMS;
            EffectHelper.sparkle(Vec3.atBottomCenterOf(pos).add(Math.cos(angle) * ORBIT_RADIUS,
                    0.3 + Mth.sin(infuser.getTicksExisted() / 15F) * 0.2, Math.sin(angle) * ORBIT_RADIUS),
                    color, 0.2F, 15);
        }
        for (BlockPos chalice : craft.getSupportingChalices()) {
            pull(BlockEntityChalice.getLiquidCenter(chalice).add(randomOffset(0.3)), target, color,
                    0.1F + RAND.nextFloat() * 0.1F, CHALICE_PULL_TICKS);
        }
    }

    /** Drops of the liquid fly off the finished item. */
    public static void playInfusionFinish(@Nonnull BlockPos pos, @Nonnull Fluid fluid) {
        Color color = RenderingFluidUtils.getParticleColor(new FluidStack(fluid, FluidType.BUCKET_VOLUME));
        for (int i = 0; i < 30; i++) {
            Vec3 motion = randomOffset(0.05);
            EffectHelper.sparkle(Vec3.atBottomCenterOf(pos).add(0, 1, 0), color, 0.04F + RAND.nextFloat() * 0.1F, 40)
                    .setMotion(motion.x, motion.y, motion.z);
        }
    }

    /** Sparkles in liquid starlight. */
    public static void playSurface(@Nonnull BlockPos pos, float height, @Nonnull RandomSource random) {
        for (int i = 0; i < 2; i++) {
            if (random.nextInt(3) == 0) {
                EffectHelper.sparkle(Vec3.atLowerCornerOf(pos)
                                .add(random.nextFloat(), height * random.nextFloat(), random.nextFloat()),
                        ColorsAS.ROCK_CRYSTAL, 0.1F + random.nextFloat() * 0.06F, 30);
            }
        }
    }

    /** Shows a trace of the liquid between two points. */
    public static void playLine(@Nonnull Vec3 from, @Nonnull Vec3 to, @Nonnull FluidStack fluid) {
        if (fluid.isEmpty()) return;
        Color color = RenderingFluidUtils.getParticleColor(fluid);
        for (int i = 0; i < 2; i++) {
            along(from, to, 0.1F + RAND.nextFloat() * 0.2F, at -> EffectHelper.sparkle(at, color.brighter(),
                    0.15F + RAND.nextFloat() * 0.25F, 20 + RAND.nextInt(35)));
        }
        along(from, to, 0.25F + RAND.nextFloat() * 0.2F, at -> {
            float size = 0.2F + RAND.nextFloat() * 0.05F;
            return EffectHelper.cube(at, color, size, 4F + RAND.nextFloat() * 6F, 10 + RAND.nextInt(15))
                    .setScaleController(fx -> fx.setScale(size * (1F - fx.getAgeProgress())));
        });
    }

    private static void along(@Nonnull Vec3 from, @Nonnull Vec3 to, double step,
                              @Nonnull Function<Vec3, EntityVisualFX> spawner) {
        double length = from.distanceTo(to);
        for (double at = 0; at < length; at += step) {
            Vec3 motion = Vector3.random().multiply(0.01F).toVec3();
            spawner.apply(from.lerp(to, at / length)).setMotion(motion.x, motion.y, motion.z);
        }
    }

    /** Sprays drops of a liquid out of the ground for a while. */
    public static void playFountain(@Nonnull BlockPos pos, @Nonnull Fluid fluid) {
        Color color = RenderingFluidUtils.getParticleColor(new FluidStack(fluid, FluidType.BUCKET_VOLUME));
        Vec3 at = Vec3.atLowerCornerOf(pos);
        ClientLevel level = Minecraft.getInstance().level;
        float alpha = level == null ? 1F : DayTimeHelper.getCurrentDaytimeDistribution(level);
        EffectManager.getInstance().spawn(new FXSource(at, 40 + RAND.nextInt(30), age -> {
            Vec3 direction = new Vec3(RAND.nextFloat() - 0.5, RAND.nextFloat() * 4, RAND.nextFloat() - 0.5).normalize();
            EffectHelper.cube(at, color, 0.1F + RAND.nextFloat() * 0.05F, 4F + RAND.nextFloat() * 6F,
                            40 + RAND.nextInt(40))
                    .setMotion(direction.x * (0.01 + RAND.nextFloat() * 0.015),
                            direction.y * (0.1 + RAND.nextFloat() * 0.015),
                            direction.z * (0.01 + RAND.nextFloat() * 0.015))
                    .setGravity(0.003F).setAlphaMultiplier(alpha);
        }));
    }

    private static void pull(@Nonnull Vec3 from, @Nonnull Vec3 to, @Nonnull Color color, float scale, int ticks) {
        Vec3 motion = to.subtract(from).scale(1.0 / ticks);
        EffectHelper.sparkle(from, color, scale, ticks).setMotion(motion.x, motion.y, motion.z);
    }

    @Nonnull
    private static Vec3 randomOffset(double range) {
        return new Vec3((RAND.nextDouble() - 0.5) * 2 * range, (RAND.nextDouble() - 0.5) * 2 * range,
                (RAND.nextDouble() - 0.5) * 2 * range);
    }
}
