package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.config.base.ConfigEntry;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyBleed
extends KeyPerk {
    private static final int defaultBleedDuration = 40;
    private static final float defaultBleedChance = 0.25f;
    public static final Config CONFIG = new Config("key.bleed");

    public KeyBleed(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(this::onAttack);
    }

    private void onAttack(LivingHurtEvent event) {
        LogicalSide side;
        Player player;
        PlayerProgress prog;
        DamageSource source = event.getSource();
        if (source.getEntity() != null && source.getEntity() instanceof Player && (prog = ResearchHelper.getProgress(player = (Player) source.getEntity(), side = getSide(player))).getPerkData().hasPerkEffect(this)) {
            LivingEntity target = event.getEntity();
            double chance = CONFIG.bleedChance.get();
            chance = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_BLEED_CHANCE, (float)chance);
            if ((double)rand.nextFloat() < chance) {
                MobEffectInstance pe;
                int stackCap = 3;
                stackCap = Math.round(PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_BLEED_STACKS, stackCap));
                int duration = CONFIG.bleedDuration.get();
                duration = Math.round(PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, PerkAttributeTypesAS.ATTR_TYPE_BLEED_DURATION, duration));
                int setAmplifier = 0;
                if (target.hasEffect(EffectsAS.EFFECT_BLEED.get()) && (pe = target.getEffect(EffectsAS.EFFECT_BLEED.get())) != null) {
                    setAmplifier = Math.min(pe.getAmplifier() + 1, stackCap - 1);
                }
                target.addEffect(new MobEffectInstance(EffectsAS.EFFECT_BLEED.get(), duration, setAmplifier, false, true));
            }
        }
    }

    private static class Config
    extends ConfigEntry {
        private ForgeConfigSpec.IntValue bleedDuration;
        private ForgeConfigSpec.DoubleValue bleedChance;

        private Config(String section) {
            super(section);
        }

        @Override
        public void createEntries(ForgeConfigSpec.Builder cfgBuilder) {
            this.bleedDuration = cfgBuilder.comment("Defines the duration of the bleeding effect when applied. Refreshes this duration when a it is applied again").defineInRange("bleedDuration", 40, 5, 400);
            this.bleedChance = cfgBuilder.comment("Defines the base chance a bleed can/is applied when an entity is being hit by this entity").defineInRange("bleedChance", 0.25, 0.01, 1.0);
        }
    }
}
