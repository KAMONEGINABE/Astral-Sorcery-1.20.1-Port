package hellfirepvp.astralsorcery.common.util;

import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.util.world.SkyCollectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Starlight that strikes a place and hurts what is around it. */
public final class CelestialStrike {

    private static final double RADIUS = 16.0;
    private static final float DAMAGE = 25F;
    private static final float SKY_NOISE_DAMAGE = 10F;
    private static final double EFFECT_RANGE = 96.0;

    private CelestialStrike() {}

    /** @param attacker isn't hurt, and neither are players on their team */
    public static void play(@Nullable LivingEntity attacker, @Nonnull ServerLevel level, @Nonnull Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        float damage = DAMAGE + SkyCollectionHelper.getSkyNoiseDistribution(level, pos) * SKY_NOISE_DAMAGE;
        DamageSource source = attacker instanceof Player player ? level.damageSources().playerAttack(player)
                : attacker != null ? level.damageSources().mobAttack(attacker) : DamageSourceAS.stellar(level);
        int fireAspect = attacker != null
                ? EnchantmentHelper.getEnchantmentLevel(Enchantments.FIRE_ASPECT, attacker) : 0;
        AABB area = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ())
                .inflate(RADIUS, RADIUS / 2, RADIUS);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area, EntitySelector.ENTITY_STILL_ALIVE)) {
            if (living == attacker || living instanceof Player player && isSafe(player, attacker)) continue;
            double distance = living.getBoundingBox().getCenter().distanceTo(at) / RADIUS;
            float dealt = (1F - Mth.clamp((float) distance, 0F, 1F)) * damage;
            if (dealt <= 0.5F) continue;
            DamageUtil.attackEntityFrom(living, source, dealt);
            if (fireAspect > 0 && !living.isOnFire()) {
                living.setSecondsOnFire(fireAspect * 4);
            }
        }
        PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.CELESTIAL_STRIKE, pos),
                level, pos, EFFECT_RANGE);
    }

    private static boolean isSafe(@Nonnull Player player, @Nullable LivingEntity attacker) {
        return player.isSpectator() || player.isCreative() || attacker != null && player.isAlliedTo(attacker);
    }
}
