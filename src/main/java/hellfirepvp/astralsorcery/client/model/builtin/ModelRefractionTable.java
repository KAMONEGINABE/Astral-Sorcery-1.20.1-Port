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
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** The refraction table with what can lie on it. */
@OnlyIn(Dist.CLIENT)
public class ModelRefractionTable {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            AstralSorcery.key("refraction_table"), "main");
    public static final ResourceLocation TEXTURE = AstralSorcery.key("textures/block/entity/refraction_table.png");

    private final ModelPart frame;
    private final ModelPart parchment;
    private final ModelPart glass;

    public ModelRefractionTable(@Nonnull ModelPart root) {
        this.frame = root.getChild("frame");
        this.parchment = root.getChild("parchment");
        this.glass = root.getChild("glass");
    }

    @Nonnull
    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-14F, 0F, -12F, 4, 4, 24)
                .texOffs(56, 48).addBox(10F, 0F, -12F, 4, 4, 24)
                .texOffs(24, 76).addBox(-14F, 4F, -12F, 4, 6, 2)
                .texOffs(24, 76).addBox(10F, 4F, -12F, 4, 6, 2)
                .texOffs(24, 76).addBox(10F, 4F, 10F, 4, 6, 2)
                .texOffs(24, 76).addBox(-14F, 4F, 10F, 4, 6, 2)
                .texOffs(0, 0).addBox(-14F, 10F, -12F, 4, 2, 24)
                .texOffs(0, 0).addBox(10F, 10F, -12F, 4, 2, 24)
                .texOffs(32, 0).addBox(-10F, 10F, -12F, 20, 2, 2)
                .texOffs(32, 0).addBox(-10F, 10F, 10F, 20, 2, 2)
                .texOffs(84, 76).addBox(-10F, 8F, -10F, 2, 6, 20)
                .texOffs(84, 102).addBox(8F, 8F, -10F, 2, 6, 20)
                .texOffs(36, 84).addBox(-8F, 8F, -10F, 16, 6, 2)
                .texOffs(36, 76).addBox(-8F, 8F, 8F, 16, 6, 2)
                .texOffs(0, 76).addBox(-3F, 12F, -3F, 6, 2, 6)
                .texOffs(0, 26).addBox(-10F, 14F, -10F, 20, 2, 20)
                .texOffs(0, 76).addBox(-10F, 16F, -10F, 6, 8, 6)
                .texOffs(0, 76).addBox(4F, 16F, -10F, 6, 8, 6)
                .texOffs(0, 76).addBox(4F, 16F, 4F, 6, 8, 6)
                .texOffs(0, 76).addBox(-10F, 16F, 4F, 6, 8, 6),
                PartPose.ZERO);
        root.addOrReplaceChild("parchment", CubeListBuilder.create()
                .texOffs(66, 28).addBox(-7F, 7.5F, -7F, 14, 0, 14)
                .texOffs(64, 12).addBox(-8F, 8F, -8F, 16, 0, 16),
                PartPose.ZERO);
        root.addOrReplaceChild("glass", CubeListBuilder.create()
                .texOffs(0, 107).addBox(-10F, 1F, -10F, 20, 1, 20),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    public void renderFrame(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, int light, int overlay,
                            boolean hasParchment) {
        frame.render(poseStack, buffer, light, overlay);
        if (hasParchment) {
            parchment.render(poseStack, buffer, light, overlay);
        }
    }

    public void renderGlass(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, int light, int overlay) {
        glass.render(poseStack, buffer, light, overlay);
    }
}
