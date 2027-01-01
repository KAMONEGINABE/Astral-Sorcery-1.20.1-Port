/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.entity.goal;

import hellfirepvp.astralsorcery.common.constellation.mantle.effect.MantleEffectPelotrio;
import hellfirepvp.astralsorcery.common.entity.EntitySpectralTool;
import hellfirepvp.astralsorcery.common.util.DamageSourceAS;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** The sword attacks monsters nearby. */
public class SpectralToolAttackGoal extends SpectralToolGoal {

    private static final int SEARCH_RANGE = 8;
    private static final double REACH = 4;

    @Nullable
    private LivingEntity target = null;

    public SpectralToolAttackGoal(@Nonnull EntitySpectralTool tool, double speed) {
        super(tool, speed);
    }

    @Override
    protected boolean findTarget() {
        target = EntityUtils.selectClosest(tool.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(tool.blockPosition()).inflate(SEARCH_RANGE),
                entity -> entity.isAlive() && entity.getType().getCategory() == MobCategory.MONSTER),
                tool::distanceToSqr);
        return target != null;
    }

    @Override
    protected boolean hasTarget() {
        return target != null;
    }

    @Override
    protected boolean isTargetGone() {
        return target == null || !target.isAlive();
    }

    @Override
    protected void clearTarget() {
        target = null;
    }

    @Nonnull
    @Override
    protected Vec3 getTargetPosition() {
        return target == null ? tool.position() : target.position().add(0, target.getBbHeight() / 2, 0);
    }

    @Override
    protected boolean isInReach() {
        return target != null && tool.distanceToSqr(target) <= REACH * REACH;
    }

    @Override
    protected int getTicksPerAction() {
        return MantleEffectPelotrio.CONFIG.ticksPerSwordAttack.get();
    }

    @Override
    protected boolean use() {
        if (target != null) {
            target.hurt(DamageSourceAS.stellar(tool.level()), MantleEffectPelotrio.CONFIG.swordDamage.get().floatValue());
        }
        return true;
    }
}
