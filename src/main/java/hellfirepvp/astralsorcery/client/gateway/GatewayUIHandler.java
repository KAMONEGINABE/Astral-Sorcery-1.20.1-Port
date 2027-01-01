/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.gateway;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.client.util.RenderingUtils;
import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.client.PktGatewayTeleport;
import hellfirepvp.astralsorcery.common.network.play.client.PktRevokeGatewayAccess;
import hellfirepvp.astralsorcery.common.tile.BlockEntityGateway;
import hellfirepvp.astralsorcery.common.util.ColorUtils;
import hellfirepvp.astralsorcery.common.util.PlayerReference;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.Random;

/**
 * The sky around players on a gateway. Looking at a star for a while with the use or sneak key held
 * brings them to that gateway.
 */
@OnlyIn(Dist.CLIENT)
public final class GatewayUIHandler {

    public static final GatewayUIHandler INSTANCE = new GatewayUIHandler();

    private static final double CENTER_HEIGHT = 1.7;
    private static final double FIRST_PERSON_DISTANCE = 5.5;
    private static final double UI_DISTANCE = 2.5;
    private static final double VISIBLE_DISTANCE = 3;
    private static final int UI_TICKS = 20;

    private static final float SPHERE_SIZE = 6F;
    private static final int SPHERE_ROWS = 8;
    private static final int SPHERE_COLUMNS = 10;

    private static final int ZOOM_START = 80;
    private static final int TELEPORT_TICKS = 95;
    private static final float ZOOMED_FOV = 10F;
    private static final float TEXT_SCALE = 0.02F;

    @Nullable
    private GatewayUI ui;
    private int uiTicks;
    /** The middle of the black sphere around the player, null if there is none. */
    @Nullable
    private Vec3 sphereCenter;
    private boolean sphereSeen;
    @Nullable
    private GatewayUI.Entry focused;
    private int focusTicks;

    private GatewayUIHandler() {}

