/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.effect.TimeStopEffects;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopZone;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Supplier;

/** Server → client: all places in the dimension of the player where the time is stopped. */
public class PktSyncTimeStopZones {

    private final List<TimeStopZone> zones;

    public PktSyncTimeStopZones(@Nonnull List<TimeStopZone> zones) {
        this.zones = List.copyOf(zones);
    }

    @Nonnull
    public List<TimeStopZone> getZones() {
        return zones;
    }

    public static void encode(@Nonnull PktSyncTimeStopZones pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeCollection(pkt.zones, (out, zone) -> zone.write(out));
    }

    @Nonnull
    public static PktSyncTimeStopZones decode(@Nonnull FriendlyByteBuf buf) {
        return new PktSyncTimeStopZones(buf.readList(TimeStopZone::read));
    }

    public static void handle(@Nonnull PktSyncTimeStopZones pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> TimeStopEffects.INSTANCE.setZones(pkt.zones));
        ctx.get().setPacketHandled(true);
    }
}
