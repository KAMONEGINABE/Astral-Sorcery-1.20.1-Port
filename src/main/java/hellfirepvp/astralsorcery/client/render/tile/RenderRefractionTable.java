package hellfirepvp.astralsorcery.client.render.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.model.builtin.ModelRefractionTable;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRefractionTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;

/** Draws the refraction table, and what lies on it. */
@OnlyIn(Dist.CLIENT)
public class RenderRefractionTable implements BlockEntityRenderer<BlockEntityRefractionTable> {

    private static final int HALO_FRAMES = 8;
    private static final float HALO_SIZE = 0.8F;

    private final ModelRefractionTable model;

    public RenderRefractionTable(@Nonnull BlockEntityRendererProvider.Context context) {
        this.model = new ModelRefractionTable(context.bakeLayer(ModelRefractionTable.LAYER));
    }

    @Override
    public void render(@Nonnull BlockEntityRefractionTable tile, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource buffers, int packedLight, int packedOverlay) {
        ItemStack input = tile.getInputStack();
        if (!tile.hasParchment() && !input.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.85, 0.5);
            poseStack.scale(0.625F, 0.625F, 0.625F);
            Minecraft.getInstance().getItemRenderer().renderStatic(input, ItemDisplayContext.GROUND, packedLight,
                    packedOverlay, poseStack, buffers, tile.getLevel(), 0);
            poseStack.popPose();
        }
        if (tile.getRunProgress() > 0) {
            renderHalo(tile, poseStack, buffers);
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 1.5, 0.5);
        poseStack.mulPose(Axis.XP.rotationDegrees(180));
        model.renderFrame(poseStack, buffers.getBuffer(RenderType.entityCutout(ModelRefractionTable.TEXTURE)),
                packedLight, packedOverlay, tile.hasParchment());
        if (!tile.getGlassStack().isEmpty()) {
            model.renderGlass(poseStack, buffers.getBuffer(RenderType.entityTranslucent(ModelRefractionTable.TEXTURE)),
                    packedLight, packedOverlay);
        }
        poseStack.popPose();
    }

    private static void renderHalo(@Nonnull BlockEntityRefractionTable tile, @Nonnull PoseStack poseStack,
                                   @Nonnull MultiBufferSource buffers) {
        int frame = tile.getTicksExisted() % (HALO_FRAMES * HALO_FRAMES);
        int row = frame / HALO_FRAMES;
        float size = 1F / HALO_FRAMES;
        float u = frame % HALO_FRAMES * size;
        float v = row * size;
        float alpha = tile.getRunProgress() * 0.8F;
        float min = 0.5F - HALO_SIZE / 2F;
        float max = 0.5F + HALO_SIZE / 2F;
        VertexConsumer buffer = buffers.getBuffer(RenderTypesAS.facingSpriteTranslucent(TexturesAS.TEX_HALO_INFUSION.getKey()));
        Matrix4f matrix = poseStack.last().pose();
        RenderingUtils.vertex(buffer, matrix, min, 0.8F, max, 1, 1, 1, alpha, u, v + size);
        RenderingUtils.vertex(buffer, matrix, max, 0.8F, max, 1, 1, 1, alpha, u + size, v + size);
        RenderingUtils.vertex(buffer, matrix, max, 0.8F, min, 1, 1, 1, alpha, u + size, v);
        RenderingUtils.vertex(buffer, matrix, min, 0.8F, min, 1, 1, 1, alpha, u, v);
    }
}
