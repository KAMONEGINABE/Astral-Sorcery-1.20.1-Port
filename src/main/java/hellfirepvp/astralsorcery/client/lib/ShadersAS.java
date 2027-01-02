package hellfirepvp.astralsorcery.client.lib;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import hellfirepvp.astralsorcery.AstralSorcery;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.util.function.BooleanSupplier;

/** Shaders of this mod. */
@OnlyIn(Dist.CLIENT)
public final class ShadersAS {

    private static final BooleanSupplier SHADER_PACK_IN_USE = findShaderPackCheck();

    @Nullable
    private static ShaderInstance positionColorTex = null;

    private ShadersAS() {}

    public static void register(@Nonnull RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    AstralSorcery.key("position_color_tex"), DefaultVertexFormat.POSITION_COLOR_TEX),
                    shader -> positionColorTex = shader);
        } catch (IOException exc) {
            AstralSorcery.log.error("Could not load shaders, faint effects get cut off.", exc);
        }
    }

    /** Like the shader of the game, but it also draws what is almost invisible. */
    @Nullable
    public static ShaderInstance getPositionColorTex() {
        ShaderInstance shader = positionColorTex;
        // Shader packs only know the shaders of the game, and don't draw anything with others
        return shader == null || SHADER_PACK_IN_USE.getAsBoolean()
                ? GameRenderer.getPositionColorTexShader() : shader;
    }

    @Nonnull
    private static BooleanSupplier findShaderPackCheck() {
        if (!ModList.get().isLoaded("oculus") && !ModList.get().isLoaded("iris")) {
            return () -> false;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            java.lang.reflect.Method inUse = api.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) inUse.invoke(instance);
                } catch (ReflectiveOperationException exc) {
                    return true;
                }
            };
        } catch (ReflectiveOperationException exc) {
            AstralSorcery.log.warn("Could not ask whether a shader pack is in use.", exc);
            return () -> true;
        }
    }
}
