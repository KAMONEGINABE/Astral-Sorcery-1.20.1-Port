package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalPerkTree;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.item.ItemPerkSeal;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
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
 * Asks the server to put a seal on a perk or to break it. The server sends the same packet back once
 * it did, so that the perk tree can play its animation.
 */
public class PktRequestPerkSealAction {

    private final ResourceLocation perkKey;
    private final boolean doSealing;

    public PktRequestPerkSealAction(@Nonnull ResourceLocation perkKey, boolean seal) {
        this.perkKey = perkKey;
        this.doSealing = seal;
    }

    public static void encode(@Nonnull PktRequestPerkSealAction pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeResourceLocation(pkt.perkKey);
        buf.writeBoolean(pkt.doSealing);
    }

    @Nonnull
    public static PktRequestPerkSealAction decode(@Nonnull FriendlyByteBuf buf) {
        return new PktRequestPerkSealAction(buf.readResourceLocation(), buf.readBoolean());
    }

    @Nonnull
    public ResourceLocation getPerkKey() {
        return perkKey;
    }

    public boolean isSealing() {
        return doSealing;
    }

    public static void handle(@Nonnull PktRequestPerkSealAction pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                handleClient(pkt);
                return;
            }
            PerkTree.PERK_TREE.getPerk(LogicalSide.SERVER, pkt.perkKey).ifPresent(perk -> {
                if (pkt.doSealing ? applySeal(player, perk) : ResearchManager.breakPerkSeal(player, perk)) {
                    PacketChannel.sendToPlayer(new PktRequestPerkSealAction(pkt.perkKey, pkt.doSealing), player);
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }

    private static boolean applySeal(@Nonnull ServerPlayer player, @Nonnull AbstractPerk perk) {
        if (!ItemPerkSeal.useSeal(player, true) || !ResearchManager.applyPerkSeal(player, perk)) {
            return false;
        }
        if (!ItemPerkSeal.useSeal(player, false)) {
            ResearchManager.breakPerkSeal(player, perk);
            return false;
        }
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktRequestPerkSealAction pkt) {
        if (Minecraft.getInstance().screen instanceof ScreenJournalPerkTree screen) {
            PerkTree.PERK_TREE.getPerk(LogicalSide.CLIENT, pkt.perkKey).ifPresent(perk -> {
                if (pkt.doSealing) {
                    screen.playSealApplyAnimation(perk);
                } else {
                    screen.playSealBreakAnimation(perk);
                }
            });
        }
    }
}
