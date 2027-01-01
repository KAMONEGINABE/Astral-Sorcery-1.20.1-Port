/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.entity.goal;

import hellfirepvp.astralsorcery.common.entity.EntitySpectralTool;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.util.EnumSet;

/** A spectral tool flies to something, and then uses itself on it every few ticks. */
public abstract class SpectralToolGoal extends Goal {

    protected final EntitySpectralTool tool;
    private final double speed;
    private int actionCooldown = 0;

    protected SpectralToolGoal(@Nonnull EntitySpectralTool tool, double speed) {
        this.tool = tool;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.TARGET, Flag.LOOK));
    }

    /** Looks for something that the tool can be used on. */
    protected abstract boolean findTarget();

    protected abstract boolean hasTarget();

    protected abstract boolean isTargetGone();

    protected abstract void clearTarget();

    @Nonnull
    protected abstract Vec3 getTargetPosition();

    /** @return whether the tool is close enough to be used */
    protected abstract boolean isInReach();

    protected abstract int getTicksPerAction();

    protected abstract boolean use();

    @Override
    public boolean canUse() {
        if (!tool.getMoveControl().hasWanted()) return true;
        boolean found = findTarget();
        clearTarget();
        return found;
    }

    @Override
    public boolean canContinueToUse() {
        return hasTarget();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        if (findTarget()) {
            moveToTarget();
        }
    }

    @Override
    public void stop() {
        clearTarget();
        actionCooldown = 0;
    }

    @Override
    public void tick() {
        if (!hasTarget()) return;
        if (isTargetGone()) {
            stop();
            return;
        }
        moveToTarget();
        if (isInReach() && ++actionCooldown >= getTicksPerAction() && use()) {
            actionCooldown = 0;
        }
    }

    private void moveToTarget() {
        Vec3 target = getTargetPosition();
        tool.getMoveControl().setWantedPosition(target.x, target.y, target.z, speed);
    }
}
