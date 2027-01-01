package hellfirepvp.astralsorcery.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import javax.annotation.Nonnull;

/** A block that tumbles and shrinks, visible through everything. */
@OnlyIn(Dist.CLIENT)
public class FXBlock extends EntityVisualFX {

    private final BlockState state;
    private final Vector3f rotation = new Vector3f();
    private final Vector3f rotationChange = new Vector3f();

    public FXBlock(double x, double y, double z, @Nonnull BlockState state) {
        super(x, y, z);
        this.state = state;
        RandomSource random = RandomSource.create();
        rotation.set(random.nextFloat() * 360, random.nextFloat() * 360, random.nextFloat() * 360);
        rotationChange.set(random.nextFloat() - random.nextFloat(), random.nextFloat() - random.nextFloat(),
                random.nextFloat() - random.nextFloat()).mul(12);
    }

    @Nonnull
    @Override
    public RenderType getRenderType() {
        return RenderTypesAS.STRUCTURE_PREVIEW;
    }

    @Override
    public void renderEffect(@Nonnull PoseStack poseStack, @Nonnull VertexConsumer buffer, float partialTick) {
        float age = getAge() + partialTick;
        float scale = (float) Math.pow(Math.max(0F, 1F - age / getMaxAge()), 0.5);
        poseStack.pushPose();
        poseStack.translate(getInterpolatedX(partialTick), getInterpolatedY(partialTick),
                getInterpolatedZ(partialTick));
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.XP.rotationDegrees(rotation.x + rotationChange.x * age));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation.y + rotationChange.y * age));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotation.z + rotationChange.z * age));
        poseStack.translate(-0.5, -0.5, -0.5);
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        renderer.getModelRenderer().renderModel(poseStack.last(), buffer, state, renderer.getBlockModel(state),
                1F, 1F, 1F, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
