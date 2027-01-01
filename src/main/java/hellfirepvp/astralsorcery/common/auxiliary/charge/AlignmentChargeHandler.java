/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.auxiliary.charge;

import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.AttributeEvent;
import hellfirepvp.astralsorcery.common.lib.PerkAttributeTypesAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncStarlightCharge;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyChargeBalancing;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks per-player alignment charge — the secondary resource consumed by
 * mantle constellation effects and certain perks.
 *
 * <p>Charge regenerates each player tick, scaled by time-of-day and
 * whether the player is underground. Charge is lost when effects are used
 * (via {@link #drainCharge}) and is capped at {@link #MAX_CHARGE}.</p>
 *
 * <p>1.16 → 1.20 changes:
 * Replaced observerlib ITickHandler with @SubscribeEvent PlayerTickEvent;
 * PlayerEntity → Player, getUniqueID → getUUID,
 * getEntityWorld → level(), getPosition → blockPosition(),
 * DayTimeHelper → CelestialHandler, MathHelper → Mth,
 * Heightmap.Type → Heightmap.Types.</p>
 */
public class AlignmentChargeHandler {

    public static final AlignmentChargeHandler INSTANCE = new AlignmentChargeHandler();
    public static final float MAX_CHARGE = 1000F;

    private static final Map<LogicalSide, Map<UUID, Float>> maximumCharge = new HashMap<>();
    private static final Map<LogicalSide, Map<UUID, Float>> currentCharge = new HashMap<>();

    // Cached once after registry freeze; avoids a PerkTree map lookup every tick per player.

    private AlignmentChargeHandler() {}

    public void updateMaximum(Player player, LogicalSide side) {
        float cap = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player,
                ResearchHelper.getProgress(player, side), PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_MAXIMUM,
                MAX_CHARGE);
        cap = Math.max(0F, AttributeEvent.postProcessModded(player,
                PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_MAXIMUM, cap));
        maximumCharge.computeIfAbsent(side, s -> new HashMap<>()).put(player.getUUID(), cap);
        if (getCurrentCharge(player, side) > cap) {
            currentCharge.computeIfAbsent(side, s -> new HashMap<>()).put(player.getUUID(), cap);
        }
    }

    public void receiveCharge(Player player, float charge, float maximum) {
        maximumCharge.computeIfAbsent(LogicalSide.CLIENT, s -> new HashMap<>()).put(player.getUUID(), maximum);
        currentCharge.computeIfAbsent(LogicalSide.CLIENT, s -> new HashMap<>()).put(player.getUUID(), charge);
    }

    // ---- Query ----

    public float getMaximumCharge(Player player, LogicalSide side) {
        return maximumCharge.computeIfAbsent(side, s -> new HashMap<>())
                .computeIfAbsent(player.getUUID(), uuid -> MAX_CHARGE);
    }

    public float getCurrentCharge(Player player, LogicalSide side) {
        if (player.isCreative() || player.isSpectator()) {
            return getMaximumCharge(player, side);
        }
        return currentCharge.computeIfAbsent(side, s -> new HashMap<>())
                .computeIfAbsent(player.getUUID(), uuid -> MAX_CHARGE);
    }

    public float getFilledPercentage(Player player, LogicalSide side) {
        if (player.isCreative() || player.isSpectator()) return 1F;
        float max = getMaximumCharge(player, side);
        float cur = getCurrentCharge(player, side);
        return Mth.clamp(cur / max, 0F, 1F);
    }

    public boolean hasCharge(Player player, LogicalSide side, float charge) {
        if (player.isCreative() || player.isSpectator()) return true;
        return getCurrentCharge(player, side) >= charge;
    }

    /**
     * Attempts to drain {@code charge} from the player.
     * If {@code simulate} is true the drain is not actually applied.
     * Returns true if sufficient charge was available.
     */
    public boolean drainCharge(Player player, LogicalSide side, float charge, boolean simulate) {
        if (player.isCreative() || player.isSpectator()) return true;
        float current = getCurrentCharge(player, side);
        if (current < charge) return false;
        if (!simulate) {
            float result = Mth.clamp(current - charge, 0F, getMaximumCharge(player, side));
            currentCharge.computeIfAbsent(side, s -> new HashMap<>()).put(player.getUUID(), result);
        }
        return true;
    }

    // ---- Lifecycle ----

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        for (Map<UUID, Float> map : maximumCharge.values()) {
            map.remove(uuid);
        }
        for (Map<UUID, Float> map : currentCharge.values()) {
            map.remove(uuid);
        }
    }

    // ---- Tick ----

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        if (!(event.player instanceof ServerPlayer player)) return;
        LogicalSide side = LogicalSide.SERVER;
        float current = getCurrentCharge(player, side);
        float max = getMaximumCharge(player, side);
        if (current >= max) return;

        Level level = player.level();
        PlayerProgress progress = ResearchHelper.getProgress(player, side);
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, player.blockPosition().getX(),
                player.blockPosition().getZ());
        boolean underground = surfaceY > player.blockPosition().getY() + 1;
        float dayMultiplier = underground ? 0.85F : 0.3F + 0.7F * DayTimeHelper.getCurrentDaytimeDistribution(level);
        float caveMultiplier = underground ? 0.25F : 1F;
        if (progress.getPerkData().hasPerkEffect(perk -> perk instanceof KeyChargeBalancing)) {
            dayMultiplier = 0.6F + dayMultiplier * 0.4F;
            caveMultiplier = 0.6F + caveMultiplier * 0.4F;
        }
        float regenPerTick = max / 120F * dayMultiplier * caveMultiplier;
        regenPerTick = PerkAttributeHelper.getOrCreateMap(player, side).modifyValue(player, progress,
                PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_REGENERATION, regenPerTick);
        regenPerTick = AttributeEvent.postProcessModded(player,
                PerkAttributeTypesAS.ATTR_TYPE_ALIGNMENT_CHARGE_REGENERATION, regenPerTick);

        current = Math.min(current + regenPerTick, max);
        currentCharge.computeIfAbsent(side, s -> new HashMap<>()).put(player.getUUID(), current);
        PacketChannel.sendToPlayer(new PktSyncStarlightCharge(current, max, regenPerTick > 0 && current < max),
                player);
    }
}
