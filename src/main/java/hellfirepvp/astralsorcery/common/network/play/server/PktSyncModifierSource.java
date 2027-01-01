package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.common.perk.PerkEffectHelper;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.util.data.ByteBufUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Tells a player that something that changes their attributes (a perk, a piece of equipment) was added,
 * removed or replaced.
 */
public class PktSyncModifierSource {

    @Nullable
    private final ModifierSource removed;
    @Nullable
    private final ModifierSource added;

    private PktSyncModifierSource(@Nullable ModifierSource removed, @Nullable ModifierSource added) {
        this.removed = removed;
        this.added = added;
    }

    @Nonnull
    public static PktSyncModifierSource add(@Nonnull ModifierSource source) {
        return new PktSyncModifierSource(null, source);
    }

    @Nonnull
    public static PktSyncModifierSource remove(@Nonnull ModifierSource source) {
        return new PktSyncModifierSource(source, null);
    }

    @Nonnull
    public static PktSyncModifierSource update(@Nonnull ModifierSource existing, @Nonnull ModifierSource newSource) {
        return new PktSyncModifierSource(existing, newSource);
    }

    public static void encode(@Nonnull PktSyncModifierSource pkt, @Nonnull FriendlyByteBuf buf) {
        ByteBufUtils.writeOptional(buf, pkt.removed, ModifierManager::write);
        ByteBufUtils.writeOptional(buf, pkt.added, ModifierManager::write);
    }

    @Nonnull
    public static PktSyncModifierSource decode(@Nonnull FriendlyByteBuf buf) {
        return new PktSyncModifierSource(ByteBufUtils.readOptional(buf, ModifierManager::read),
                ByteBufUtils.readOptional(buf, ModifierManager::read));
    }

    public static void handle(@Nonnull PktSyncModifierSource pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktSyncModifierSource pkt) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (pkt.removed != null && pkt.added != null) {
            PerkEffectHelper.updateSource(player, LogicalSide.CLIENT, pkt.removed, pkt.added);
        } else if (pkt.added != null) {
            PerkEffectHelper.modifySource(player, LogicalSide.CLIENT, pkt.added, PerkEffectHelper.Action.ADD);
        } else if (pkt.removed != null) {
            PerkEffectHelper.modifySource(player, LogicalSide.CLIENT, pkt.removed, PerkEffectHelper.Action.REMOVE);
        }
    }
}
