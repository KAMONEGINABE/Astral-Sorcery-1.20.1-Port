package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.common.enchantment.amulet.AmuletEnchantment;
import hellfirepvp.astralsorcery.common.enchantment.amulet.AmuletRandomizeHelper;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Stores constellation-based enchantments and applies them to equipped items
 * while worn as a curio/offhand item, via {@link hellfirepvp.astralsorcery.common.enchantment.amulet.PlayerAmuletHandler}.
 */
public class ItemEnchantmentAmulet extends ItemAS {

    private static final String KEY_ENCHANTMENTS = "amulet_enchantments";
    private static final String KEY_COLOR = "amuletColor";
    private static final int COLORLESS = 0xFFFFFFFF;
    /** One in this many amulets gets a colorless gem. */
    private static final int COLORLESS_CHANCE = 400;

    public ItemEnchantmentAmulet() {
        super(defaultProperties().stacksTo(1));
    }

    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull Level level,
                              @Nonnull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide()) return;
        if (getAmuletColor(stack).isEmpty()) {
            NBTHelper.getPersistentData(stack).putInt(KEY_COLOR, rollColor(level.getRandom()));
        }
        if (getAmuletEnchantments(stack).isEmpty()) {
            AmuletRandomizeHelper.rollAmulet(stack);
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level,
                                @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        for (AmuletEnchantment enchantment : getAmuletEnchantments(stack)) {
            tooltip.add(enchantment.getDisplay().withStyle(ChatFormatting.BLUE));
        }
        if (getAmuletColor(stack).filter(color -> color == COLORLESS).isPresent()) {
            tooltip.add(Component.translatable("astralsorcery.amulet.color.colorless")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    private static int rollColor(@Nonnull RandomSource random) {
        if (random.nextInt(COLORLESS_CHANCE) == 0) {
            return COLORLESS;
        }
        return Color.getHSBColor(random.nextFloat(), 0.7F, 1.0F).getRGB();
    }

    /** The gem color, or empty if the amulet has not been in an inventory yet. */
    @Nonnull
    public static Optional<Integer> getAmuletColor(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemEnchantmentAmulet)
                || !NBTHelper.hasPersistentData(stack)) {
            return Optional.empty();
        }
        CompoundTag data = NBTHelper.getPersistentData(stack);
        return data.contains(KEY_COLOR) ? Optional.of(data.getInt(KEY_COLOR)) : Optional.empty();
    }

    @Nonnull
    public static List<AmuletEnchantment> getAmuletEnchantments(@Nonnull ItemStack stack) {
        List<AmuletEnchantment> result = new ArrayList<>();
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemEnchantmentAmulet)) {
            return result;
        }
        CompoundTag data = NBTHelper.getPersistentData(stack);
        if (!data.contains(KEY_ENCHANTMENTS, Tag.TAG_LIST)) {
            return result;
        }
        ListTag list = data.getList(KEY_ENCHANTMENTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            AmuletEnchantment ench = AmuletEnchantment.deserialize(list.getCompound(i));
            if (ench != null) {
                result.add(ench);
            }
        }
        return result;
    }

    public static void setAmuletEnchantments(@Nonnull ItemStack stack, @Nonnull List<AmuletEnchantment> enchantments) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemEnchantmentAmulet)) {
            return;
        }
        CompoundTag data = NBTHelper.getPersistentData(stack);
        ListTag list = new ListTag();
        for (AmuletEnchantment ench : enchantments) {
            list.add(ench.serialize());
        }
        data.put(KEY_ENCHANTMENTS, list);
    }
}
