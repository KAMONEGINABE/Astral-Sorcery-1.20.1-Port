/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.gateway;

import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** The gateways the server told this client about. */
public final class ClientGatewayCache {

    private static Map<ResourceKey<Level>, Collection<GatewayNode>> gateways = Map.of();

    private ClientGatewayCache() {}

    public static void update(@Nonnull Map<ResourceKey<Level>, Collection<GatewayNode>> known) {
        gateways = Map.copyOf(known);
    }

    public static void clear() {
        gateways = Map.of();
    }

    /** Never changes; a change of the gateways replaces it. */
    @Nonnull
    public static Map<ResourceKey<Level>, Collection<GatewayNode>> getGateways() {
        return gateways;
    }

    @Nullable
    public static GatewayNode getGateway(@Nonnull ResourceKey<Level> dimension, @Nonnull BlockPos pos) {
        return gateways.getOrDefault(dimension, List.of()).stream()
                .filter(node -> node.pos().equals(pos)).findFirst().orElse(null);
    }
}
