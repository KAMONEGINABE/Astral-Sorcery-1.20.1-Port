package hellfirepvp.astralsorcery.client.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.common.tile.base.TileAreaOfInfluence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/** Two slowly tumbling cubes around the area that a block entity has an effect on. */
public final class AreaOfInfluencePreview {

    public static final AreaOfInfluencePreview INSTANCE = new AreaOfInfluencePreview();

    private static final float[] CUBE_SIZES = {1.25F, 1.35F};
    private static final float FADE_PER_TICK = 0.025F;
    private static final float MAX_ALPHA = 0.75F;
    private static final double MAX_DISTANCE = 48;
    private static final float DEGREES_PER_TICK = 0.6F;

    @Nullable
    private ResourceKey<Level> dimension = null;
    private BlockPos shownPos = BlockPos.ZERO;
    private boolean shown = false;
    private float alpha = 0F;
    private int age = 0;

    private Vec3 center = Vec3.ZERO;
    private Color color = Color.WHITE;
    private float radius = 0F;

    private AreaOfInfluencePreview() {}

    /** Shows the area, or hides it if it is the one that is shown already. */
    public void toggle(@Nonnull Level level, @Nonnull BlockPos pos) {
        shown = !(shown && level.dimension().equals(dimension) && pos.equals(shownPos));
        if (shown) {
            dimension = level.dimension();
            shownPos = pos.immutable();
        }
    }

    @SubscribeEvent
    public void onClientTick(@Nonnull TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !shown && alpha <= 0F) return;
        Level level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().equals(dimension)) {
            shown = false;
            alpha = 0F;
            return;
        }
        age++;
        boolean visible = shown && level.getBlockEntity(shownPos) instanceof TileAreaOfInfluence area
                && area.providesEffect() && update(area);
        alpha = Mth.clamp(alpha + (visible ? FADE_PER_TICK : -FADE_PER_TICK), 0F, MAX_ALPHA);
        if (!visible && alpha <= 0F) {
            shown = false;
        }
    }

    /** @return false if the player is too far away to see it */
    private boolean update(@Nonnull TileAreaOfInfluence area) {
        Color areaColor = area.getEffectColor();
        color = areaColor != null ? areaColor : Color.WHITE;
        center = area.getEffectPosition();
        radius = area.getRadius();
        Player player = Minecraft.getInstance().player;
        return player != null && radius > 0
                && player.position().closerThan(center, Math.min(radius * 3, MAX_DISTANCE));
    }

    @SubscribeEvent
    public void onRender(@Nonnull RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || alpha <= 0F) return;
        Vec3 offset = center.subtract(event.getCamera().getPosition());
        float turn = (age + event.getPartialTick()) * DEGREES_PER_TICK;
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderTypesAS.AREA_OF_EFFECT_CUBE);
        for (int i = 0; i < CUBE_SIZES.length; i++) {
            float direction = i == 0 ? 1F : -1F;
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            poseStack.mulPose(Axis.XP.rotationDegrees(turn * direction));
            poseStack.mulPose(Axis.YP.rotationDegrees(turn * 0.7F + i * 45F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(turn * 0.4F * direction));
            renderCube(buffer, poseStack.last().pose(), radius * CUBE_SIZES[i] / 2F);
            poseStack.popPose();
        }
        buffers.endBatch(RenderTypesAS.AREA_OF_EFFECT_CUBE);
    }

    private void renderCube(@Nonnull VertexConsumer buffer, @Nonnull Matrix4f matrix, float half) {
        int argb = color.getRGB() & 0xFFFFFF | (int) (alpha * 255F) << 24;
        float[][] corners = {{-half, -half}, {-half, half}, {half, half}, {half, -half}};
        for (float side : new float[]{-half, half}) {
            for (int axis = 0; axis < 3; axis++) {
                for (float[] corner : corners) {
                    float x = axis == 0 ? side : corner[0];
                    float y = axis == 1 ? side : axis == 0 ? corner[0] : corner[1];
                    float z = axis == 2 ? side : corner[1];
                    buffer.vertex(matrix, x, y, z).color(argb)
                            .uv(corner[0] < 0 ? 0 : 1, corner[1] < 0 ? 0 : 1).endVertex();
                }
            }
        }
    }
}
