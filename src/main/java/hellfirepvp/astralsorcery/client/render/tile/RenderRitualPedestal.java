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
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedCelestialCrystal;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedRockCrystal;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * Block entity renderer for the ritual pedestal: the crystal standing on it, surrounded by light
 * rays in its constellation's color that grow while the ritual runs.
 */
@OnlyIn(Dist.CLIENT)
public class RenderRitualPedestal implements BlockEntityRenderer<BlockEntityRitualPedestal> {

    private final ItemRenderer itemRenderer;

    public RenderRitualPedestal(@Nonnull BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(@Nonnull BlockEntityRitualPedestal pedestal, float partialTick,
                        @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                        int packedLight, int packedOverlay) {
        ItemStack crystal = pedestal.getHeldCrystal();
        if (crystal.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 0.9, 0.5);
        poseStack.scale(2F, 2F, 2F);
        itemRenderer.renderStatic(getDisplayStack(crystal), ItemDisplayContext.GROUND,
                RenderingUtils.FULL_BRIGHT_LIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, bufferSource, pedestal.getLevel(), 0);
        poseStack.popPose();

        ResourceLocation key = pedestal.getAttunedConstellation();
        if (key != null && ConstellationRegistry.getConstellation(key) instanceof IWeakConstellation constellation) {
            boolean active = pedestal.isRitualActive();
            poseStack.pushPose();
            poseStack.translate(0.5, 1.2, 0.5);
            RenderingDrawUtils.renderLightRayFan(poseStack, bufferSource,
                    constellation.getConstellationColor(), Mth.getSeed(pedestal.getBlockPos()), partialTick,
                    active ? 24F : 12F, active ? 16 : 12);
            poseStack.popPose();
        }
    }

    /** Attuned crystals are shown as the collector crystal they would become. */
    private static ItemStack getDisplayStack(ItemStack crystal) {
        if (crystal.getItem() instanceof ItemAttunedRockCrystal) {
            return new ItemStack(BlocksAS.COLLECTOR_CRYSTAL.get());
        }
        if (crystal.getItem() instanceof ItemAttunedCelestialCrystal) {
            return new ItemStack(BlocksAS.CELESTIAL_COLLECTOR_CRYSTAL.get());
        }
        return crystal;
    }

    @Override
    public boolean shouldRenderOffScreen(@Nonnull BlockEntityRitualPedestal p) {
        return true;
    }
}
