/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Server → Client: Syncs the player's current starlight charge level.
 * Used to update the HUD starlight gauge. Sent periodically when the
 * player's starlight level changes (standing under open sky at night,
 * near collector crystals, etc.).
 */
public class PktSyncStarlightCharge {

    /** Current charge [0, 1]. */
    private final float chargeLevel;
    /** Maximum charge capacity (can grow with perks). */
    private final float maxCharge;

    public PktSyncStarlightCharge(float chargeLevel, float maxCharge) {
        this.chargeLevel = chargeLevel;
        this.maxCharge = maxCharge;
    }

    public static void encode(@Nonnull PktSyncStarlightCharge pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeFloat(pkt.chargeLevel);
        buf.writeFloat(pkt.maxCharge);
    }

    @Nonnull
    public static PktSyncStarlightCharge decode(@Nonnull FriendlyByteBuf buf) {
        return new PktSyncStarlightCharge(buf.readFloat(), buf.readFloat());
    }

    public static void handle(@Nonnull PktSyncStarlightCharge pkt,
                               @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktSyncStarlightCharge pkt) {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            AlignmentChargeHandler.INSTANCE.receiveCharge(player, pkt.chargeLevel, pkt.maxCharge);
        }
    }

    public float getChargeLevel() { return chargeLevel; }
    public float getMaxCharge() { return maxCharge; }
}
