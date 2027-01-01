/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.util.TintedVertexConsumer;
import hellfirepvp.astralsorcery.common.entity.EntitySpectralTool;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** The glowing, translucent copy of a tool, pointing where it flies. */
@OnlyIn(Dist.CLIENT)
public class RenderEntitySpectralTool extends EntityRenderer<EntitySpectralTool> {

    public RenderEntitySpectralTool(@Nonnull EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@Nonnull EntitySpectralTool entity, float entityYaw, float partialTick,
                       @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers, int packedLight) {
        ItemStack stack = entity.getToolItem();
        if (stack.isEmpty() || !entity.isAlive()) return;
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw - 90F));
        if (stack.getItem() instanceof AxeItem) {
            poseStack.mulPose(Axis.XP.rotationDegrees(180F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(270F));
        }
        TintedVertexConsumer buffer = new TintedVertexConsumer(buffers.getBuffer(RenderTypesAS.SPECTRAL_ITEM),
                ColorsAS.SPECTRAL_TOOL, 1F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, type -> buffer, entity.level(),
                entity.getId());
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Nonnull
    @Override
    public ResourceLocation getTextureLocation(@Nonnull EntitySpectralTool entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
