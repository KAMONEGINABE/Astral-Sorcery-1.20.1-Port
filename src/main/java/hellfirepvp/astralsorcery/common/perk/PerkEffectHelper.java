package hellfirepvp.astralsorcery.common.perk;

import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktSyncPerkActivity;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.AttributeConverterProvider;
import hellfirepvp.astralsorcery.common.perk.source.AttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Set;

public class PerkEffectHelper {
    private PerkEffectHelper() {
    }

    public static void onPlayerConnectEvent(ServerPlayer player) {
        PerkEffectHelper.modifyAllPerks(player, LogicalSide.SERVER, Action.ADD);
        CompoundTag asData = NBTHelper.getPersistentData(player);
        if (asData.contains("health", 5)) {
            player.setHealth(asData.getFloat("health"));
        }
        PacketChannel.sendToPlayer(PktSyncPerkActivity.unlockAll(), player);
    }

    public static void onPlayerDisconnectEvent(ServerPlayer player) {
        PerkEffectHelper.modifyAllPerks(player, LogicalSide.SERVER, Action.REMOVE);
        NBTHelper.getPersistentData(player).putFloat("health", player.getHealth());
    }

    public static void onPlayerCloneEvent(ServerPlayer original, ServerPlayer newPlayer) {
        PerkEffectHelper.modifyAllPerks(original, LogicalSide.SERVER, Action.REMOVE);
        PerkEffectHelper.modifyAllPerks(newPlayer, LogicalSide.SERVER, Action.ADD);
        PerkCooldownHelper.removeAllCooldowns(original, LogicalSide.SERVER);
        PacketChannel.sendToPlayer(PktSyncPerkActivity.unlockAll(), newPlayer);
    }

