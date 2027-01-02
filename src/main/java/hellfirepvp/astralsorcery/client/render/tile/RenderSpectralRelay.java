/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * BER for the Spectral Relay. Renders the inserted Glass Lens as a floating,
 * slowly rotating item above the relay block.
 */
@OnlyIn(Dist.CLIENT)
public class RenderSpectralRelay implements BlockEntityRenderer<BlockEntitySpectralRelay> {

    public RenderSpectralRelay(@Nonnull BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(@Nonnull BlockEntitySpectralRelay relay, float partialTick,
                       @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {
        ItemStack stack = relay.getInventory().getStackInSlot(0);
        if (stack.isEmpty()) return;

        // Moves like a dropped item
        float age = relay.getTicksExisted() + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.5, 0.325 + Mth.sin(age / 10F) * 0.1, 0.5);
        poseStack.mulPose(Axis.YP.rotation(age / 20F));
        Minecraft.getInstance().getItemRenderer().renderStatic(
                stack, ItemDisplayContext.GROUND,
                packedLight, packedOverlay,
                poseStack, bufferSource, relay.getLevel(), 0);

        poseStack.popPose();
    }
}
