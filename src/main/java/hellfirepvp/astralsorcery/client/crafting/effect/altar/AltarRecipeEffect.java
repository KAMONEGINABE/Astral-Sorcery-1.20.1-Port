package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.effect.EffectManager;
import hellfirepvp.astralsorcery.client.effect.EntityVisualFX;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.Random;

/**
 * Base class for visual effects that play on an altar while a recipe is crafting.
 * Subclasses implement {@link #onTick} for per-tick particle spawning,
 * {@link #onRender} for BER geometry rendering, and {@link #onCraftingFinish}
 * for completion celebration effects.
 *
 * <p>All methods are client-only.</p>
 */
@OnlyIn(Dist.CLIENT)
public abstract class AltarRecipeEffect {

    protected static final Random RAND = new Random();
    private static final int PARTICLE_AGE = 40;
    private static final float PARTICLE_ALPHA = 0.85F;

    // Corner pillar offsets by altar tier
    private static final Vec3[] PILLAR_OFFSETS_T2 = {
            new Vec3( 2, 0,  2),
            new Vec3(-2, 0,  2),
            new Vec3( 2, 0, -2),
            new Vec3(-2, 0, -2)
    };
    private static final Vec3[] PILLAR_OFFSETS_T3 = {
            new Vec3( 3, 0,  3),
            new Vec3(-3, 0,  3),
            new Vec3( 3, 0, -3),
            new Vec3(-3, 0, -3)
    };

    /** World-center of the altar block. */
    @Nonnull
    protected static Vec3 altarCenter(@Nonnull BlockEntityAltar altar) {
        return Vec3.atCenterOf(altar.getBlockPos());
    }

    /** Pillar offset for a random corner of this altar tier. */
    @Nonnull
    protected static Vec3 randomPillarOffset(@Nonnull BlockAltar.AltarType tier) {
        Vec3[] offsets = pillarOffsets(tier);
        return offsets[RAND.nextInt(offsets.length)];
    }

    /** Pillar offset for a specific corner index (0-3). */
    @Nonnull
    protected static Vec3 pillarOffset(@Nonnull BlockAltar.AltarType tier, int index) {
        Vec3[] offsets = pillarOffsets(tier);
        return offsets[index % offsets.length];
    }

    protected static int pillarCount(@Nonnull BlockAltar.AltarType tier) {
        return tier == BlockAltar.AltarType.DISCOVERY ? 0 : 4;
    }

    protected static double pillarReach(@Nonnull BlockAltar.AltarType tier) {
        return switch (tier) {
            case ATTUNEMENT -> 2.0;
            case CONSTELLATION, RADIANCE -> 3.0;
            default -> 0.0;
        };
    }

    protected static int pillarHeight(@Nonnull BlockAltar.AltarType tier) {
        return switch (tier) {
            case ATTUNEMENT -> 2;
            case CONSTELLATION, RADIANCE -> 3;
            default -> 0;
        };
    }

    /** The point above the altar that relays send their items to. */
    @Nonnull
    protected static Vec3 focusRelayOffset(@Nonnull BlockAltar.AltarType tier) {
        return tier == BlockAltar.AltarType.RADIANCE ? new Vec3(0, 4.5, 0) : Vec3.ZERO;
    }

    /** A random point on the area between the pillars. */
    @Nonnull
    protected static Vec3 randomGroundPosition(@Nonnull BlockEntityAltar altar, double height) {
        double reach = pillarReach(altar.getAltarType());
        double length = reach * 2 + 1;
        return Vec3.atLowerCornerOf(altar.getBlockPos())
                .add(-reach + RAND.nextFloat() * length, height, -reach + RAND.nextFloat() * length);
    }

    /** A random number between the negative and the positive range. */
    protected static float randomOffset(float range) {
        return RAND.nextFloat() * (RAND.nextBoolean() ? range : -range);
    }

    protected static long getClientTick() {
        return EffectManager.getClientTick();
    }

    /** Spawns a particle that appears and disappears slowly. */
    @Nonnull
    protected static EntityVisualFX particle(@Nonnull Vec3 pos, @Nonnull Color color, float scale) {
        return EffectHelper.sparkle(pos, color, scale, PARTICLE_AGE).setAlphaController(fx ->
                fx.setAlpha(PARTICLE_ALPHA * (1F - Math.abs(1F - fx.getAgeProgress() * 2F))));
    }

    /** Spawns a particle that disappears slowly. */
    @Nonnull
    protected static EntityVisualFX fadingParticle(@Nonnull Vec3 pos, @Nonnull Color color, float scale) {
        return fadingParticle(pos, color, scale, PARTICLE_ALPHA);
    }

    @Nonnull
    protected static EntityVisualFX fadingParticle(@Nonnull Vec3 pos, @Nonnull Color color, float scale,
                                                   float alpha) {
        return EffectHelper.sparkle(pos, color, scale, PARTICLE_AGE).setAlphaController(fx ->
                fx.setAlpha(alpha * (1F - fx.getAgeProgress())));
    }

    /** Spawns a particle that flies from the edge of a circle to its center. */
    @Nonnull
    protected static EntityVisualFX particleInwards(@Nonnull Vec3 center, double angle, double radius, double speed,
                                                    @Nonnull Color color, float scale) {
        Vec3 offset = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        Vec3 motion = offset.scale(-speed);
        return particle(center.add(offset.scale(radius)), color, scale).setMotion(motion.x, motion.y, motion.z);
    }

    private static Vec3[] pillarOffsets(@Nonnull BlockAltar.AltarType tier) {
        return switch (tier) {
            case ATTUNEMENT -> PILLAR_OFFSETS_T2;
            case CONSTELLATION, RADIANCE -> PILLAR_OFFSETS_T3;
            default -> new Vec3[]{ Vec3.ZERO };
        };
    }

    // =========================================================================
    // Abstract interface
    // =========================================================================

    /**
     * Called every client tick while the altar has an active recipe.
     * Spawn particles here using {@link hellfirepvp.astralsorcery.client.effect.EffectHelper}.
     */
    @OnlyIn(Dist.CLIENT)
    public abstract void onTick(@Nonnull BlockEntityAltar altar,
                                 @Nonnull ActiveSimpleAltarRecipe.CraftState state);

    /**
     * Called each render frame from the altar's block entity renderer.
     * Use the PoseStack and MultiBufferSource for geometry (quads, lines).
     * Leave empty if the effect uses only tick-spawned particles.
     */
    @OnlyIn(Dist.CLIENT)
    public abstract void onRender(@Nonnull BlockEntityAltar altar,
                                   @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                                   @Nonnull PoseStack poseStack,
                                   @Nonnull MultiBufferSource bufferSource,
                                   float partialTick,
                                   int packedLight);

    /**
     * Called once when a crafting operation completes (successfully or via upgrade).
     *
     * @param isChaining true if the altar immediately starts another recipe after this one
     */
    @OnlyIn(Dist.CLIENT)
    public abstract void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining);
}
