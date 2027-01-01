/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.entity.goal;

import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectPelotrio;
import hellfirepvp.astralsorcery.common.entity.EntitySpectralTool;
import hellfirepvp.astralsorcery.common.util.BlockDropCaptureAssist;
import hellfirepvp.astralsorcery.common.util.block.BlockDiscoverer;
import hellfirepvp.astralsorcery.common.util.block.BlockUtils;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** The pickaxe mines blocks, and the axe logs and leaves. What they drop is given to the wearer of the mantle. */
public class SpectralToolBreakGoal extends SpectralToolGoal {

    private static final int SEARCH_RANGE = 8;
    private static final double REACH = 3;
    private static final float MAX_HARDNESS = 10F;

    private final boolean onlyTrees;
    @Nullable
    private BlockPos target = null;

    public SpectralToolBreakGoal(@Nonnull EntitySpectralTool tool, double speed, boolean onlyTrees) {
        super(tool, speed);
        this.onlyTrees = onlyTrees;
    }

    private boolean canBreak(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || pos.getY() < tool.getStartPosition().getY()
                || onlyTrees && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
            return false;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness <= MAX_HARDNESS
                && BlockUtils.canToolBreakBlockWithoutPlayer(level, pos, state, tool.getToolItem());
    }

    @Override
    protected boolean findTarget() {
        target = BlockDiscoverer.searchAreaForFirst(tool.level(), tool.getStartPosition(), SEARCH_RANGE,
                Vector3.atEntityCorner(tool), this::canBreak);
        return target != null;
    }

    @Override
    protected boolean hasTarget() {
        return target != null;
    }

    @Override
    protected boolean isTargetGone() {
        return target == null || tool.level().isEmptyBlock(target);
    }

    @Override
    protected void clearTarget() {
        target = null;
    }

    @Nonnull
    @Override
    protected Vec3 getTargetPosition() {
        return target == null ? tool.position() : Vec3.atCenterOf(target);
    }

    @Override
    protected boolean isInReach() {
        return target != null && tool.position().distanceToSqr(Vec3.atLowerCornerOf(target)) <= REACH * REACH;
    }

    @Override
    protected int getTicksPerAction() {
        return onlyTrees ? MantleEffectPelotrio.CONFIG.ticksPerAxeLogBreak.get()
                : MantleEffectPelotrio.CONFIG.ticksPerPickaxeBlockBreak.get();
    }

    @Override
    protected boolean use() {
        BlockPos pos = target;
        if (pos == null || !(tool.level() instanceof ServerLevel level)) return false;
        if (!(tool.getOwner() instanceof Player owner)) return breakBlock(level, pos);
        BlockDropCaptureAssist.startCapturing();
        boolean broken = false;
        try {
            broken = breakBlock(level, pos);
        } finally {
            for (ItemStack drop : BlockDropCaptureAssist.getCapturedStacksAndStop()) {
                ItemStack remainder = ItemUtils.dropItemToPlayer(owner, drop);
                if (!remainder.isEmpty()) {
                    ItemUtils.dropItemNaturally(level, owner.getX(), owner.getY(), owner.getZ(), remainder);
                }
            }
        }
        return broken;
    }

    private boolean breakBlock(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean broken = BlockUtils.breakBlockWithoutPlayer(level, pos, state, tool.getToolItem(), true, true);
        if (broken) {
            level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, pos,
                    net.minecraft.world.level.block.Block.getId(state));
        }
        return broken;
    }
}
