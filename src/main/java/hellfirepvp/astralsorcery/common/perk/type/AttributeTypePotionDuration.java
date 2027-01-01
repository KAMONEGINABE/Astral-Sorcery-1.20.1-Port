package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.mixin.accessor.MobEffectInstanceAccessor;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.util.Mth;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class AttributeTypePotionDuration
extends PerkAttributeType {
    public AttributeTypePotionDuration() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_POTION_DURATION, true);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(this::onEffect);
    }

    private void onEffect(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof Player player) {
            if (event.getOldEffectInstance() == null) {
                modifyPotionDuration(player, event.getEffectInstance(), event.getEffectInstance());
            } else if (new MobEffectInstance(event.getOldEffectInstance()).update(event.getEffectInstance())) {
                modifyPotionDuration(player, event.getEffectInstance(), event.getOldEffectInstance());
            }
        }
    }

    private void modifyPotionDuration(Player player, MobEffectInstance newSetEffect, MobEffectInstance existingEffect) {
        if (player.level().isClientSide() || newSetEffect.getEffect().getCategory().equals(MobEffectCategory.HARMFUL) || existingEffect.getAmplifier() < newSetEffect.getAmplifier()) {
            return;
        }
        float newDuration = existingEffect.getDuration();
        newDuration = PerkAttributeHelper.getOrCreateMap(player, LogicalSide.SERVER).modifyValue(player, ResearchHelper.getProgress(player, LogicalSide.SERVER), this, newDuration);
        newDuration = AttributeEvent.postProcessModded(player, this, newDuration);
        if (newSetEffect.getDuration() < newDuration
                && (Object) newSetEffect instanceof MobEffectInstanceAccessor accessor) {
            accessor.astralsorcery$setDuration(Mth.floor(newDuration));
        }
    }
}