    /** Called every tick for loaded gateways that can be used. */
    void onGatewayTick(@Nonnull BlockEntityGateway gateway) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || gateway.getLevel() != player.level()) return;
        Vec3 center = Vec3.atBottomCenterOf(gateway.getBlockPos()).add(0, CENTER_HEIGHT, 0);
        double distance = player.position().distanceTo(center);
        if (distance < FIRST_PERSON_DISTANCE) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            sphereCenter = center;
            sphereSeen = true;
        }
        if (distance < UI_DISTANCE) {
            if (ui == null || !ui.isFor(player.level(), gateway.getBlockPos())) {
                ui = new GatewayUI(player, gateway.getBlockPos(), center);
            }
            uiTicks = UI_TICKS;
        }
    }

    @SubscribeEvent
    public void onTick(@Nonnull TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        if (!sphereSeen) {
            sphereCenter = null;
        }
        sphereSeen = false;

        LocalPlayer player = mc.player;
        GatewayUI shown = ui;
        if (player == null || shown == null || --uiTicks <= 0
                || !(player.level().getBlockEntity(shown.getPos()) instanceof BlockEntityGateway gateway)
                || !gateway.isComplete()) {
            ui = null;
            stopFocus();
            return;
        }
        GatewayUI.Entry entry = shown.getFocused(player.getYRot(), player.getXRot());
        GatewayUI.Entry previous = focused;
        if (entry == null || !player.blockPosition().equals(shown.getPos())
                || !mc.options.keyUse.isDown() && !mc.options.keyShift.isDown()
                || previous != null && !entry.isSameGateway(previous)) {
            stopFocus();
            return;
        }
        focused = entry;
        focusTicks++;
        GatewayEffects.playFocus(shown, entry, player.getEyePosition(), focusTicks);
        if (focusTicks > TELEPORT_TICKS) {
            player.setShiftKeyDown(false);
            PacketChannel.sendToServer(new PktGatewayTeleport(entry.dimension(), entry.node().pos()));
            stopFocus();
        }
    }

    private void stopFocus() {
        focused = null;
        focusTicks = 0;
    }

    @SubscribeEvent
    public void onLogout(@Nonnull ClientPlayerNetworkEvent.LoggingOut event) {
        ui = null;
        sphereCenter = null;
        stopFocus();
        ClientGatewayCache.clear();
    }

    /** The view gets closer to the star right before the journey. */
    @SubscribeEvent
    public void onFov(@Nonnull ViewportEvent.ComputeFov event) {
        if (ui == null || focusTicks < ZOOM_START || !event.usedConfiguredFov()) return;
        float done = (focusTicks - ZOOM_START + (float) event.getPartialTick()) / (TELEPORT_TICKS - ZOOM_START);
        double left = Math.pow(Math.max(0F, 1F - done), 2.4);
        event.setFOV(ZOOMED_FOV + (event.getFOV() - ZOOMED_FOV) * left);
    }

    /** The owner takes the access of a player by clicking their constellation. */
    @SubscribeEvent
    public void onClick(@Nonnull PlayerInteractEvent.RightClickBlock event) {
        GatewayUI shown = ui;
        if (!event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND || shown == null
                || !event.getEntity().blockPosition().equals(shown.getPos())) {
            return;
        }
        GatewayNode node = shown.getNode();
        if (node == null || !node.locked()) return;
        node.allowedUsers().forEach((index, user) -> {
            if (getUserPos(node, index).below().equals(event.getPos())) {
                PacketChannel.sendToServer(new PktRevokeGatewayAccess(user.getPlayerUUID()));
            }
        });
    }

    @Nonnull
    private static BlockPos getUserPos(@Nonnull GatewayNode node, int index) {
        return node.pos().offset(BlockEntityGateway.getAllowedUserOffset(index));
    }

    // --- Rendering ------------------------------------------------------------------------------

    /** Before the particles, so the ones around the chosen star are in front. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderSphere(@Nonnull RenderLevelStageEvent event) {
        Vec3 center = sphereCenter;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || center == null) return;
        Vec3 camera = event.getCamera().getPosition();
        double distance = camera.subtract(0, CENTER_HEIGHT / 2, 0).distanceTo(center) - 1.2;
        float alpha = Mth.clamp((float) (1 - distance / 4), 0F, 1F);
        if (alpha <= 0) return;

        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        drawSphere(buffers.getBuffer(RenderTypesAS.GATEWAY_SPHERE), poseStack.last().pose(), alpha);
        poseStack.popPose();
        buffers.endBatch(RenderTypesAS.GATEWAY_SPHERE);
    }

    private static void drawSphere(@Nonnull VertexConsumer buffer, @Nonnull Matrix4f matrix, float alpha) {
        for (int row = 0; row < SPHERE_ROWS; row++) {
            for (int column = 0; column < SPHERE_COLUMNS; column++) {
                sphereVertex(buffer, matrix, alpha, row, column);
                sphereVertex(buffer, matrix, alpha, row, column + 1);
                sphereVertex(buffer, matrix, alpha, row + 1, column);
                sphereVertex(buffer, matrix, alpha, row + 1, column);
                sphereVertex(buffer, matrix, alpha, row, column + 1);
                sphereVertex(buffer, matrix, alpha, row + 1, column + 1);
            }
        }
    }

    private static void sphereVertex(@Nonnull VertexConsumer buffer, @Nonnull Matrix4f matrix, float alpha,
                                     int row, int column) {
        float down = Mth.PI * row / SPHERE_ROWS;
        float around = Mth.TWO_PI * (column % SPHERE_COLUMNS) / SPHERE_COLUMNS;
        buffer.vertex(matrix, SPHERE_SIZE * Mth.sin(down) * Mth.cos(around), SPHERE_SIZE * Mth.cos(down),
                SPHERE_SIZE * Mth.sin(down) * Mth.sin(around)).color(0F, 0F, 0F, alpha).endVertex();
    }

    /** In front of the particles. At later stages the event has no usable view of the camera. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderUI(@Nonnull RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        GatewayUI shown = ui;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shown == null || player == null) return;
        float partialTick = event.getPartialTick();
        double distance = player.getPosition(partialTick).add(0, 1.5, 0).distanceTo(shown.getCenter());
        if (distance > VISIBLE_DISTANCE) return;

        float alpha = Mth.clamp((float) (1 - distance / 2), 0F, 1F);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        drawStars(shown, poseStack, buffers, alpha, partialTick);
        drawFocusedName(shown, player, poseStack, buffers);
        drawAllowedUsers(shown, player, poseStack, buffers, alpha);
        buffers.endBatch();
        poseStack.popPose();
    }

    private static void drawStars(@Nonnull GatewayUI shown, @Nonnull PoseStack poseStack,
                                  @Nonnull MultiBufferSource buffers, float alpha, float partialTick) {
        VertexConsumer buffer = buffers.getBuffer(RenderTypesAS.CONSTELLATION_WORLD_STAR);
        Random rand = new Random(GatewayUI.getSeed(-6376616654017193693L, shown.getPos()));
        for (int i = 0; i < 300; i++) {
            Vec3 at = Vector3.random(rand).normalize().multiply(GatewayUI.SPHERE_RADIUS * 0.9).toVec3()
                    .add(shown.getCenter());
            if (at.y < shown.getPos().getY()) continue;
            drawStar(buffer, poseStack, at, 0.07F, Color.WHITE, flicker(rand, partialTick) * alpha);
        }
        for (GatewayUI.Entry entry : shown.getEntries()) {
            drawStar(buffer, poseStack, shown.getCenter().add(entry.offset()), 0.16F,
                    getColor(entry.node().color() == DyeColor.BLACK ? DyeColor.GRAY : entry.node().color()),
                    (0.4F + 0.6F * flicker(rand, partialTick)) * alpha);
        }
    }

    private static float flicker(@Nonnull Random rand, float partialTick) {
        return RenderingConstellationUtils.conCFlicker(ClientScheduler.getClientTick(), partialTick,
                rand.nextInt(7) + 6);
    }

    private static void drawStar(@Nonnull VertexConsumer buffer, @Nonnull PoseStack poseStack, @Nonnull Vec3 at,
                                 float size, @Nonnull Color color, float alpha) {
        RenderingUtils.renderFacingQuad(buffer, poseStack, (float) at.x, (float) at.y, (float) at.z, size,
                color.getRed() / 255F, color.getGreen() / 255F, color.getBlue() / 255F, alpha);
    }

    @Nonnull
    private static Color getColor(@Nullable DyeColor color) {
        return color != null ? ColorUtils.flareColorFromDye(color) : ColorsAS.CONSTELLATION_SINGLE_STAR;
    }

    private static void drawFocusedName(@Nonnull GatewayUI shown, @Nonnull LocalPlayer player,
                                        @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers) {
        GatewayUI.Entry entry = shown.getFocused(player.getYRot(), player.getXRot());
        Component name = entry != null ? entry.node().name() : null;
        if (name != null) {
            drawText(name, getColor(entry.node().color()), shown.getCenter().add(entry.offset()).add(0, 0.4, 0),
                    poseStack, buffers);
        }
    }

    private static void drawAllowedUsers(@Nonnull GatewayUI shown, @Nonnull LocalPlayer player,
                                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers,
                                         float alpha) {
        GatewayNode node = shown.getNode();
        PlayerReference owner = node != null && node.locked() ? node.owner() : null;
        if (owner == null) return;
        BlockPos lookedAt = Minecraft.getInstance().hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().above() : null;
        Color color = ColorsAS.CONSTELLATION_TYPE_MAJOR;
        node.allowedUsers().forEach((index, user) -> {
            BlockPos pos = getUserPos(node, index);
            Vec3 at = Vec3.atBottomCenterOf(pos).add(0, 0.001, 0);
            RenderingConstellationUtils.renderConstellationIntoWorldFlat(poseStack, buffers, color,
                    shown.getConstellation(user.getPlayerUUID()), new Vector3(at), 1.2F, 1F, alpha);
            if (pos.equals(lookedAt) && (owner.isPlayer(player) || user.isPlayer(player))) {
                drawText(user.getPlayerName(), color, at.add(0, 0.2, 0), poseStack, buffers);
            }
        });
    }

    private static void drawText(@Nonnull Component text, @Nonnull Color color, @Nonnull Vec3 at,
                                 @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffers) {
        Minecraft mc = Minecraft.getInstance();
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-mc.gameRenderer.getMainCamera().getYRot()));
        poseStack.scale(-TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        mc.font.drawInBatch(text, -mc.font.width(text) / 2F, 0, color.getRGB(), false, poseStack.last().pose(),
                buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
