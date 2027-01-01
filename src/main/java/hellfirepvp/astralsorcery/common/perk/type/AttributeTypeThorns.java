package hellfirepvp.astralsorcery.common.perk.type;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.modifier.AttributeModifierThorns;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.util.DamageUtil;
import hellfirepvp.astralsorcery.common.util.PlayerUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

public class AttributeTypeThorns
extends PerkAttributeType {
    public AttributeTypeThorns() {
        super(PerkAttributeTypesAS.KEY_ATTR_TYPE_INC_THORNS);
    }

    @Override
    protected void attachListeners(IEventBus eventBus) {
        super.attachListeners(eventBus);
        eventBus.addListener(this::onThronsReflect);
    }

    @Override
    @Nonnull
    public PerkAttributeModifier createModifier(float modifier, ModifierType mode) {
        return new AttributeModifierThorns(this, mode, modifier);
    }

    private void onThronsReflect(LivingHurtEvent event) {
        float dmgReflected;
        LogicalSide side;
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getEntity();
        if (!hasTypeApplied(player, side = getSide(player))) {
            return;
        }
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        float reflectAmount = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, prog, this, 0.0f);
        reflectAmount = AttributeEvent.postProcessModded(player, this, reflectAmount);
        if ((reflectAmount /= 100.0f) <= 0.0f) {
            return;
        }
        reflectAmount = Mth.clamp((float)reflectAmount, 0.0f, 1.0f);
        DamageSource source = event.getSource();
        LivingEntity reflectTarget = null;
        if (source.getDirectEntity() != null && source.getDirectEntity() instanceof LivingEntity && source.getDirectEntity().isAlive()) {
            reflectTarget = (LivingEntity) source.getDirectEntity();
        }
        if (reflectTarget == null && AttributeEvent.postProcessModded(player, this, PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_THORNS_RANGED)) > 1.0f && source.getEntity() != null && source.getEntity() instanceof LivingEntity && source.getEntity().isAlive()) {
            reflectTarget = (LivingEntity) source.getEntity();
        }
        if (reflectTarget != null && (dmgReflected = event.getAmount() * reflectAmount) > 0.0f && !event.getEntity().equals(reflectTarget) && PlayerUtils.canPlayerAttackServer(event.getEntity(), reflectTarget)) {
            DamageUtil.attackEntityFrom(reflectTarget, player.damageSources().thorns(player), dmgReflected);
        }
    }
}
