package hellfirepvp.astralsorcery.common.network.play.server;

import com.google.gson.JsonObject;
import hellfirepvp.astralsorcery.common.perk.PerkLevelManager;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.data.PerkTreeLoader;
import hellfirepvp.astralsorcery.common.util.data.ByteBufUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Tells a player who joins what the perk tree of the server looks like.
 */
public class PktSyncPerkTree {

    private final List<JsonObject> perks;
    private final int levelCap;

    public PktSyncPerkTree(@Nonnull Collection<JsonObject> perks, int levelCap) {
        this.perks = new ArrayList<>(perks);
        this.levelCap = levelCap;
    }

    @Nonnull
    public static PktSyncPerkTree create() {
        return new PktSyncPerkTree(PerkTree.PERK_TREE.getLoginPerkData().orElse(List.of()),
                PerkLevelManager.getLevelCap(LogicalSide.SERVER, null));
    }

    public static void encode(@Nonnull PktSyncPerkTree pkt, @Nonnull FriendlyByteBuf buf) {
        ByteBufUtils.writeCollection(buf, pkt.perks, ByteBufUtils::writeJsonObject);
        buf.writeVarInt(pkt.levelCap);
    }

    @Nonnull
    public static PktSyncPerkTree decode(@Nonnull FriendlyByteBuf buf) {
        return new PktSyncPerkTree(ByteBufUtils.readList(buf, ByteBufUtils::readJsonObject), buf.readVarInt());
    }

    @Nonnull
    public List<JsonObject> getPerks() {
        return perks;
    }

    public int getLevelCap() {
        return levelCap;
    }

    public static void handle(@Nonnull PktSyncPerkTree pkt, @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> handleClient(pkt));
        ctx.get().setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktSyncPerkTree pkt) {
        PerkTree.PERK_TREE.receivePerkTree(PerkTreeLoader.loadPerkTree(pkt.perks).prepare());
        PerkLevelManager.receiveLevelCap(pkt.levelCap);
    }
}
