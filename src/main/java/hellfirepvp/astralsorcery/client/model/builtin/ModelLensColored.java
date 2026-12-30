/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.model.builtin;

import com.mojang.blaze3d.vertex.PoseStack;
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
import java.awt.Color;

/**
 * The colored pane clipped onto the glass of a {@link ModelLens}.
 *
 * <p>Texture: {@code textures/block/entity/lens_color.png} (32x16)</p>
 */
@OnlyIn(Dist.CLIENT)
public class ModelLensColored {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(AstralSorcery.key("lens_colored"), "main");

    private static final ResourceLocation TEXTURE = AstralSorcery.key("textures/block/entity/lens_color.png");

    private final ModelPart fittings;
    private final ModelPart glass;

    public ModelLensColored(@Nonnull ModelPart root) {
        this.fittings = root.getChild("fittings");
        this.glass = root.getChild("glass");
    }

    @Nonnull
    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("fittings", CubeListBuilder.create()
                .texOffs(22, 0).addBox(-5F, -7F, -1.5F, 2F, 1F, 2F)
                .texOffs(22, 0).addBox(3F, -7F, -1.5F, 2F, 1F, 2F)
                .texOffs(22, 3).addBox(-5F, -6F, -1.5F, 2F, 1F, 1F)
                .texOffs(22, 3).addBox(3F, -6F, -1.5F, 2F, 1F, 1F),
                PartPose.offset(0F, 14F, 0F));
        root.addOrReplaceChild("glass", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5F, -5F, -1.51F, 10F, 10F, 1F),
                PartPose.offset(0F, 14F, 0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    /**
     * @param color tint of the pane
     * @param pitch tilt of the pane in degrees
     */
    public void render(@Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers,
                       int light, int overlay, @Nonnull Color color, float pitch) {
        fittings.xRot = pitch * Mth.DEG_TO_RAD;
        glass.xRot = pitch * Mth.DEG_TO_RAD;
        glass.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, overlay,
                color.getRed() / 255F, color.getGreen() / 255F, color.getBlue() / 255F, 1F);
        fittings.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
    }
}
