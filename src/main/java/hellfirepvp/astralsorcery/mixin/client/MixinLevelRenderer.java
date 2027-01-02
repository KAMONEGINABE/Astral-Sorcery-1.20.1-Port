/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.sky.AstralSky;
import hellfirepvp.astralsorcery.common.data.config.ClientConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * Renders the sky of this mod where the game would render its own. Dimensions that bring their own sky, and
 * situations in which the sky is hidden, never get here.
 */
@OnlyIn(Dist.CLIENT)
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {

    @Shadow
    @Nullable
    private ClientLevel level;

    @Inject(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSkyColor(Lnet/minecraft/world/phys/Vec3;F)"
                    + "Lnet/minecraft/world/phys/Vec3;"), cancellable = true)
    public void astralSorcery$renderSky(PoseStack poseStack, Matrix4f projection, float partialTick, Camera camera,
                                        boolean isFoggy, Runnable skyFog, CallbackInfo ci) {
        if (level != null && ClientConfig.CONFIG.hasAstralSky(level)) {
            AstralSky.render(level, poseStack, projection, partialTick, camera, skyFog);
            ci.cancel();
        }
    }
}
