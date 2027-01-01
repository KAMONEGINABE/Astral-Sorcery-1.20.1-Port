package hellfirepvp.astralsorcery.common.perk.node.root;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.RootPerk;
import hellfirepvp.astralsorcery.common.perk.tick.PlayerTickPerk;
import hellfirepvp.astralsorcery.common.util.DiminishingMultiplier;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.LogicalSide;

public class RootVicio
extends RootPerk
implements PlayerTickPerk {
    public static final RootPerk.Config CONFIG = new RootPerk.Config("root.vicio");
    private final Map<ResourceLocation, Map<UUID, Integer>> moveTrackMap = new HashMap<ResourceLocation, Map<UUID, Integer>>();

    public RootVicio(ResourceLocation name, float x, float y) {
        super(name, CONFIG, ConstellationsAS.VICIO, x, y);
    }

    @Override
    @Nonnull
    protected DiminishingMultiplier createMultiplier() {
        return new DiminishingMultiplier(10000L, 0.065f, 0.003f, 0.2f);
    }

    @Override
    public void removePerkLogic(Player player, LogicalSide side) {
        super.removePerkLogic(player, side);
        if (side.isServer()) {
            this.moveTrackMap.computeIfAbsent(Stats.WALK_ONE_CM, s -> new HashMap<>()).remove(player.getUUID());
            this.moveTrackMap.computeIfAbsent(Stats.SPRINT_ONE_CM, s -> new HashMap<>()).remove(player.getUUID());
            this.moveTrackMap.computeIfAbsent(Stats.FLY_ONE_CM, s -> new HashMap<>()).remove(player.getUUID());
            this.moveTrackMap.computeIfAbsent(Stats.AVIATE_ONE_CM, s -> new HashMap<>()).remove(player.getUUID());
            this.moveTrackMap.computeIfAbsent(Stats.SWIM_ONE_CM, s -> new HashMap<>()).remove(player.getUUID());
        }
    }

    @Override
    public void clearCaches(LogicalSide side) {
        super.clearCaches(side);
        if (side.isServer()) {
            this.moveTrackMap.clear();
        }
    }

    @Override
    public void onPlayerTick(Player player, LogicalSide side) {
        if (!side.isServer() || !(player instanceof ServerPlayer)) {
            return;
        }
        UUID uuid = player.getUUID();
        ServerPlayer sPlayer = (ServerPlayer)player;
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        ServerStatsCounter mgr = sPlayer.getStats();
        int walked = mgr.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM));
        int sprint = mgr.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM));
        int flown = mgr.getValue(Stats.CUSTOM.get(Stats.FLY_ONE_CM));
        int elytra = mgr.getValue(Stats.CUSTOM.get(Stats.AVIATE_ONE_CM));
        int swam = mgr.getValue(Stats.CUSTOM.get(Stats.SWIM_ONE_CM));
        int lastWalked = this.moveTrackMap.computeIfAbsent(Stats.WALK_ONE_CM, s -> new HashMap<>()).computeIfAbsent(uuid, u -> walked);
        int lastSprint = this.moveTrackMap.computeIfAbsent(Stats.SPRINT_ONE_CM, s -> new HashMap<>()).computeIfAbsent(uuid, u -> sprint);
        int lastFly = this.moveTrackMap.computeIfAbsent(Stats.FLY_ONE_CM, s -> new HashMap<>()).computeIfAbsent(uuid, u -> flown);
        int lastElytra = this.moveTrackMap.computeIfAbsent(Stats.AVIATE_ONE_CM, s -> new HashMap<>()).computeIfAbsent(uuid, u -> elytra);
        int lastSwam = this.moveTrackMap.computeIfAbsent(Stats.SWIM_ONE_CM, s -> new HashMap<>()).computeIfAbsent(uuid, u -> swam);
        float added = 0.0f;
        if (walked > lastWalked) {
            if ((added += Math.min((float)(walked - lastWalked), 500.0f)) >= 500.0f) {
                added = 500.0f;
            }
            added *= 0.9f;
            this.moveTrackMap.get(Stats.WALK_ONE_CM).put(uuid, walked);
        }
        if (sprint > lastSprint) {
            if ((added += Math.min((float)(sprint - lastSprint), 500.0f)) >= 500.0f) {
                added = 500.0f;
            }
            added *= 0.8f;
            this.moveTrackMap.get(Stats.SPRINT_ONE_CM).put(uuid, sprint);
        }
        if (flown > lastFly) {
            added += Math.min((float)(flown - lastFly), 500.0f);
            added *= 0.3f;
            this.moveTrackMap.get(Stats.FLY_ONE_CM).put(uuid, flown);
        }
        if (elytra > lastElytra) {
            added += Math.min((float)(elytra - lastElytra), 500.0f);
            added *= 0.55f;
            this.moveTrackMap.get(Stats.AVIATE_ONE_CM).put(uuid, elytra);
        }
        if (swam > lastSwam) {
            added += Math.min((float)(swam - lastSwam), 500.0f);
            added *= 1.2f;
            this.moveTrackMap.get(Stats.SWIM_ONE_CM).put(uuid, swam);
        }
        if (added > 0.0f) {
            added *= 0.02f;
            added = (float)((double)added * getExpMultiplier());
            added *= getDiminishingReturns(player);
            added *= PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EFFECT);
            added *= PerkAttributeHelper.getOrCreateMap(player, side).getModifier(player, prog, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP);
            added = AttributeEvent.postProcessModded(player, PerkAttributeTypesAS.ATTR_TYPE_INC_PERK_EXP, added);
            ResearchManager.modifyExp((ServerPlayer) player, added);
        }
    }
}
