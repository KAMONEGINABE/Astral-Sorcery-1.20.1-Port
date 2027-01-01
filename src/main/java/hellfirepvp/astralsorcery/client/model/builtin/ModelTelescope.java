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

/** The telescope: a tube that points up, on a stand that is two blocks tall. */
@OnlyIn(Dist.CLIENT)
public class ModelTelescope {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(AstralSorcery.key("telescope"), "main");
    public static final ResourceLocation TEXTURE = AstralSorcery.key("textures/block/entity/telescope.png");

    private final ModelPart root;

    public ModelTelescope(@Nonnull ModelPart root) {
        this.root = root;
    }

    @Nonnull
    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition mount = root.addOrReplaceChild("mount", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2F, 4F, -2F, 4, 4, 4), PartPose.offset(0F, -2F, 0F));
        mount.addOrReplaceChild("leg", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-1F, -10F, -1F, 2, 36, 2), PartPose.offset(0F, 8F, 0F));
        mount.addOrReplaceChild("foot", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2F, 20F, -1F, 4, 6, 4), PartPose.offset(0F, 0F, -1F));
        root.addOrReplaceChild("tube", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0F, -2F, -14F, 4, 4, 24)
                .texOffs(0, 12).addBox(-2F, -6F, 6F, 2, 6, 2)
                .texOffs(28, 28).addBox(-1F, -3F, -6F, 6, 6, 2)
                .texOffs(0, 28).addBox(-1F, -3F, -16F, 6, 6, 8)
                .texOffs(0, 8).addBox(1F, -1F, 10F, 2, 2, 2),
                PartPose.offsetAndRotation(1F, -3F, 0F, (float) -Math.PI / 4F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public void render(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, int light, int overlay) {
        root.render(poseStack, buffer, light, overlay);
    }
}
