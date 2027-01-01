package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Supplier;

/** Shows the blocks at the positions through walls. */
public record PktOreScan(@Nonnull List<BlockPos> positions) {

    public static void encode(@Nonnull PktOreScan pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeCollection(pkt.positions, FriendlyByteBuf::writeBlockPos);
    }

    @Nonnull
    public static PktOreScan decode(@Nonnull FriendlyByteBuf buf) {
        return new PktOreScan(buf.readList(FriendlyByteBuf::readBlockPos));
    }

    public static void handle(@Nonnull PktOreScan pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktOreScan pkt) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        RandomSource random = level.random;
        for (BlockPos pos : pkt.positions) {
            EffectHelper.tumblingBlock(Vec3.atCenterOf(pos).add(random.nextFloat() - random.nextFloat(),
                    random.nextFloat() - random.nextFloat(), random.nextFloat() - random.nextFloat()),
                    level.getBlockState(pos), 40 + random.nextInt(10));
        }
    }
}
