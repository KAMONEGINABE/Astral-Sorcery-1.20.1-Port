package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.node.socket.GemSocketItem;
import hellfirepvp.astralsorcery.common.perk.node.socket.GemSocketPerk;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Puts a gem from the player's inventory into a socket of the perk tree, or takes it out again.
 */
public class PktPerkGemModification {

    private static final int DROP = -1;

    private final ResourceLocation perkKey;
    private final int slotId;

    private PktPerkGemModification(@Nonnull ResourceLocation perkKey, int slotId) {
        this.perkKey = perkKey;
        this.slotId = slotId;
    }

    @Nonnull
    public static PktPerkGemModification insertItem(@Nonnull ResourceLocation perkKey, int slotId) {
        return new PktPerkGemModification(perkKey, slotId);
    }

    @Nonnull
    public static PktPerkGemModification dropItem(@Nonnull ResourceLocation perkKey) {
        return new PktPerkGemModification(perkKey, DROP);
    }

    public static void encode(@Nonnull PktPerkGemModification pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeResourceLocation(pkt.perkKey);
        buf.writeVarInt(pkt.slotId);
    }

    @Nonnull
    public static PktPerkGemModification decode(@Nonnull FriendlyByteBuf buf) {
        return new PktPerkGemModification(buf.readResourceLocation(), buf.readVarInt());
    }

    @Nonnull
    public ResourceLocation getPerkKey() {
        return perkKey;
    }

    public int getSlotId() {
        return slotId;
    }

    public static void handle(@Nonnull PktPerkGemModification pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            PerkTree.PERK_TREE.getPerk(LogicalSide.SERVER, pkt.perkKey).ifPresent(perk -> {
                if (!(perk instanceof GemSocketPerk socket)) {
                    return;
                }
                if (pkt.slotId == DROP) {
                    if (socket.hasItem(player, LogicalSide.SERVER)) {
                        socket.dropItemToPlayer(player);
                    }
                } else {
                    insert(player, perk, socket, pkt.slotId);
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }

    private static void insert(@Nonnull ServerPlayer player, @Nonnull AbstractPerk perk,
                               @Nonnull GemSocketPerk socket, int slot) {
        PlayerProgress prog = ResearchHelper.getProgress(player, LogicalSide.SERVER);
        // The original does not check the two below, which lets a client lose gems in perks it doesn't have
        if (!prog.isValid() || slot < 0 || slot >= player.getInventory().getContainerSize()
                || !prog.getPerkData().hasPerkAllocation(perk)) {
            return;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof GemSocketItem socketItem)) {
            return;
        }
        ItemStack toInsert = stack.copyWithCount(1);
        if (socketItem.canBeInserted(toInsert, perk, player, prog, LogicalSide.SERVER)
                && !socket.hasItem(player, LogicalSide.SERVER)
                && socket.setContainedItem(player, LogicalSide.SERVER, toInsert)) {
            stack.shrink(1);
        }
    }
}
