/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.gateway.ClientGatewayCache;
import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.Map;
import java.util.function.Supplier;

/** Tells players all gateways there are. */
public record PktSyncGatewayList(@Nonnull Map<ResourceKey<Level>, Collection<GatewayNode>> gateways) {

    public static void encode(@Nonnull PktSyncGatewayList pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeMap(pkt.gateways, FriendlyByteBuf::writeResourceKey,
                (buffer, nodes) -> buffer.writeCollection(nodes, (to, node) -> node.write(to)));
    }

    @Nonnull
    public static PktSyncGatewayList decode(@Nonnull FriendlyByteBuf buf) {
        return new PktSyncGatewayList(buf.readMap(buffer -> buffer.readResourceKey(Registries.DIMENSION),
                buffer -> buffer.readList(GatewayNode::read)));
    }

    public static void handle(@Nonnull PktSyncGatewayList pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientGatewayCache.update(pkt.gateways)));
        ctx.get().setPacketHandled(true);
    }
}
