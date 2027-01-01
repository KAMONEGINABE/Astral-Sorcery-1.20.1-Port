/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.lib.RenderTypesAS;
import hellfirepvp.astralsorcery.common.lib.structure.MatchableState;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shows the lowest unfinished layer of a structure in the world, and how much of the structure is done.
 * Blocks that are in the way are red.
 */
@OnlyIn(Dist.CLIENT)
public final class StructurePreview {

    public static final StructurePreview INSTANCE = new StructurePreview();

    private static final double MIN_DISTANCE_SQ = 64;
    private static final double DISTANCE_MULTIPLIER = 1.75;
    private static final float GHOST_SIZE = 0.6F;
    private static final int GHOST_ALPHA = 128;

    @Nullable
    private PatternBlockArray structure = null;
    @Nullable
    private Level level = null;
    private BlockPos origin = BlockPos.ZERO;
    @Nullable
    private ProgressBar bar = null;

    private StructurePreview() {}

    public static void show(@Nonnull Level level, @Nonnull BlockPos origin, @Nonnull PatternBlockArray structure) {
        INSTANCE.clear();
        INSTANCE.structure = structure;
        INSTANCE.level = level;
        INSTANCE.origin = origin.immutable();
    }

    @SubscribeEvent
    public void onClientTick(@Nonnull TickEvent.ClientTickEvent event) {
        PatternBlockArray shown = structure;
        Level inLevel = level;
        if (event.phase != TickEvent.Phase.END || shown == null || inLevel == null) {
            return;
        }
        if (Minecraft.getInstance().level != inLevel || isOutdated(inLevel, shown)) {
            clear();
        } else if (!isPlayerNear(shown)) {
            removeBar();
        } else {
            if (bar == null) {
                bar = new ProgressBar(shown);
                updateBar(ClientboundBossEventPacket.createAddPacket(bar));
            }
            long missing = shown.getPattern().entrySet().stream().filter(entry -> !isDone(inLevel, entry)).count();
            bar.setProgress(1F - (float) missing / shown.size());
            updateBar(ClientboundBossEventPacket.createUpdateProgressPacket(bar));
        }
    }

    @SubscribeEvent
    public void onRender(@Nonnull RenderLevelStageEvent event) {
        PatternBlockArray shown = structure;
        Level inLevel = level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shown == null || inLevel == null
                || Minecraft.getInstance().level != inLevel || !isPlayerNear(shown)) {
            return;
        }
        List<Map.Entry<BlockPos, MatchableState>> missing = shown.getPattern().entrySet().stream()
                .filter(entry -> !isDone(inLevel, entry))
                .toList();
        int lowest = missing.stream().mapToInt(entry -> entry.getKey().getY()).min().orElse(0);

        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        missing.stream()
                .filter(entry -> entry.getKey().getY() == lowest)
                .sorted(Comparator.comparingDouble((Map.Entry<BlockPos, MatchableState> entry) ->
                        origin.offset(entry.getKey()).distToCenterSqr(camera)).reversed())
                .forEach(entry -> renderGhost(inLevel, entry, poseStack, buffers));
        poseStack.popPose();
        buffers.endBatch(RenderTypesAS.STRUCTURE_PREVIEW);
    }

    private void renderGhost(Level inLevel, Map.Entry<BlockPos, MatchableState> entry, PoseStack poseStack,
                             MultiBufferSource buffers) {
        BlockPos pos = origin.offset(entry.getKey());
        // Empty space can only be missing if there is a block, so this marks what is in the way
        BlockState display = entry.getValue() == MatchableState.REQUIRES_AIR
                ? Blocks.WHITE_WOOL.defaultBlockState() : entry.getValue().getDescriptiveState(0);
        float margin = (1F - GHOST_SIZE) / 2F;
        poseStack.pushPose();
        poseStack.translate(pos.getX() + margin, pos.getY() + margin, pos.getZ() + margin);
        poseStack.scale(GHOST_SIZE, GHOST_SIZE, GHOST_SIZE);
        StructureBlockRenderer.render(display, poseStack, StructureBlockRenderer.ghost(buffers,
                RenderTypesAS.STRUCTURE_PREVIEW, GHOST_ALPHA, !inLevel.getBlockState(pos).isAir()));
        poseStack.popPose();
    }

    @SubscribeEvent
    public void onLogout(@Nonnull ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private boolean isDone(Level inLevel, Map.Entry<BlockPos, MatchableState> entry) {
        return entry.getValue().matches(inLevel.getBlockState(origin.offset(entry.getKey())));
    }

    /** Whether the structure is finished, or nothing needs it anymore. */
    private boolean isOutdated(Level inLevel, PatternBlockArray shown) {
        return inLevel.isLoaded(origin) && (!(inLevel.getBlockEntity(origin) instanceof BlockEntityTick tile)
                || tile.getRequiredStructure() != shown || shown.matches(inLevel, origin));
    }

    private boolean isPlayerNear(PatternBlockArray shown) {
        if (Minecraft.getInstance().player == null) return false;
        BoundingBox box = shown.getBounds();
        double diagonalSq = Mth.square(box.getXSpan() - 1) + Mth.square(box.getYSpan() - 1)
                + Mth.square(box.getZSpan() - 1);
        return Minecraft.getInstance().player.blockPosition().distSqr(origin)
                <= Math.max(MIN_DISTANCE_SQ, diagonalSq) * DISTANCE_MULTIPLIER;
    }

    private void clear() {
        removeBar();
        structure = null;
        level = null;
    }

    private void removeBar() {
        if (bar != null) {
            updateBar(ClientboundBossEventPacket.createRemovePacket(bar.getId()));
            bar = null;
        }
    }

    private static void updateBar(ClientboundBossEventPacket update) {
        Minecraft.getInstance().gui.getBossOverlay().update(update);
    }

    /** Only known to the client, even though it is told with the packets of the server. */
    private static class ProgressBar extends BossEvent {

        ProgressBar(PatternBlockArray structure) {
            super(UUID.randomUUID(), structure.getDisplayName(), BossBarColor.WHITE, BossBarOverlay.PROGRESS);
        }
    }
}
