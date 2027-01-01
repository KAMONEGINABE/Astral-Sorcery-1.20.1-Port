package hellfirepvp.astralsorcery.common.perk.source;

import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncModifierSource;
import hellfirepvp.astralsorcery.common.perk.PerkEffectHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public abstract class ModifierSourceProvider<T extends ModifierSource> {
    private final ResourceLocation key;
    private final Map<UUID, Map<ResourceLocation, T>> cachedSources = new HashMap<UUID, Map<ResourceLocation, T>>();

    protected ModifierSourceProvider(ResourceLocation key) {
        this.key = key;
    }

    protected abstract void update(ServerPlayer var1);

    protected abstract void removeModifiers(ServerPlayer var1);

    public abstract void serialize(T var1, FriendlyByteBuf var2);

    public abstract T deserialize(FriendlyByteBuf var1);

    @Nullable
    private T getModifier(ServerPlayer player, ResourceLocation identifier) {
        Map playerModifiers = this.cachedSources.computeIfAbsent(player.getUUID(), uuid -> new HashMap<>());
        return (T)((ModifierSource)playerModifiers.get(identifier));
    }

    private void setModifier(ServerPlayer player, ResourceLocation identifier, @Nullable T source) {
        Map playerModifiers = this.cachedSources.computeIfAbsent(player.getUUID(), uuid -> new HashMap<>());
        if (source != null) {
            playerModifiers.put(identifier, source);
        } else {
            playerModifiers.remove(identifier);
        }
    }

    protected void updateSource(ServerPlayer player, ResourceLocation identifier, @Nullable T source) {
        boolean needsRemoval = false;
        boolean needsAddition = false;
        T existing = getModifier(player, identifier);
        if (existing != null) {
            if (!existing.isEqual((ModifierSource)source)) {
                needsRemoval = true;
            } else {
                return;
            }
        }
        if (source != null) {
            needsAddition = true;
        }
        if (needsRemoval) {
            if (needsAddition) {
                PerkEffectHelper.updateSource(player, LogicalSide.SERVER, existing, source);
                PacketChannel.sendToPlayer(PktSyncModifierSource.update(existing, source), player);
            } else {
                PerkEffectHelper.modifySource(player, LogicalSide.SERVER, existing, PerkEffectHelper.Action.REMOVE);
                PacketChannel.sendToPlayer(PktSyncModifierSource.remove(existing), player);
            }
        } else if (needsAddition) {
            PerkEffectHelper.modifySource(player, LogicalSide.SERVER, source, PerkEffectHelper.Action.ADD);
            PacketChannel.sendToPlayer(PktSyncModifierSource.add(source), player);
        }
        setModifier(player, identifier, source);
    }

    public final ResourceLocation getKey() {
        return this.key;
    }
}
