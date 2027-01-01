/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import hellfirepvp.astralsorcery.common.data.world.GatewayHandler;
import hellfirepvp.astralsorcery.common.tile.BlockEntityGateway;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/** Asks the server to bring the player from the gateway they stand on to another one. */
public record PktGatewayTeleport(@Nonnull ResourceKey<Level> dimension, @Nonnull BlockPos pos) {

    /** The height of the platform. */
    private static final double PLATFORM_HEIGHT = 1D / 16D;

    public static void encode(@Nonnull PktGatewayTeleport pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeResourceKey(pkt.dimension);
        buf.writeBlockPos(pkt.pos);
    }

    @Nonnull
    public static PktGatewayTeleport decode(@Nonnull FriendlyByteBuf buf) {
        return new PktGatewayTeleport(buf.readResourceKey(Registries.DIMENSION), buf.readBlockPos());
    }

    public static void handle(@Nonnull PktGatewayTeleport pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                teleport(player, pkt.dimension, pkt.pos);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    /** @return whether the player was allowed to travel there */
    public static boolean teleport(@Nonnull ServerPlayer player, @Nonnull ResourceKey<Level> dimension,
                                   @Nonnull BlockPos pos) {
        if (!(player.level().getBlockEntity(player.blockPosition()) instanceof BlockEntityGateway from)
                || !from.isComplete()) {
            return false;
        }
        ServerLevel target = player.server.getLevel(dimension);
        GatewayHandler gateways = GatewayHandler.get(player.server);
        GatewayNode node = gateways.getGateway(dimension, pos);
        if (target == null || node == null || !node.hasAccess(player)) return false;
        if (!(target.getBlockEntity(pos) instanceof BlockEntityGateway)) {
            gateways.removeGateway(dimension, pos); // The world was changed without the game noticing
            return false;
        }
        if (target != player.level() && !ForgeHooks.onTravelToDimension(player, dimension)) return false;

        player.setShiftKeyDown(false);
        player.teleportTo(target, pos.getX() + 0.5, pos.getY() + PLATFORM_HEIGHT, pos.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        return true;
    }
}
