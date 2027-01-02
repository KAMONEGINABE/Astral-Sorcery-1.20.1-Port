package hellfirepvp.astralsorcery.common.crafting.nojson.fountain;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopController;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityFountain;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.util.List;

/** Pulls in everything that lives nearby and holds it in place below the fountain. */
public class FountainEffectVortex extends FountainEffect<Unit> {

    /** How far below the middle of the fountain the vortex is. */
    public static final double DEPTH = 4;

    private static final double CAPTURE_SIZE = 5;
    private static final double PULL_RANGE = 14;
    private static final float CAPACITY = 125F;

    public FountainEffectVortex() {
        super(AstralSorcery.key("effect_vortex"));
    }

    @Nonnull
    @Override
    public Unit createContext(@Nonnull BlockEntityFountain fountain) {
        return Unit.INSTANCE;
    }

    @Override
    public void tickRunning(@Nonnull ServerLevel level, @Nonnull BlockEntityFountain fountain, @Nonnull Unit context) {
        Vec3 center = Vec3.atCenterOf(fountain.getBlockPos()).subtract(0, DEPTH, 0);
        AABB captureBox = AABB.ofSize(center, CAPTURE_SIZE, CAPTURE_SIZE, CAPTURE_SIZE);
        List<LivingEntity> captured = getTargets(level, captureBox);
        float density = 0F;
        for (LivingEntity entity : captured) {
            float size = entity.getBbHeight() * entity.getBbWidth() * entity.getBbWidth();
            density += size;
            hold(level, entity, size, center);
        }
        fountain.consumeLiquidStarlight(Mth.ceil(density / CAPACITY / 3F));

        List<LivingEntity> pulled = getTargets(level, captureBox.inflate(PULL_RANGE));
        pulled.removeAll(captured);
        for (LivingEntity entity : pulled) {
            pull(level, entity, center);
        }
    }

    @Nonnull
    private static List<LivingEntity> getTargets(@Nonnull ServerLevel level, @Nonnull AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && !(entity instanceof Player)
                        && !entity.getType().is(TagsAS.EntityTypes.TECHNICAL));
    }

    private static void hold(@Nonnull ServerLevel level, @Nonnull LivingEntity entity, float size,
                             @Nonnull Vec3 center) {
        TimeStopController.INSTANCE.freeze(entity);
        if (size <= CAPACITY) {
            entity.setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 held = center.subtract(0, 1, 0);
        if (entity.distanceToSqr(held) >= 0.4) {
            entity.absMoveTo(held.x, held.y, held.z, entity.getYRot(), entity.getXRot());
        }
        if (entity instanceof EnderDragon) {
            // Its parts only follow when it moves itself, and it must not tear down anything while it does
            GameRules.BooleanValue griefing = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
            boolean allowed = griefing.get();
            griefing.set(false, null);
            entity.aiStep();
            griefing.set(allowed, null);
        }
    }

    private static void pull(@Nonnull ServerLevel level, @Nonnull LivingEntity entity, @Nonnull Vec3 center) {
        TimeStopController.INSTANCE.freeze(entity);
        EntityUtils.applyVortexMotion(() -> new Vector3(entity.position()), motion -> {
            if (entity instanceof EnderDragon) {
                entity.teleportTo(entity.getX() + motion.getX(), entity.getY() + motion.getY(),
                        entity.getZ() + motion.getZ());
                entity.setDeltaMovement(Vec3.ZERO);
            } else {
                entity.setDeltaMovement(entity.getDeltaMovement()
                        .add(motion.getX(), motion.getY() * 2.5, motion.getZ()));
                entity.hurtMarked = true;
            }
        }, new Vector3(center), 48, 3);
        if (entity.distanceToSqr(center) <= 16) {
            double horizontal = Math.max(0, (CAPTURE_SIZE - entity.getBbWidth()) / 2);
            double vertical = Math.max(0, (CAPTURE_SIZE - entity.getBbHeight()) / 2);
            RandomSource random = level.getRandom();
            entity.absMoveTo(center.x + Mth.nextDouble(random, -horizontal, horizontal),
                    center.y + Mth.nextDouble(random, -vertical, vertical),
                    center.z + Mth.nextDouble(random, -horizontal, horizontal), entity.getYRot(), entity.getXRot());
        }
    }
}
