package hellfirepvp.astralsorcery.common.perk.source.provider.equipment;

import hellfirepvp.astralsorcery.common.perk.DynamicModifierHelper;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.AttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.source.ModifierSource;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraftforge.fml.LogicalSide;

public class EquipmentModifierSource
implements ModifierSource,
AttributeModifierProvider {
    final EquipmentSlot slot;
    final ItemStack itemStack;

    EquipmentModifierSource(EquipmentSlot slot, ItemStack itemStack) {
        this.slot = slot;
        this.itemStack = itemStack;
    }

    @Override
    public boolean canApplySource(Player player, LogicalSide dist) {
        return true;
    }

    @Override
    public void onRemove(Player player, LogicalSide dist) {
    }

    @Override
    public void onApply(Player player, LogicalSide dist) {
    }

    @Override
    public Collection<PerkAttributeModifier> getModifiers(Player player, LogicalSide side, boolean ignoreRequirements) {
        if (this.itemStack.isEmpty()) {
            return Collections.emptyList();
        }
        return DynamicModifierHelper.getDynamicModifiers(this.itemStack, player, side, ignoreRequirements);
    }

    @Override
    public boolean isEqual(ModifierSource other) {
        return equals(other);
    }

    @Override
    public ResourceLocation getProviderName() {
        return ModifierManager.EQUIPMENT_PROVIDER_KEY;
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EquipmentModifierSource that = (EquipmentModifierSource)o;
        return this.slot == that.slot && NBTHelper.getUUID(NBTHelper.getPersistentData(this.itemStack), "modifier_identifier", Util.NIL_UUID).equals(NBTHelper.getUUID(NBTHelper.getPersistentData(that.itemStack), "modifier_identifier", Util.NIL_UUID));
    }

    public int hashCode() {
        return Objects.hash(this.slot, NBTHelper.getUUID(NBTHelper.getPersistentData(this.itemStack), "modifier_identifier", Util.NIL_UUID));
    }
}
