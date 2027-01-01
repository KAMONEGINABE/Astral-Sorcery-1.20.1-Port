package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.engraving.EngravedStarMap;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.MendingEnchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemInfusedGlass extends ItemAS {

    public ItemInfusedGlass() {
        super(defaultProperties().durability(5));
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        EngravedStarMap map = getEngraving(stack);
        if (map == null) return;
        boolean creative = level != null && level.isClientSide() && isClientCreative();
        for (ResourceLocation key : map.getConstellationKeys()) {
            IConstellation constellation = ConstellationRegistry.getConstellation(key);
            if (constellation == null) continue;
            Component hint = creative
                    ? Component.translatable("item.astralsorcery.infused_glass.ttip.creative",
                            Math.round(map.getDistribution(constellation) * 100F)).withStyle(ChatFormatting.LIGHT_PURPLE)
                    : Component.empty();
            tooltip.add(Component.translatable("item.astralsorcery.infused_glass.ttip",
                    constellation.getConstellationName().withStyle(ChatFormatting.BLUE), hint)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    @OnlyIn(Dist.CLIENT)
    private static boolean isClientCreative() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.isCreative();
    }

    @Override
    public boolean canApplyAtEnchantingTable(@Nonnull ItemStack stack, @Nonnull Enchantment enchantment) {
        return !(enchantment instanceof MendingEnchantment) && super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public boolean isFoil(@Nonnull ItemStack stack) {
        return super.isFoil(stack) || getEngraving(stack) != null;
    }

    @Nonnull
    @Override
    public String getDescriptionId(@Nonnull ItemStack stack) {
        String id = super.getDescriptionId(stack);
        return getEngraving(stack) != null ? id + ".active" : id;
    }

    @Nullable
    public static EngravedStarMap getEngraving(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemInfusedGlass)) {
            return null;
        }
        if (!NBTHelper.hasPersistentData(stack)) {
            return null;
        }
        CompoundTag tag = NBTHelper.getPersistentData(stack);
        if (tag.contains("starmap", Tag.TAG_COMPOUND)) {
            return EngravedStarMap.deserialize(tag.getCompound("starmap"));
        }
        return null;
    }

    public static void setEngraving(@Nonnull ItemStack stack, @Nullable EngravedStarMap map) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemInfusedGlass)) {
            return;
        }
        CompoundTag tag = NBTHelper.getPersistentData(stack);
        if (map == null) {
            tag.remove("starmap");
        } else {
            tag.put("starmap", map.serialize());
        }
    }
}
