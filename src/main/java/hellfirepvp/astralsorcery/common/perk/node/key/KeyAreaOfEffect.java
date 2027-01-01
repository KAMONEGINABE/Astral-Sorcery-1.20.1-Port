package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.mixin.accessor.ThrownTridentAccessor;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.EventFlags;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeMap;
import hellfirepvp.astralsorcery.common.util.DamageUtil;
import hellfirepvp.astralsorcery.common.util.PlayerUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.SweepingEdgeEnchantment;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyAreaOfEffect
extends KeyAddEnchantment {
    public KeyAreaOfEffect(ResourceLocation name, float x, float y) {
        super(name, x, y);
        addEnchantment(Enchantments.SWEEPING_EDGE, 2);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.HIGH, this::onDamage);
    }

    private void onDamage(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (EventFlags.SWEEP_ATTACK.isSet() || !source.isIndirect() || !(source.getEntity() instanceof Player player)) {
            return;
        }
        LogicalSide side = getSide(player);
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        if (prog.getPerkData().hasPerkEffect(this)) {
            LivingEntity attacked = event.getEntity();
            float sweepingPercentage;
            if (source.getDirectEntity() instanceof ThrownTridentAccessor trident) {
                int sweepLevel = trident.astralsorcery$getTridentItem().getEnchantmentLevel(Enchantments.SWEEPING_EDGE);
                sweepingPercentage = sweepLevel > 0 ? SweepingEdgeEnchantment.getSweepingDamageRatio(sweepLevel) : 0F;
            } else {
                sweepingPercentage = EnchantmentHelper.getSweepingDamageRatio(player);
            }
            if (sweepingPercentage > 0F) {
                PerkAttributeMap map = PerkAttributeHelper.getOrCreateMap(player, side);
                float effect = map.getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT);
                float toApply = event.getAmount() * sweepingPercentage * effect;
                float range = 2.5F * effect;
                EventFlags.SWEEP_ATTACK.executeWithFlag(() -> {
                    for (LivingEntity target : attacked.level().getEntitiesOfClass(LivingEntity.class,
                            attacked.getBoundingBox().inflate(range, range / 2F, range))) {
                        if (PlayerUtils.canPlayerAttackServer(player, target) && !player.equals(target)) {
                            DamageUtil.attackEntityFrom(target, source, toApply);
                        }
                    }
                });
            }
        }
    }
}
