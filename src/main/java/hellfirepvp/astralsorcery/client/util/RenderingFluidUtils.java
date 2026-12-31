package hellfirepvp.astralsorcery.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import org.joml.Vector3f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/**
 * Renders fluids with their own texture.
 */
@OnlyIn(Dist.CLIENT)
public final class RenderingFluidUtils {

    private static final int WHITE = 0xFFFFFF;

    private RenderingFluidUtils() {}

    @Nonnull
    public static TextureAtlasSprite getSprite(@Nonnull FluidStack fluid) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(IClientFluidTypeExtensions.of(fluid.getFluid()).getStillTexture(fluid));
    }

    /** The color the texture is tinted with. */
    @Nonnull
    public static Color getTint(@Nonnull FluidStack fluid) {
        return new Color(IClientFluidTypeExtensions.of(fluid.getFluid()).getTintColor(fluid));
    }

    /** The color the fluid looks like, for particles. */
    @Nonnull
    public static Color getParticleColor(@Nonnull FluidStack fluid) {
        Color tint = getTint(fluid);
        if ((tint.getRGB() & WHITE) != WHITE) {
            return tint;
        }
        return new Color(fluid.getFluid().defaultFluidState().createLegacyBlock()
                .getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col);
    }

    /** Renders the surface of a fluid around the current position. */
    public static void renderSurface(@Nonnull FluidStack fluid, float radius, @Nonnull PoseStack poseStack,
                                     @Nonnull MultiBufferSource bufferSource, int packedLight) {
        TextureAtlasSprite sprite = getSprite(fluid);
        int light = getLight(fluid, packedLight);
        float textureRadius = Math.min(radius, 0.5F) * 16F;
        renderFace(getBuffer(bufferSource), poseStack, sprite, getTint(fluid), light, new Vector3f(0, 1, 0),
                8F - textureRadius, 8F + textureRadius,
                new Vector3f(-radius, 0, -radius), new Vector3f(-radius, 0, radius),
                new Vector3f(radius, 0, radius), new Vector3f(radius, 0, -radius));
    }

    /** Renders a cube of a fluid around the current position. */
    public static void renderCube(@Nonnull FluidStack fluid, float size, @Nonnull PoseStack poseStack,
                                  @Nonnull MultiBufferSource bufferSource, int packedLight) {
        TextureAtlasSprite sprite = getSprite(fluid);
        Color tint = getTint(fluid);
        VertexConsumer buffer = getBuffer(bufferSource);
        int light = getLight(fluid, packedLight);
        float half = size / 2F;
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                // Both other axes in an order that has the face look outwards
                int first = (axis + (side > 0 ? 1 : 2)) % 3;
                int second = (axis + (side > 0 ? 2 : 1)) % 3;
                Vector3f normal = new Vector3f().setComponent(axis, side);
                Vector3f[] corners = new Vector3f[4];
                for (int i = 0; i < corners.length; i++) {
                    corners[i] = new Vector3f().setComponent(axis, side * half)
                            .setComponent(first, i == 1 || i == 2 ? half : -half)
                            .setComponent(second, i >= 2 ? half : -half);
                }
                renderFace(buffer, poseStack, sprite, tint, light, normal, 8F - half * 16F, 8F + half * 16F, corners);
            }
        }
    }

    private static VertexConsumer getBuffer(@Nonnull MultiBufferSource bufferSource) {
        return bufferSource.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
    }

    private static int getLight(@Nonnull FluidStack fluid, int packedLight) {
        int block = Math.max(LightTexture.block(packedLight), fluid.getFluid().getFluidType().getLightLevel(fluid));
        return LightTexture.pack(block, LightTexture.sky(packedLight));
    }

    private static void renderFace(@Nonnull VertexConsumer buffer, @Nonnull PoseStack poseStack,
                                   @Nonnull TextureAtlasSprite sprite, @Nonnull Color color, int light,
                                   @Nonnull Vector3f normal, float minTexture, float maxTexture,
                                   @Nonnull Vector3f... corners) {
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < corners.length; i++) {
            Vector3f corner = corners[i];
            buffer.vertex(pose.pose(), corner.x, corner.y, corner.z)
                    .color(color.getRed(), color.getGreen(), color.getBlue(), 255)
                    .uv(sprite.getU(i == 1 || i == 2 ? maxTexture : minTexture),
                            sprite.getV(i >= 2 ? maxTexture : minTexture))
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(pose.normal(), normal.x, normal.y, normal.z)
                    .endVertex();
        }
    }

    /** Renders an item that floats like a dropped one, around the current position. */
    public static void renderFloatingItem(@Nonnull ItemStack stack, float time, @Nonnull PoseStack poseStack,
                                          @Nonnull MultiBufferSource bufferSource, int packedLight,
                                          @Nullable Level level) {
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        poseStack.pushPose();
        poseStack.translate(0, Mth.sin(time / 10F) * 0.1F + 0.1F, 0);
        poseStack.mulPose(Axis.YP.rotation(time / 20F));
        renderer.renderStatic(stack, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, poseStack,
                bufferSource, level, 0);
        poseStack.popPose();
    }
}
