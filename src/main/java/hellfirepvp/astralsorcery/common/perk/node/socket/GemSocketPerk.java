package hellfirepvp.astralsorcery.common.perk.node.socket;

import hellfirepvp.astralsorcery.common.data.research.PlayerPerkData;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.perk.AbstractPerk;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;

public interface GemSocketPerk {
    public static final String SOCKET_DATA_KEY = "socketedItem";

    default boolean hasItem(Player player, LogicalSide side) {
        return hasItem(player, side, null);
    }

    default boolean hasItem(Player player, LogicalSide side, @Nullable CompoundTag data) {
        return !getContainedItem(player, side, data).isEmpty();
    }

    default ItemStack getContainedItem(Player player, LogicalSide side) {
        return getContainedItem(player, side, null);
    }

    default ItemStack getContainedItem(Player player, LogicalSide side, @Nullable CompoundTag dataOvr) {
        CompoundTag data;
        if (!(this instanceof AbstractPerk)) {
            throw new UnsupportedOperationException("Cannot do perk-specific socketing logic on something that's not a perk!");
        }
        data = dataOvr != null ? dataOvr : ((AbstractPerk)(this)).getPerkData(player, side);
        if (data == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = NBTHelper.getStack(data, SOCKET_DATA_KEY);
        return stack != null ? stack : ItemStack.EMPTY;
    }

    default boolean setContainedItem(Player player, LogicalSide side, ItemStack stack) {
        return setContainedItem(player, side, null, stack);
    }

    default <T extends AbstractPerk> boolean setContainedItem(Player player, LogicalSide side, @Nullable CompoundTag dataOvr, ItemStack stack) {
        if (!(this instanceof AbstractPerk)) {
            throw new UnsupportedOperationException("Cannot do perk-specific socketing logic on something that's not a perk!");
        }
        AbstractPerk thisPerk = (AbstractPerk)(this);
        PlayerProgress prog = ResearchHelper.getProgress(player, side);
        if (!prog.getPerkData().hasPerkEffect(thisPerk)) {
            return false;
        }
        boolean useLiveData = dataOvr == null;
        CompoundTag data = dataOvr;
        if (useLiveData) {
            data = ((AbstractPerk)(this)).getPerkData(player, side);
        }
        if (data == null) {
            return false;
        }
        CompoundTag prev = data.copy();
        if (stack.isEmpty()) {
            ItemStack existing = NBTHelper.getStack(data, SOCKET_DATA_KEY);
            if (!existing.isEmpty() && existing.getItem() instanceof GemSocketItem) {
                ((GemSocketItem)existing.getItem()).onExtract(existing, thisPerk, player, prog);
            }
            data.remove(SOCKET_DATA_KEY);
        } else {
            if (stack.getItem() instanceof GemSocketItem) {
                ((GemSocketItem)stack.getItem()).onInsert(stack, thisPerk, player, prog);
            }
            NBTHelper.setStack(data, SOCKET_DATA_KEY, stack);
        }
        if (useLiveData) {
            ResearchManager.setPerkData((ServerPlayer) player, thisPerk, prev, data);
        }
        return true;
    }

    default void dropItemToPlayer(Player player) {
        dropItemToPlayer(player, null);
    }

    default void dropItemToPlayer(Player player, @Nullable CompoundTag data) {
        boolean updateData;
        if (!(this instanceof AbstractPerk)) {
            throw new UnsupportedOperationException("Cannot do perk-specific socketing logic on something that's not a perk!");
        }
        if (player.level().isClientSide()) {
            return;
        }
        updateData = data == null;
        if (updateData) {
            data = ((AbstractPerk)(this)).getPerkData(player, LogicalSide.SERVER);
        }
        if (data == null) {
            return;
        }
        CompoundTag prev = data.copy();
        ItemStack contained = getContainedItem(player, LogicalSide.SERVER, data);
        if (!contained.isEmpty() && !player.addItem(contained)) {
            ItemUtils.dropItem(player.level(), player.getX(), player.getY(), player.getZ(), contained);
        }
        setContainedItem(player, LogicalSide.SERVER, data, ItemStack.EMPTY);
        if (updateData) {
            ResearchManager.setPerkData((ServerPlayer) player, (AbstractPerk)(this), prev, data);
        }
    }

    @OnlyIn(Dist.CLIENT)
    default <T extends AbstractPerk> void addTooltipInfo(Collection<MutableComponent> tooltip) {
        if (!(this instanceof AbstractPerk)) {
            return;
        }
        AbstractPerk thisPerk = (AbstractPerk)(this);
        PlayerProgress prog = ResearchHelper.getClientProgress();
        if (!prog.isValid()) {
            return;
        }
        PlayerPerkData perkData = prog.getPerkData();
        ItemStack contained = getContainedItem(Minecraft.getInstance().player, LogicalSide.CLIENT);
        if (contained.isEmpty()) {
            tooltip.add(Component.translatable("perk.info.astralsorcery.gem.empty").withStyle(ChatFormatting.GRAY));
            if (perkData.hasPerkEffect(thisPerk)) {
                tooltip.add(Component.translatable("perk.info.astralsorcery.gem.content.empty").withStyle(ChatFormatting.GRAY));
                boolean has = !ItemUtils.findItemsIndexedInPlayerInventory(Minecraft.getInstance().player, stack -> {
                    if (stack.isEmpty() || !(stack.getItem() instanceof GemSocketItem)) {
                        return false;
                    }
                    GemSocketItem item = (GemSocketItem)stack.getItem();
                    return item.canBeInserted((ItemStack)stack, thisPerk, Minecraft.getInstance().player, ResearchHelper.getClientProgress(), LogicalSide.CLIENT);
                }).isEmpty();
                if (!has) {
                    tooltip.add(Component.translatable("perk.info.astralsorcery.gem.content.empty.none").withStyle(ChatFormatting.RED));
                }
            }
        } else {
            if (contained.getItem() instanceof GemSocketItem) {
                GemSocketItem item = (GemSocketItem)contained.getItem();
                ArrayList<MutableComponent> additionalToolTip = new ArrayList<MutableComponent>();
                item.addTooltip(contained, thisPerk, additionalToolTip);
                if (!additionalToolTip.isEmpty()) {
                    tooltip.addAll(additionalToolTip);
                    tooltip.add(Component.literal(""));
                }
            }
            tooltip.add(Component.translatable("perk.info.astralsorcery.gem.content.item", new Object[]{contained.getHoverName()}).withStyle(ChatFormatting.GRAY));
            if (perkData.hasPerkEffect(thisPerk)) {
                tooltip.add(Component.translatable("perk.info.astralsorcery.gem.remove").withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