    @OnlyIn(Dist.CLIENT)
    public static void clientChangePerkData(AbstractPerk perk, CompoundTag oldData, CompoundTag newData) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.CLIENT);
        PlayerPerkData perkData = progress.getPerkData();
        if (!perkData.hasPerkAllocation(perk)) {
            return;
        }
        perkData.updatePerkData(perk, oldData);
        PerkEffectHelper.modifySource(player, LogicalSide.CLIENT, perk, Action.REMOVE);
        perkData.updatePerkData(perk, newData);
        PerkEffectHelper.modifySource(player, LogicalSide.CLIENT, perk, Action.ADD);
    }

    @OnlyIn(Dist.CLIENT)
    public static void clientClearAllPerks() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerProgress progress = ResearchHelper.getProgress(player, LogicalSide.CLIENT);
        if (!progress.isValid()) {
            return;
        }
        PerkAttributeMap attr = PerkAttributeHelper.getOrCreateMap(player, LogicalSide.CLIENT);
        for (ModifierSource source : ModifierManager.getAppliedModifiers(player, LogicalSide.CLIENT)) {
            if (!(source instanceof AbstractPerk)) continue;
            PerkEffectHelper.removeSource(attr, player, LogicalSide.CLIENT, source);
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static void clientRefreshAllPerks() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PerkEffectHelper.modifyAllPerks(player, LogicalSide.CLIENT, Action.ADD);
        PerkCooldownHelper.removeAllCooldowns(player, LogicalSide.CLIENT);
    }

    private static void modifyAllPerks(Player player, LogicalSide side, Action action) {
        ResearchHelper.getProgress(player, side).getPerkData().getEffectGrantingPerks().forEach(perk -> PerkEffectHelper.modifySource(player, side, perk, action));
    }

    public static void updateSource(Player player, LogicalSide side, ModifierSource oldSource, ModifierSource newSource) {
        PlayerProgress progress = ResearchHelper.getProgress(player, side);
        if (!progress.isValid()) {
            return;
        }
        PerkAttributeMap attributeMap = PerkAttributeHelper.getOrCreateMap(player, side);
        attributeMap.write(() -> {
            if (ModifierManager.isModifierApplied(player, side, oldSource)) {
                PerkEffectHelper.removeSource(attributeMap, player, side, oldSource);
            }
            if (!ModifierManager.isModifierApplied(player, side, newSource) && newSource.canApplySource(player, side)) {
                PerkEffectHelper.applySource(attributeMap, player, side, newSource);
            }
        });
    }

    public static <T extends ModifierSource> void modifySources(Player player, LogicalSide side, Collection<T> sources, Action action) {
        PlayerProgress progress = ResearchHelper.getProgress(player, side);
        if (!progress.isValid()) {
            return;
        }
        PerkAttributeMap attributeMap = PerkAttributeHelper.getOrCreateMap(player, side);
        for (ModifierSource src : sources) {
            if (action.isRemove()) {
                if (!ModifierManager.isModifierApplied(player, side, src)) continue;
                attributeMap.write(() -> PerkEffectHelper.removeSource(attributeMap, player, side, src));
                continue;
            }
            if (ModifierManager.isModifierApplied(player, side, src) || !src.canApplySource(player, side)) continue;
            attributeMap.write(() -> PerkEffectHelper.applySource(attributeMap, player, side, src));
        }
    }

    public static void modifySource(Player player, LogicalSide side, ModifierSource source, Action action) {
        PlayerProgress progress = ResearchHelper.getProgress(player, side);
        if (!progress.isValid()) {
            return;
        }
        PerkAttributeMap attributeMap = PerkAttributeHelper.getOrCreateMap(player, side);
        if (action.isRemove()) {
            if (ModifierManager.isModifierApplied(player, side, source)) {
                attributeMap.write(() -> PerkEffectHelper.removeSource(attributeMap, player, side, source));
            }
        } else if (!ModifierManager.isModifierApplied(player, side, source) && source.canApplySource(player, side)) {
            attributeMap.write(() -> PerkEffectHelper.applySource(attributeMap, player, side, source));
        }
    }

    private static void applySource(PerkAttributeMap attrMap, Player player, LogicalSide side, ModifierSource add) {
        Set<ModifierSource> sources = ModifierManager.getAppliedModifiers(player, side);
        sources.forEach(source -> {
            PerkEffectHelper.removeModifiers(source, attrMap, player, side);
            ModifierManager.removeModifier(player, side, source);
        });
        if (add instanceof AttributeConverterProvider) {
            ((AttributeConverterProvider)(add)).getConverters(player, side, false).forEach(c -> attrMap.applyConverter(player, (PerkConverter)(c)));
        }
        Collection<PerkAttributeModifier> newModifiers = PerkEffectHelper.applyModifiers(add, attrMap, player, side);
        sources.forEach(source -> {
            PerkEffectHelper.applyModifiers(source, attrMap, player, side);
            ModifierManager.addModifier(player, side, source);
        });
        ModifierManager.addModifier(player, side, add);
        newModifiers.forEach(mod -> mod.getAttributeType().onApply(player, side, add));
    }

    private static Collection<PerkAttributeModifier> applyModifiers(ModifierSource source, PerkAttributeMap attrMap, Player player, LogicalSide side) {
        ArrayList<PerkAttributeModifier> addedModifiers = new ArrayList<PerkAttributeModifier>();
        if (source instanceof AttributeModifierProvider) {
            for (PerkAttributeModifier modifier : ((AttributeModifierProvider)(source)).getModifiers(player, side, false)) {
                addedModifiers.addAll(attrMap.applyModifier(player, modifier, source));
            }
        }
        return addedModifiers;
    }

    private static void removeSource(PerkAttributeMap attrMap, Player player, LogicalSide side, ModifierSource remove) {
        ModifierManager.removeModifier(player, side, remove);
        Set<ModifierSource> sources = ModifierManager.getAppliedModifiers(player, side);
        sources.forEach(source -> {
            PerkEffectHelper.removeModifiers(source, attrMap, player, side);
            ModifierManager.removeModifier(player, side, source);
        });
        Collection<PerkAttributeModifier> removedModifiers = PerkEffectHelper.removeModifiers(remove, attrMap, player, side);
        if (remove instanceof AttributeConverterProvider) {
            ((AttributeConverterProvider)(remove)).getConverters(player, side, false).forEach(c -> attrMap.removeConverter(player, (PerkConverter)(c)));
        }
        sources.forEach(source -> {
            PerkEffectHelper.applyModifiers(source, attrMap, player, side);
            ModifierManager.addModifier(player, side, source);
        });
        PerkAttributeMap map = PerkAttributeHelper.getOrCreateMap(player, side);
        removedModifiers.forEach(mod -> mod.getAttributeType().onRemove(player, side, !map.hasModifiers(mod.getAttributeType()), remove));
    }

    private static Collection<PerkAttributeModifier> removeModifiers(ModifierSource source, PerkAttributeMap attrMap, Player player, LogicalSide side) {
        ArrayList<PerkAttributeModifier> removedModifiers = new ArrayList<PerkAttributeModifier>();
        if (source instanceof AttributeModifierProvider) {
            for (PerkAttributeModifier modifier : ((AttributeModifierProvider)(source)).getModifiers(player, side, false)) {
                removedModifiers.addAll(attrMap.removeModifier(player, modifier, source));
            }
        }
        return removedModifiers;
    }

    public static enum Action {
        ADD,
        REMOVE;


        private boolean isRemove() {
            return this == REMOVE;
        }
    }
}
