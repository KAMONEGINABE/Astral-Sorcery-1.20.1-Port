package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.PlayerAffectionFlags;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperTemporaryFlight;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;

/** Lets players fly. Corrupted, it keeps everyone on the ground. */
public class CEffectVicio extends ConstellationEffect implements ConstellationEffectStatus {

    /** Set for players that fly because of this ritual. */
    public static final ResourceLocation AFFECTION = AstralSorcery.key("ritual_vicio");
    public static final Config CONFIG = new Config("vicio", 24, 16);

    public CEffectVicio() {
        super(ConstellationsAS.VICIO);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {}

    @Override
    public void runStatusEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                @Nonnull ConstellationEffectProperties properties) {
        AABB area = getArea(pos, properties);
        if (!properties.isCorrupted()) {
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
                EventHelperTemporaryFlight.allowFlight(player);
                PlayerAffectionFlags.markAffected(player, AFFECTION);
                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    player.onUpdateAbilities();
                }
            }
            return;
        }
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (entity instanceof ServerPlayer player && player.gameMode.isSurvival()
                    && player.getAbilities().mayfly) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 9));
            entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 9));
        }
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }
}
