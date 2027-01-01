package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.perk.PerkEffectHelper;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Tells a player that perks became active or inactive, or that the data of a perk changed.
 */
public class PktSyncPerkActivity {

    private final Type type;
    private final List<ResourceLocation> perks;
    @Nullable
    private final CompoundTag oldData;
    @Nullable
    private final CompoundTag newData;

    private PktSyncPerkActivity(Type type, List<ResourceLocation> perks, @Nullable CompoundTag oldData,
                                @Nullable CompoundTag newData) {
        this.type = type;
        this.perks = perks;
        this.oldData = oldData;
        this.newData = newData;
    }

    @Nonnull
    public static PktSyncPerkActivity unlockAll() {
        return new PktSyncPerkActivity(Type.UNLOCK_ALL, List.of(), null, null);
    }

    @Nonnull
    public static PktSyncPerkActivity remove(@Nonnull Collection<ResourceLocation> perks) {
        return new PktSyncPerkActivity(Type.REMOVE_LISTED, List.copyOf(perks), null, null);
    }

    @Nonnull
    public static PktSyncPerkActivity changeData(@Nonnull ResourceLocation perk, @Nonnull CompoundTag oldData,
                                                 @Nonnull CompoundTag newData) {
        return new PktSyncPerkActivity(Type.DATA_CHANGE, List.of(perk), oldData, newData);
    }

    public static void encode(@Nonnull PktSyncPerkActivity pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeEnum(pkt.type);
        buf.writeCollection(pkt.perks, FriendlyByteBuf::writeResourceLocation);
        buf.writeNbt(pkt.oldData);
        buf.writeNbt(pkt.newData);
    }

    @Nonnull
    public static PktSyncPerkActivity decode(@Nonnull FriendlyByteBuf buf) {
        return new PktSyncPerkActivity(buf.readEnum(Type.class), buf.readList(FriendlyByteBuf::readResourceLocation),
                buf.readNbt(), buf.readNbt());
    }

    @Nonnull
    public List<ResourceLocation> getPerks() {
        return perks;
    }

    @Nullable
    public CompoundTag getOldData() {
        return oldData;
    }

    @Nullable
    public CompoundTag getNewData() {
        return newData;
    }

    public static void handle(@Nonnull PktSyncPerkActivity pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktSyncPerkActivity pkt) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        List<AbstractPerk> perks = pkt.perks.stream()
                .flatMap(key -> PerkTree.PERK_TREE.getPerk(LogicalSide.CLIENT, key).stream())
                .toList();
        switch (pkt.type) {
            case UNLOCK_ALL -> PerkEffectHelper.clientRefreshAllPerks();
            case REMOVE_LISTED -> PerkEffectHelper.modifySources(player, LogicalSide.CLIENT, perks,
                    PerkEffectHelper.Action.REMOVE);
            case DATA_CHANGE -> {
                if (pkt.oldData != null && pkt.newData != null) {
                    perks.forEach(perk -> PerkEffectHelper.clientChangePerkData(perk, pkt.oldData, pkt.newData));
                }
            }
            default -> { }
        }
    }

    private enum Type {
        UNLOCK_ALL,
        REMOVE_LISTED,
        DATA_CHANGE
    }
}
