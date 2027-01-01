package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalPerkTree;
import hellfirepvp.astralsorcery.common.data.research.PlayerPerkAllocation;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Asks the server to unlock a perk. The server sends the same packet back once it did, so that the
 * perk tree can play its animation.
 */
public class PktUnlockPerk {

    private final ResourceLocation perkKey;

    public PktUnlockPerk(@Nonnull ResourceLocation perkKey) {
        this.perkKey = perkKey;
    }

    public static void encode(@Nonnull PktUnlockPerk pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeResourceLocation(pkt.perkKey);
    }

    @Nonnull
    public static PktUnlockPerk decode(@Nonnull FriendlyByteBuf buf) {
        return new PktUnlockPerk(buf.readResourceLocation());
    }

    @Nonnull
    public ResourceLocation getPerkKey() {
        return perkKey;
    }

    public static void handle(@Nonnull PktUnlockPerk pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                handleClient(pkt);
                return;
            }
            PerkTree.PERK_TREE.getPerk(LogicalSide.SERVER, pkt.perkKey).ifPresent(perk -> {
                PlayerProgress prog = ResearchHelper.getProgress(player, LogicalSide.SERVER);
                if (prog.isValid() && !prog.getPerkData().hasPerkAllocation(perk) && perk.mayUnlockPerk(prog, player)
                        && ResearchManager.applyPerk(player, perk, PlayerPerkAllocation.unlock())) {
                    PacketChannel.sendToPlayer(new PktUnlockPerk(pkt.perkKey), player);
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktUnlockPerk pkt) {
        if (Minecraft.getInstance().screen instanceof ScreenJournalPerkTree screen) {
            PerkTree.PERK_TREE.getPerk(LogicalSide.CLIENT, pkt.perkKey).ifPresent(screen::playUnlockAnimation);
        }
    }
}
