package hellfirepvp.astralsorcery.common.perk;

import hellfirepvp.astralsorcery.common.util.entity.EntityUtils;
import hellfirepvp.astralsorcery.common.util.tick.ITickHandler;
import hellfirepvp.astralsorcery.common.util.tick.TimeoutListContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;

import java.util.UUID;
import java.util.function.Consumer;

public class PerkCooldownHelper {
    private static final TimeoutListContainer<UUID, ResourceLocation> perkCooldowns = new TimeoutListContainer<UUID, ResourceLocation>(new PerkTimeoutHandler(LogicalSide.SERVER), TickEvent.Type.SERVER);
    private static final TimeoutListContainer<UUID, ResourceLocation> perkCooldownsClient = new TimeoutListContainer<UUID, ResourceLocation>(new PerkTimeoutHandler(LogicalSide.CLIENT), TickEvent.Type.CLIENT);

    private PerkCooldownHelper() {
    }

    public static void attachTickListeners(Consumer<ITickHandler> registrar) {
        registrar.accept(perkCooldowns);
    }

    public static void attachClientTickListeners(Consumer<ITickHandler> registrar) {
        registrar.accept(perkCooldownsClient);
    }

    public static void clearCache(LogicalSide side) {
        if (side.isClient()) {
            perkCooldownsClient.clear();
        } else {
            perkCooldowns.clear();
        }
    }

    public static void removeAllCooldowns(Player player, LogicalSide side) {
        UUID playerUUID = player.getUUID();
        if (side.isClient()) {
            if (perkCooldownsClient.hasList(playerUUID)) {
                perkCooldownsClient.removeList(playerUUID);
            }
        } else if (perkCooldowns.hasList(playerUUID)) {
            perkCooldowns.removeList(playerUUID);
        }
    }

    public static void removePerkCooldowns(LogicalSide side, AbstractPerk perk) {
        if (!(perk instanceof CooldownPerk)) {
            return;
        }
        TimeoutListContainer<UUID, ResourceLocation> container = side.isClient() ? perkCooldownsClient : perkCooldowns;
        container.removeList(key -> key.equals(perk.getRegistryName()));
    }

    public static boolean isCooldownActiveForPlayer(Player player, AbstractPerk perk) {
        if (!(perk instanceof CooldownPerk)) {
            return false;
        }
        TimeoutListContainer<UUID, ResourceLocation> container = player.level().isClientSide ? perkCooldownsClient : perkCooldowns;
        UUID playerUUID = player.getUUID();
        return container.hasList(playerUUID) && container.getOrCreateList(playerUUID).contains(perk.getRegistryName());
    }

    public static void setCooldownActiveForPlayer(Player player, AbstractPerk perk, int cooldownTicks) {
        if (!(perk instanceof CooldownPerk)) {
            return;
        }
        TimeoutListContainer<UUID, ResourceLocation> container = player.level().isClientSide ? perkCooldownsClient : perkCooldowns;
        UUID playerUUID = player.getUUID();
        container.getOrCreateList(playerUUID).setOrAddTimeout(cooldownTicks, perk.getRegistryName());
    }

    public static void forceSetCooldownForPlayer(Player player, AbstractPerk perk, int cooldownTicks) {
        UUID playerUUID;
        if (!(perk instanceof CooldownPerk)) {
            return;
        }
        TimeoutListContainer<UUID, ResourceLocation> container = player.level().isClientSide ? perkCooldownsClient : perkCooldowns;
        if (!container.getOrCreateList(playerUUID = player.getUUID()).setTimeout(cooldownTicks, perk.getRegistryName())) {
            PerkCooldownHelper.setCooldownActiveForPlayer(player, perk, cooldownTicks);
        }
    }

    public static int getActiveCooldownForPlayer(Player player, AbstractPerk perk) {
        UUID playerUUID;
        if (!(perk instanceof CooldownPerk)) {
            return -1;
        }
        TimeoutListContainer<UUID, ResourceLocation> container = player.level().isClientSide ? perkCooldownsClient : perkCooldowns;
        if (!container.hasList(playerUUID = player.getUUID())) {
            return -1;
        }
        return container.getOrCreateList(playerUUID).getTimeout(perk.getRegistryName());
    }

    public static class PerkTimeoutHandler
    implements TimeoutListContainer.ContainerTimeoutDelegate<UUID, ResourceLocation> {
        private final LogicalSide side;

        public PerkTimeoutHandler(LogicalSide side) {
            this.side = side;
        }

        @Override
        public void onContainerTimeout(UUID playerUUID, ResourceLocation key) {
            Player player = this.side.isClient() ? EntityUtils.getPlayerClient(playerUUID)
                    : EntityUtils.getPlayerServer(playerUUID);
            if (player != null) {
                PerkTree.PERK_TREE.getPerk(this.side, key).ifPresent(perk -> {
                    if (perk instanceof CooldownPerk) {
                        ((CooldownPerk)(perk)).onCooldownTimeout(player);
                    }
                });
            }
        }
    }
}
