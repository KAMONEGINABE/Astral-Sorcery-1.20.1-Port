package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.crafting.effect.altar.AltarRecipeEffects;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Renders the effects of the running craft. The radiance altar also shows its focused constellation
 * on the ground and has a star floating above it.
 */
@OnlyIn(Dist.CLIENT)
public class RenderAltar implements BlockEntityRenderer<BlockEntityAltar> {

    private static final Color STAR_COLOR = new Color(0x00, 0xDD, 0xFF);
    private static final int RELAY_INPUT_RAYS = 60;
    private static final int GROUND_PULSE_TICKS = 3000;

    public RenderAltar(@Nonnull BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(@Nonnull BlockEntityAltar altar, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft != null) {
            AltarRecipeEffects.getEffects(craft.getRecipe()).forEach(effect ->
                    effect.onRender(altar, craft.getState(), poseStack, bufferSource, partialTick, packedLight));
        }
        if (altar.getAltarType() == BlockAltar.AltarType.RADIANCE) {
            renderFocusOnGround(altar, poseStack, bufferSource);
            renderStar(altar, partialTick, poseStack, bufferSource);
        }
    }

    private void renderFocusOnGround(@Nonnull BlockEntityAltar altar, @Nonnull PoseStack poseStack,
                                     @Nonnull MultiBufferSource bufferSource) {
        IConstellation focus = altar.getFocusedConstellation();
        Level level = altar.getLevel();
        if (focus == null || level == null) return;

        float halfPulse = GROUND_PULSE_TICKS / 2F;
        float pulse = 1F - Math.abs(halfPulse - altar.getTicksExisted() % GROUND_PULSE_TICKS) / halfPulse;
        float size = 2F * (5.5F + pulse * 1.3F);
        poseStack.pushPose();
        poseStack.translate(0.5, 0.03, 0.5);
        poseStack.mulPose(Axis.XP.rotationDegrees(90F));
        RenderingConstellationUtils.renderConstellation(bufferSource, poseStack, focus, -size / 2F, -size / 2F,
                size / IConstellation.STAR_GRID_WIDTH_HEIGHT,
                0.1F + DayTimeHelper.getCurrentDaytimeDistribution(level) * 0.6F, focus.getConstellationColor());
        poseStack.popPose();
    }

    private void renderStar(@Nonnull BlockEntityAltar altar, float partialTick, @Nonnull PoseStack poseStack,
                            @Nonnull MultiBufferSource bufferSource) {
        long seed = altar.getBlockPos().asLong();
        poseStack.pushPose();
        poseStack.translate(0.5, 4.5, 0.5);
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        int relayInputs = craft == null ? 0 : craft.getRecipe().getRelayInputs().size();
        if (relayInputs > 0) {
            for (int i = 0; i < relayInputs; i++) {
                RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource, STAR_COLOR, seed + i * 20817L,
                        partialTick, 20F, RELAY_INPUT_RAYS / relayInputs);
            }
        } else {
            RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource, Color.WHITE, seed * 31L, partialTick, 15F, 35);
            RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource, STAR_COLOR, seed * 16L, partialTick, 10F, 25);
        }
        if (craft != null) {
            RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource, Color.WHITE, seed * 17L, partialTick, 10F, 10);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(@Nonnull BlockEntityAltar altar) {
        return true;
    }
}
