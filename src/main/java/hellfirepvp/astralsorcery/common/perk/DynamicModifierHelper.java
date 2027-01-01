package hellfirepvp.astralsorcery.common.perk;

import com.google.common.collect.Lists;
import hellfirepvp.astralsorcery.common.perk.modifier.DynamicAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.modifier.PerkAttributeModifier;
import hellfirepvp.astralsorcery.common.perk.source.AttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.source.provider.equipment.EquipmentAttributeModifierProvider;
import hellfirepvp.astralsorcery.common.perk.type.ModifierType;
import hellfirepvp.astralsorcery.common.perk.type.PerkAttributeType;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

public class DynamicModifierHelper {
    public static final String KEY_MODIFIERS = "attribute_modifiers";

    public static void addModifier(ItemStack stack, UUID uuid, PerkAttributeType type, ModifierType mode, float value) {
        DynamicModifierHelper.addModifier(stack, new DynamicAttributeModifier(uuid, type, mode, value));
    }

    public static void addModifier(ItemStack stack, DynamicAttributeModifier modifier) {
        DynamicModifierHelper.addModifiers(stack, Collections.singletonList(modifier));
    }

    public static void addModifiers(ItemStack stack, Iterable<DynamicAttributeModifier> modifiers) {
        CompoundTag tag = NBTHelper.getPersistentData(stack);
        ListTag modifierList = tag.getList(KEY_MODIFIERS, 10);
        modifiers.forEach(modifier -> modifierList.add(modifier.serialize()));
        tag.put(KEY_MODIFIERS, (Tag)modifierList);
    }

    public static List<PerkAttributeModifier> getDynamicModifiers(ItemStack stack, Player player, LogicalSide side, boolean ignoreRequirements) {
        ArrayList modifiers = Lists.newArrayList();
        if (stack.getItem() instanceof AttributeModifierProvider) {
            modifiers.addAll(((AttributeModifierProvider)stack.getItem()).getModifiers(player, side, ignoreRequirements));
        }
        if (stack.getItem() instanceof EquipmentAttributeModifierProvider) {
            modifiers.addAll(((EquipmentAttributeModifierProvider)stack.getItem()).getModifiers(stack.copy(), player, side, ignoreRequirements));
        }
        modifiers.addAll(DynamicModifierHelper.getStaticModifiers(stack));
        return modifiers;
    }

    public static List<DynamicAttributeModifier> getStaticModifiers(ItemStack stack) {
        ArrayList modifiers = Lists.newArrayList();
        if (NBTHelper.hasPersistentData(stack)) {
            CompoundTag tag = NBTHelper.getPersistentData(stack);
            ListTag modifierList = tag.getList(KEY_MODIFIERS, 10);
            for (int i = 0; i < modifierList.size(); ++i) {
                CompoundTag modifierTag = modifierList.getCompound(i);
                modifiers.add(DynamicAttributeModifier.deserialize(modifierTag));
            }
        }
        return modifiers;
    }

    @OnlyIn(Dist.CLIENT)
    public static void addModifierTooltip(ItemStack stack, List<Component> tooltip) {
        LocalPlayer clientPlayer = Minecraft.getInstance().player;
        if (clientPlayer == null) {
            return;
        }
        for (PerkAttributeModifier mod : DynamicModifierHelper.getDynamicModifiers(stack, Minecraft.getInstance().player, LogicalSide.CLIENT, false)) {
            if (!mod.hasDisplayString()) continue;
            tooltip.add((Component)Component.literal(mod.getLocalizedDisplayString()).withStyle(ChatFormatting.GRAY).withStyle(ChatFormatting.ITALIC));
        }
    }
}
