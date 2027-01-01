package hellfirepvp.astralsorcery.common.perk.node.root;

import hellfirepvp.astralsorcery.mixin.accessor.CombatTrackerAccessor;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import hellfirepvp.astralsorcery.common.util.DiminishingMultiplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

public class RootDiscidia
extends RootPerk {
    public static final RootPerk.Config CONFIG = new RootPerk.Config("root.discidia");

    public RootDiscidia(ResourceLocation name, float x, float y) {
        super(name, CONFIG, ConstellationsAS.DISCIDIA, x, y);
    }

    @Override
    @Nonnull
    protected DiminishingMultiplier createMultiplier() {
        return new DiminishingMultiplier(6000L, 0.075f, 0.025f, 0.15f);
    }

    @Override
    protected void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(EventPriority.LOWEST, this::onDamage);
    }

    private void onDamage(LivingDamageEvent event) {
        DamageSource ds = event.getSource();
        Player player = null;
        if (ds.getDirectEntity() != null && ds.getDirectEntity() instanceof Player) {
            player = (Player) ds.getDirectEntity();
        }
        if (player == null && ds.getEntity() != null && ds.getEntity() instanceof Player) {
            player = (Player) ds.getEntity();
        }
        if (player == null) {
            return;
        }
        LogicalSide side = getSide(player);
        if (!side.isServer()) {
            return;
        }
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        if (!prog.getPerkData().hasPerkEffect(this)) {
            return;
        }
        float mul = 4.0f;
        CombatTracker combat = event.getEntity().getCombatTracker();
        if (((CombatTrackerAccessor) combat).astralsorcery$isInCombat() && combat.getCombatDuration() > 2400) {
            mul = 0.01f;
        }
        float expGain = Math.min(event.getAmount() * mul, 100.0f);
        expGain = (float)((double)expGain * getExpMultiplier());
        expGain *= getDiminishingReturns(player);
        expGain *= PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT);
        expGain *= PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP);
        expGain = AttributeEvent.postProcessModded(player, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP, expGain);
        ResearchManager.modifyExp((ServerPlayer) player, expGain);
    }
}
