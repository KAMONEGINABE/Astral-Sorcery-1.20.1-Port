/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.data.world;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncGatewayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All working gateways of the server, whether their chunks are loaded or not. Players get the list
 * when they join and whenever it changes.
 */
@Mod.EventBusSubscriber(modid = AstralSorcery.MODID)
public class GatewayHandler extends SavedData {

    private static final String DATA_ID = AstralSorcery.MODID + "_gateway_network";

    private final Map<ResourceKey<Level>, Map<BlockPos, GatewayNode>> gateways = new HashMap<>();

    @Nonnull
    public static GatewayHandler get(@Nonnull MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(GatewayHandler::load, GatewayHandler::new, DATA_ID);
    }

    /** Adds the gateway or replaces what was known about it. */
    public void updateGateway(@Nonnull ResourceKey<Level> dimension, @Nonnull GatewayNode node) {
        GatewayNode previous = gateways.computeIfAbsent(dimension, key -> new HashMap<>()).put(node.pos(), node);
        if (!node.equals(previous)) {
            onChange();
        }
    }

    public void removeGateway(@Nonnull ResourceKey<Level> dimension, @Nonnull BlockPos pos) {
        Map<BlockPos, GatewayNode> nodes = gateways.get(dimension);
        if (nodes != null && nodes.remove(pos) != null) {
            if (nodes.isEmpty()) {
                gateways.remove(dimension);
            }
            onChange();
        }
    }

    @Nullable
    public GatewayNode getGateway(@Nonnull ResourceKey<Level> dimension, @Nonnull BlockPos pos) {
        return gateways.getOrDefault(dimension, Map.of()).get(pos);
    }

    private void onChange() {
        setDirty();
        PacketChannel.sendToAll(createPacket());
    }

    @Nonnull
    private PktSyncGatewayList createPacket() {
        Map<ResourceKey<Level>, Collection<GatewayNode>> nodes = new HashMap<>();
        gateways.forEach((dimension, inDimension) -> nodes.put(dimension, List.copyOf(inDimension.values())));
        return new PktSyncGatewayList(nodes);
    }

    @SubscribeEvent
    public static void onLogin(@Nonnull PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketChannel.sendToPlayer(get(player.server).createPacket(), player);
        }
    }

    @Nonnull
    @Override
    public CompoundTag save(@Nonnull CompoundTag compound) {
        CompoundTag dimensions = new CompoundTag();
        gateways.forEach((dimension, nodes) -> {
            ListTag list = new ListTag();
            nodes.values().forEach(node -> list.add(node.write()));
            dimensions.put(dimension.location().toString(), list);
        });
        compound.put("dimensions", dimensions);
        return compound;
    }

    @Nonnull
    public static GatewayHandler load(@Nonnull CompoundTag compound) {
        GatewayHandler handler = new GatewayHandler();
        CompoundTag dimensions = compound.getCompound("dimensions");
        for (String name : dimensions.getAllKeys()) {
            ResourceLocation key = ResourceLocation.tryParse(name);
            if (key == null) continue;
            Map<BlockPos, GatewayNode> nodes = new HashMap<>();
            for (Tag tag : dimensions.getList(name, Tag.TAG_COMPOUND)) {
                if (tag instanceof CompoundTag entry) {
                    GatewayNode node = GatewayNode.read(entry);
                    nodes.put(node.pos(), node);
                }
            }
            handler.gateways.put(ResourceKey.create(Registries.DIMENSION, key), nodes);
        }
        return handler;
    }
}
