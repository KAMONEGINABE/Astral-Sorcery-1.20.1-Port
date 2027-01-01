/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.event;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgressManager;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncPerkTree;
import hellfirepvp.astralsorcery.common.perk.PerkAttributeHelper;
import hellfirepvp.astralsorcery.common.perk.PerkCooldownHelper;
import hellfirepvp.astralsorcery.common.perk.PerkEffectHelper;
import hellfirepvp.astralsorcery.common.perk.PerkLevelManager;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.data.PerkTreeLoader;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;

/** Loads the perk tree with the server, and applies the perks of players for as long as they play. */
public class EventHandlerPerks {

    @SubscribeEvent
    public void onReload(@Nonnull AddReloadListenerEvent event) {
        event.addListener(PerkTreeLoader.INSTANCE);
    }

    @SubscribeEvent
    public void onServerStarted(@Nonnull ServerStartedEvent event) {
        PerkTree.PERK_TREE.setupServerPerkTree();
        PerkLevelManager.loadPerkLevels();
    }

    @SubscribeEvent
    public void onServerStopped(@Nonnull ServerStoppedEvent event) {
        PerkTree.PERK_TREE.clearCache(LogicalSide.SERVER);
        PerkAttributeHelper.clearServer();
        PerkAttributeType.clearCache(LogicalSide.SERVER);
        PerkCooldownHelper.clearCache(LogicalSide.SERVER);
        PerkLevelManager.clearCache(LogicalSide.SERVER);
        ModifierManager.clearServer();
    }

    @SubscribeEvent
    public void onPlayerLogin(@Nonnull PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketChannel.sendToPlayer(PktSyncPerkTree.create(), player);
            PlayerProgressManager.syncProgress(player);
            PerkEffectHelper.onPlayerConnectEvent(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(@Nonnull PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PerkEffectHelper.onPlayerDisconnectEvent(player);
            ModifierManager.onDisconnect(player);
        }
    }
}
