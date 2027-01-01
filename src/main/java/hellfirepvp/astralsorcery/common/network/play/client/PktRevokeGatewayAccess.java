/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.common.tile.BlockEntityGateway;
import hellfirepvp.astralsorcery.common.util.PlayerReference;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.function.Supplier;

/** Takes the access of a player to the locked gateway its owner stands on. */
public record PktRevokeGatewayAccess(@Nonnull UUID revoked) {

    public static void encode(@Nonnull PktRevokeGatewayAccess pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeUUID(pkt.revoked);
    }

    @Nonnull
    public static PktRevokeGatewayAccess decode(@Nonnull FriendlyByteBuf buf) {
        return new PktRevokeGatewayAccess(buf.readUUID());
    }

    public static void handle(@Nonnull PktRevokeGatewayAccess pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                revoke(player, pkt.revoked);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static void revoke(@Nonnull ServerPlayer player, @Nonnull UUID revoked) {
        if (player.level().getBlockEntity(player.blockPosition()) instanceof BlockEntityGateway gateway
                && gateway.isLocked() && gateway.isOwner(player)) {
            PlayerReference removed = gateway.removeAllowedUser(revoked);
            if (removed != null) {
                player.sendSystemMessage(Component.translatable("astralsorcery.misc.link.gateway.unlink",
                        removed.getPlayerName()).withStyle(ChatFormatting.GREEN));
            }
        }
    }
}
