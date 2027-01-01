package hellfirepvp.astralsorcery.common.perk.source;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.perk.source.provider.PerkSourceProvider;
import hellfirepvp.astralsorcery.common.perk.source.provider.equipment.EquipmentSourceProvider;
import hellfirepvp.astralsorcery.common.util.tick.ITickHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ModifierManager
implements ITickHandler {
    public static final ResourceLocation PERK_PROVIDER_KEY = AstralSorcery.key("perks");
    public static final ResourceLocation EQUIPMENT_PROVIDER_KEY = AstralSorcery.key("equipment");
    public static final ModifierManager INSTANCE = new ModifierManager();
    private static final Map<ResourceLocation, ModifierSourceProvider<?>> sourceProviders = new HashMap<>();
    private static final Map<UUID, Set<ModifierSource>> modifierCache = new HashMap<UUID, Set<ModifierSource>>();
    private static final Map<UUID, Set<ModifierSource>> modifierCacheClient = new HashMap<UUID, Set<ModifierSource>>();

    private ModifierManager() {
    }

    public static void init() {
        sourceProviders.put(PERK_PROVIDER_KEY, new PerkSourceProvider());
        sourceProviders.put(EQUIPMENT_PROVIDER_KEY, new EquipmentSourceProvider());
    }

    /** Writes a source so that {@link #read} finds the provider it came from. */
    @SuppressWarnings("unchecked")
    public static void write(FriendlyByteBuf buf, ModifierSource source) {
        buf.writeResourceLocation(source.getProviderName());
        ((ModifierSourceProvider<ModifierSource>) requireProvider(source.getProviderName())).serialize(source, buf);
    }

    public static ModifierSource read(FriendlyByteBuf buf) {
        return requireProvider(buf.readResourceLocation()).deserialize(buf);
    }

    private static ModifierSourceProvider<?> requireProvider(ResourceLocation key) {
        ModifierSourceProvider<?> provider = getProvider(key);
        if (provider == null) {
            throw new IllegalArgumentException("Unknown provider: " + key);
        }
        return provider;
    }

    @Nullable
    public static ModifierSourceProvider<?> getProvider(ResourceLocation key) {
        return sourceProviders.get(key);
    }

    public void tick(TickEvent.Type type, Object ... context) {
        Player player = (Player) context[0];
        LogicalSide side = (LogicalSide)context[1];
        if (!side.isServer() || !(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer)player;
        for (ModifierSourceProvider<?> sourceProvider : sourceProviders.values()) {
            sourceProvider.update(serverPlayer);
        }
    }

    @Nonnull
    private static Set<ModifierSource> getModifiers(Player player, LogicalSide side) {
        if (side.isClient()) {
            return modifierCacheClient.computeIfAbsent(player.getUUID(), uuid -> new HashSet<>());
        }
        return modifierCache.computeIfAbsent(player.getUUID(), uuid -> new HashSet<>());
    }

    @Nonnull
    public static Set<ModifierSource> getAppliedModifiers(Player player, LogicalSide side) {
        return new HashSet<ModifierSource>(ModifierManager.getModifiers(player, side));
    }

    public static void addModifier(Player player, LogicalSide side, ModifierSource source) {
        Set<ModifierSource> modifiers = ModifierManager.getModifiers(player, side);
        if (!modifiers.contains(source) && modifiers.add(source)) {
            source.onApply(player, side);
        }
    }

    public static void removeModifier(Player player, LogicalSide side, ModifierSource source) {
        Set<ModifierSource> modifiers = ModifierManager.getModifiers(player, side);
        if (modifiers.remove(source)) {
            source.onRemove(player, side);
        }
    }

    public static boolean isModifierApplied(Player player, LogicalSide side, ModifierSource source) {
        return ModifierManager.getModifiers(player, side).contains(source);
    }

    public static void clearServer() {
        modifierCache.clear();
    }

    @OnlyIn(Dist.CLIENT)
    public static void clearClientCache() {
        modifierCacheClient.clear();
    }

    public static void onDisconnect(ServerPlayer player) {
        for (ModifierSourceProvider<?> sourceProvider : sourceProviders.values()) {
            sourceProvider.removeModifiers(player);
        }
    }

    public EnumSet<TickEvent.Type> getHandledTypes() {
        return EnumSet.of(TickEvent.Type.PLAYER);
    }

    public boolean canFire(TickEvent.Phase phase) {
        return phase == TickEvent.Phase.END;
    }

    public String getName() {
        return "Modifier Source Manager";
    }
}
