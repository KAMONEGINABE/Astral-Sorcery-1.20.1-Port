package hellfirepvp.astralsorcery.common.auxiliary.gateway;

import hellfirepvp.astralsorcery.common.util.PlayerReference;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * What the network of gateways knows about one of them, even while its chunk isn't loaded.
 *
 * @param allowedUsers the players that may use this even though it is locked, by the place that
 *                     shows their constellation
 */
public record GatewayNode(@Nonnull BlockPos pos, @Nullable Component name, @Nullable DyeColor color,
                          boolean locked, @Nullable PlayerReference owner,
                          @Nonnull Map<Integer, PlayerReference> allowedUsers) {

    public GatewayNode {
        allowedUsers = Map.copyOf(allowedUsers);
    }

    public boolean hasAccess(@Nonnull Player player) {
        return !locked || owner == null || owner.isPlayer(player)
                || allowedUsers.values().stream().anyMatch(user -> user.isPlayer(player));
    }

    @Nonnull
    public CompoundTag write() {
        CompoundTag tag = NBTHelper.writeBlockPosToNBT(pos, new CompoundTag());
        writeDetails(tag, name, color, locked, owner, allowedUsers);
        return tag;
    }

    @Nonnull
    public static GatewayNode read(@Nonnull CompoundTag tag) {
        return readDetails(NBTHelper.readBlockPosFromNBT(tag), tag);
    }

    /** Writes everything but the position. */
    public static void writeDetails(@Nonnull CompoundTag tag, @Nullable Component name, @Nullable DyeColor color,
                                    boolean locked, @Nullable PlayerReference owner,
                                    @Nonnull Map<Integer, PlayerReference> allowedUsers) {
        if (name != null) {
            tag.putString("displayText", Component.Serializer.toJson(name));
        }
        if (color != null) {
            NBTHelper.writeEnum(tag, "color", color);
        }
        tag.putBoolean("locked", locked);
        if (owner != null) {
            tag.put("owningPlayer", owner.serialize());
        }
        NBTHelper.writeList(tag, "allowedUsers", allowedUsers.entrySet(), entry -> {
            CompoundTag user = new CompoundTag();
            user.putInt("index", entry.getKey());
            user.put("player", entry.getValue().serialize());
            return user;
        });
    }

    @Nonnull
    public static GatewayNode readDetails(@Nonnull BlockPos pos, @Nonnull CompoundTag tag) {
        Map<Integer, PlayerReference> users = new HashMap<>();
        for (Tag entry : tag.getList("allowedUsers", Tag.TAG_COMPOUND)) {
            if (entry instanceof CompoundTag user) {
                users.put(user.getInt("index"), PlayerReference.deserialize(user.getCompound("player")));
            }
        }
        return new GatewayNode(pos,
                tag.contains("displayText") ? Component.Serializer.fromJson(tag.getString("displayText")) : null,
                tag.contains("color") ? NBTHelper.readEnum(tag, "color", DyeColor.class) : null,
                tag.getBoolean("locked"),
                tag.contains("owningPlayer") ? PlayerReference.deserialize(tag.getCompound("owningPlayer")) : null,
                users);
    }

    public void write(@Nonnull FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeNullable(name, FriendlyByteBuf::writeComponent);
        buf.writeNullable(color, FriendlyByteBuf::writeEnum);
        buf.writeBoolean(locked);
        buf.writeNullable(owner, (buffer, player) -> player.write(buffer));
        buf.writeMap(allowedUsers, FriendlyByteBuf::writeVarInt, (buffer, player) -> player.write(buffer));
    }

    @Nonnull
    public static GatewayNode read(@Nonnull FriendlyByteBuf buf) {
        return new GatewayNode(buf.readBlockPos(), buf.readNullable(FriendlyByteBuf::readComponent),
                buf.readNullable(buffer -> buffer.readEnum(DyeColor.class)), buf.readBoolean(),
                buf.readNullable(PlayerReference::read),
                buf.readMap(FriendlyByteBuf::readVarInt, PlayerReference::read));
    }
}
