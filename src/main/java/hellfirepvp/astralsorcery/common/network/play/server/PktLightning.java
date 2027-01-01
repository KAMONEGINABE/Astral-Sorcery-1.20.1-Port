/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.function.Supplier;

/** Server → client: a lightning bolt between any two points. */
public class PktLightning {

    private final Vec3 from;
    private final Vec3 to;
    private final int color;

    public PktLightning(@Nonnull Vec3 from, @Nonnull Vec3 to, int color) {
        this.from = from;
        this.to = to;
        this.color = color;
    }

    @Nonnull
    public Vec3 getFrom() {
        return from;
    }

    @Nonnull
    public Vec3 getTo() {
        return to;
    }

    public int getColor() {
        return color;
    }

    public static void encode(@Nonnull PktLightning pkt, @Nonnull FriendlyByteBuf buf) {
        writeVec(buf, pkt.from);
        writeVec(buf, pkt.to);
        buf.writeInt(pkt.color);
    }

    @Nonnull
    public static PktLightning decode(@Nonnull FriendlyByteBuf buf) {
        return new PktLightning(readVec(buf), readVec(buf), buf.readInt());
    }

    private static void writeVec(@Nonnull FriendlyByteBuf buf, @Nonnull Vec3 vec) {
        buf.writeDouble(vec.x);
        buf.writeDouble(vec.y);
        buf.writeDouble(vec.z);
    }

    @Nonnull
    private static Vec3 readVec(@Nonnull FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(@Nonnull PktLightning pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> EffectHelper.lightning(pkt.from, pkt.to, new Color(pkt.color), 8, 0.4F, 12));
        ctx.get().setPacketHandled(true);
    }
}
