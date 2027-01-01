package hellfirepvp.astralsorcery.common.perk.node.key;

import net.minecraft.tags.DamageTypeTags;
import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyProjectileProximity
extends KeyPerk {
    private static final float defaultCapDistance = 100.0f;
    private static final float defaultMaxAdditionalMultiplier = 0.75f;
    public static final Config CONFIG = new Config("key.proj_proximity");

    public KeyProjectileProximity(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.HIGH, this::onProjDamage);
    }

    private void onProjDamage(LivingHurtEvent event) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        DamageSource source;
        if (event.getSource().is(DamageTypeTags.IS_PROJECTILE) && (source = event.getSource()).getEntity() != null && source.getEntity() instanceof Player && (prog = ResearchHelper.getProgress(player = (Player) source.getEntity(), side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            float added = CONFIG.maxAdditionalMultiplier.get().floatValue();
            added *= PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT);
            float capDstSq = CONFIG.capDistance.get().floatValue();
            float dst = -((float)player.distanceToSqr(event.getEntity()) - capDstSq);
            if ((dst /= capDstSq) < 0.0f) {
                dst /= 10.0f;
            }
            dst = Math.max(0.0f, 1.0f + dst);
            float amt = event.getAmount();
            event.setAmount(amt * Math.max(0.0f, added * dst));
        }
    }

    public static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.DoubleValue capDistance;
        private ForgeConfigSpec.DoubleValue maxAdditionalMultiplier;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.capDistance = cfgBuilder.comment("Defines the distance at which no additional damage is awarded.").defineInRange("capDistance", 100.0, 4.0, 65536.0);
            this.maxAdditionalMultiplier = cfgBuilder.comment("Defines the maximum multiplier that can be reached if the distance when hitting something with projectiles is basically nothing.").defineInRange("maxAdditionalMultiplier", 0.75, (double)0.05f, 5.0);
        }
    }
}
