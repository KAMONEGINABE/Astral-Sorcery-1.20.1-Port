package hellfirepvp.astralsorcery.common.perk.source.provider.equipment;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSourceProvider;
import hellfirepvp.astralsorcery.common.util.data.ByteBufUtils;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.LogicalSide;

import java.util.Collection;
import java.util.UUID;

public class EquipmentSourceProvider
extends ModifierSourceProvider<EquipmentModifierSource> {
    static final String KEY_MOD_IDENTIFIER = "modifier_identifier";

    public EquipmentSourceProvider() {
        super(ModifierManager.EQUIPMENT_PROVIDER_KEY);
    }

    @Override
    protected void update(ServerPlayer playerEntity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.OFFHAND) continue;
            ResourceLocation id = AstralSorcery.key("slot_" + slot.getName());
            ItemStack stack = playerEntity.getItemBySlot(slot);
            EquipmentModifierSource slotSource = new EquipmentModifierSource(slot, stack.copy());
            if (!stack.isEmpty()) {
                Collection<PerkAttributeModifier> modifiers = slotSource.getModifiers(playerEntity, LogicalSide.SERVER, false);
                if (!modifiers.isEmpty()) {
                    CompoundTag nbt = NBTHelper.getPersistentData(stack);
                    if (!nbt.hasUUID(KEY_MOD_IDENTIFIER)) {
                        nbt.putUUID(KEY_MOD_IDENTIFIER, UUID.randomUUID());
                    }
                    updateSource(playerEntity, id, new EquipmentModifierSource(slot, stack.copy()));
                    continue;
                }
                updateSource(playerEntity, id, null);
                continue;
            }
            updateSource(playerEntity, id, null);
        }
    }

    @Override
    protected void removeModifiers(ServerPlayer playerEntity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.OFFHAND) continue;
            ResourceLocation id = AstralSorcery.key("slot_" + slot.getName());
            updateSource(playerEntity, id, null);
        }
    }

    @Override
    public void serialize(EquipmentModifierSource source, FriendlyByteBuf buf) {
        ByteBufUtils.writeEnumValue(buf, source.slot);
        ByteBufUtils.writeItemStack(buf, source.itemStack);
    }

    @Override
    public EquipmentModifierSource deserialize(FriendlyByteBuf buf) {
        EquipmentSlot type = ByteBufUtils.readEnumValue(buf, EquipmentSlot.class);
        ItemStack stack = ByteBufUtils.readItemStack(buf);
        return new EquipmentModifierSource(type, stack);
    }
}
