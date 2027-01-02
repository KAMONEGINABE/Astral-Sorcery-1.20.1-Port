/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.data.config.ClientConfig;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import java.util.Random;

/**
 * Adds the constellations the player has discovered to the night sky, at the place they have today.
 */
@OnlyIn(Dist.CLIENT)
public class AstralSkyRenderer {

    @SubscribeEvent
    public void onRenderLevelStage(@Nonnull RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.effects().skyType() == DimensionSpecialEffects.SkyType.NORMAL
                && ClientConfig.CONFIG.hasConstellations(level)) {
            renderConstellations(level, event.getPoseStack(), event.getPartialTick());
        }
    }

    /** The fog gets dark together with the sky. */
    @SubscribeEvent
    public void onFogColor(@Nonnull ViewportEvent.ComputeFogColor event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.effects().skyType() != DimensionSpecialEffects.SkyType.NORMAL
                || !ClientConfig.CONFIG.hasAstralSky(level)) {
            return;
        }
        float brightness = AstralSky.getEclipseBrightness(level);
        event.setRed(event.getRed() * brightness);
        event.setGreen(event.getGreen() * brightness);
        event.setBlue(event.getBlue() * brightness);
    }

    private void renderConstellations(@Nonnull ClientLevel level, @Nonnull PoseStack poseStack, float partialTick) {
        WorldContext ctx = SkyHandler.getContext(level);
        int dayLength = CommonConfig.CONFIG.dayLength.get();
        float brightness = level.getStarBrightness(partialTick) * (1F - level.getRainLevel(partialTick));
        if (ctx == null || brightness <= 0F || Math.floorMod(level.getDayTime(), dayLength) < dayLength / 2F) {
            return;
        }

        poseStack.pushPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(180F)); // The positions are given upside down
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);

        Random flicker = ctx.getRandom();
        PlayerProgress progress = ResearchHelper.getClientProgress();
        ctx.getActiveCelestialsHandler().getCurrentRenderPositions().forEach((cst, position) -> {
            if (progress.hasDiscovered(cst.getRegistryName())) {
                RenderingConstellationUtils.renderConstellationSky(poseStack, cst, position,
                        () -> RenderingConstellationUtils.conCFlicker(ClientScheduler.getClientTick(), partialTick,
                                10 + flicker.nextInt(5)) * brightness * 1.25F);
            }
        });

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        poseStack.popPose();
    }
}
