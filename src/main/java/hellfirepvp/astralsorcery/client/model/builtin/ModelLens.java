/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.model.builtin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import hellfirepvp.astralsorcery.AstralSorcery;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/**
 * The movable part of the lens: a frame holding a glass pane that tilts towards the linked block.
 *
 * <p>Texture: {@code textures/block/entity/lens_frame.png} (64x32)</p>
 */
@OnlyIn(Dist.CLIENT)
public class ModelLens {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(AstralSorcery.key("lens"), "main");

    private static final ResourceLocation TEXTURE = AstralSorcery.key("textures/block/entity/lens_frame.png");

    private final ModelPart frame;
    private final ModelPart glass;

    public ModelLens(@Nonnull ModelPart root) {
        this.frame = root.getChild("frame");
        this.glass = root.getChild("glass");
    }

    @Nonnull
    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("frame", CubeListBuilder.create().texOffs(0, 13)
                .addBox(-6F, 4F, -6F, 12F, 2F, 12F)
                .addBox(-8F, -4F, -1F, 2F, 10F, 2F)
                .mirror().addBox(6F, -4F, -1F, 2F, 10F, 2F),
                PartPose.offset(0F, 16F, 0F));
        root.addOrReplaceChild("glass", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6F, -6F, -0.5F, 12F, 12F, 1F),
                PartPose.offset(0F, 14F, 0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /**
     * @param pitch tilt of the glass in degrees
     */
    public void render(@Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers,
                       int light, int overlay, float pitch) {
        frame.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);

        VertexConsumer translucent = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        glass.xRot = pitch * Mth.DEG_TO_RAD;
        glass.render(poseStack, translucent, light, overlay);
    }
}
