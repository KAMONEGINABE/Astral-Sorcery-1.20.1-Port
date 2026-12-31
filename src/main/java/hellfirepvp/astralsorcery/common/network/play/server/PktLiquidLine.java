package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.effect.LiquidEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Shows a liquid that moves in a line, e.g. from a lightwell to a chalice.
 */
public record PktLiquidLine(@Nonnull Vec3 from, @Nonnull Vec3 to, @Nonnull FluidStack fluid) {

    public static void encode(@Nonnull PktLiquidLine pkt, @Nonnull FriendlyByteBuf buf) {
        writeVec(buf, pkt.from);
        writeVec(buf, pkt.to);
        buf.writeFluidStack(pkt.fluid);
    }

    @Nonnull
    public static PktLiquidLine decode(@Nonnull FriendlyByteBuf buf) {
        return new PktLiquidLine(readVec(buf), readVec(buf), buf.readFluidStack());
    }

    public static void handle(@Nonnull PktLiquidLine pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktLiquidLine pkt) {
        LiquidEffects.playLine(pkt.from, pkt.to, pkt.fluid);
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
}
