/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Block entity renderer for collector crystals (rock crystal and celestial).
 *
 * <p>The crystal itself is the block model. This only adds the light rays that surround a
 * crystal with a view of the sky, plus a second set in the constellation's color once the
 * crystal is enhanced by its multiblock.</p>
 */
@OnlyIn(Dist.CLIENT)
public class RenderCollectorCrystal implements BlockEntityRenderer<BlockEntityCollectorCrystal> {

    private static final long CONSTELLATION_RAY_SEED = 0x54FF129A4B11C382L;
    private static final float RAY_SCALE = 24F;
    private static final int RAY_COUNT = 12;

    public RenderCollectorCrystal(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntityCollectorCrystal crystal,
                        float partialTick,
                        @Nonnull PoseStack poseStack,
                        @Nonnull MultiBufferSource bufferSource,
                        int packedLight,
                        int packedOverlay) {
        if (!crystal.hasSkyAccess()) {
            return;
        }
        long seed = Mth.getSeed(crystal.getBlockPos());

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);

        RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource,
                crystal.isCelestial() ? ColorsAS.CELESTIAL_CRYSTAL : ColorsAS.ROCK_CRYSTAL,
                seed, partialTick, RAY_SCALE, RAY_COUNT);

        IWeakConstellation constellation = crystal.getAttunedConstellation();
        if (crystal.isEnhanced() && constellation != null) {
            RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource,
                    constellation.getConstellationColor(),
                    seed ^ CONSTELLATION_RAY_SEED, partialTick, RAY_SCALE, RAY_COUNT);
        }

        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(@Nonnull BlockEntityCollectorCrystal crystal) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
