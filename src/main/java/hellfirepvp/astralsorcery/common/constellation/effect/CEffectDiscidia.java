package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.DamageTypesAS;
import hellfirepvp.astralsorcery.common.lib.TagsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.util.DamageSourceAS;
import hellfirepvp.astralsorcery.common.util.DamageSourceUtil;
import hellfirepvp.astralsorcery.common.util.DamageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;

/** Harms everything around it except for players. Corrupted, it heals monsters instead. */
public class CEffectDiscidia extends ConstellationEffect {

    public static final DiscidiaConfig CONFIG = new DiscidiaConfig();

    public CEffectDiscidia() {
        super(ConstellationsAS.DISCIDIA);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        float damage = CONFIG.damage.get().floatValue();
        BlockEntityRitualPedestal pedestal = getPedestal(level, pos);
        Player owner = pedestal != null ? pedestal.getOwner() : null;
        DamageSource source = owner != null
                ? DamageSourceUtil.withEntityDirect(level, DamageTypesAS.STELLAR, owner)
                : DamageSourceAS.stellar(level);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, getArea(pos, properties),
                e -> e.isAlive() && !e.getType().is(TagsAS.EntityTypes.TECHNICAL))) {
            if (RAND.nextInt(6) != 0) continue;
            if (properties.isCorrupted() && entity instanceof Mob
                    && entity.getType().getCategory() == MobCategory.MONSTER) {
                entity.heal(damage);
                entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1));
            } else if (!(entity instanceof Player)) {
                DamageUtil.shotgunAttack(entity, e -> e.hurt(source, damage));
            }
        }
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }

    public static class DiscidiaConfig extends Config {

        public ForgeConfigSpec.DoubleValue damage;

        DiscidiaConfig() {
            super("discidia", 10, 2);
        }

        @Override
        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            super.createEntries(builder);
            damage = builder.comment("Damage dealt by this ritual at once")
                    .defineInRange("damage", 3.0, 0.1, 128.0);
        }
    }
}
