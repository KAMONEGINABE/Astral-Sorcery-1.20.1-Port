package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.effect.LaunchEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/** Server to client: an entity is launched. Vanilla's packet doesn't allow speeds as high as this. */
public class PktShootEntity {

    private final int entityId;
    @Nonnull
    private final Vec3 motion;
    private final float strength;

    public PktShootEntity(int entityId, @Nonnull Vec3 motion, float strength) {
        this.entityId = entityId;
        this.motion = motion;
        this.strength = strength;
    }

    public static void encode(@Nonnull PktShootEntity pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.entityId);
        buf.writeDouble(pkt.motion.x);
        buf.writeDouble(pkt.motion.y);
        buf.writeDouble(pkt.motion.z);
        buf.writeFloat(pkt.strength);
    }

    @Nonnull
    public static PktShootEntity decode(@Nonnull FriendlyByteBuf buf) {
        return new PktShootEntity(buf.readVarInt(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                buf.readFloat());
    }

    public static void handle(@Nonnull PktShootEntity pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktShootEntity pkt) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        Entity entity = Minecraft.getInstance().level.getEntity(pkt.entityId);
        if (entity != null) {
            entity.setDeltaMovement(pkt.motion);
            LaunchEffects.play(entity, pkt.strength);
        }
    }
}
