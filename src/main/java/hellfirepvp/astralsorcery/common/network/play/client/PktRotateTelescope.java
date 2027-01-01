package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/** Turns a telescope by an eighth. The players looking through it see the change once its block entity is synced. */
public class PktRotateTelescope {

    public static final double MAX_DISTANCE_SQ = 8D * 8D;

    private final BlockPos pos;
    private final boolean clockwise;

    public PktRotateTelescope(@Nonnull BlockPos pos, boolean clockwise) {
        this.pos = pos;
        this.clockwise = clockwise;
    }

    public static void encode(@Nonnull PktRotateTelescope pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeBlockPos(pkt.pos);
        buf.writeBoolean(pkt.clockwise);
    }

    @Nonnull
    public static PktRotateTelescope decode(@Nonnull FriendlyByteBuf buf) {
        return new PktRotateTelescope(buf.readBlockPos(), buf.readBoolean());
    }

    public static void handle(@Nonnull PktRotateTelescope pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.distanceToSqr(Vec3.atCenterOf(pkt.pos)) <= MAX_DISTANCE_SQ
                    && player.level().isLoaded(pkt.pos)
                    && player.level().getBlockEntity(pkt.pos) instanceof BlockEntityTelescope telescope) {
                telescope.setRotation(pkt.clockwise ? telescope.getRotation().nextClockwise()
                        : telescope.getRotation().nextCounterClockwise());
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
