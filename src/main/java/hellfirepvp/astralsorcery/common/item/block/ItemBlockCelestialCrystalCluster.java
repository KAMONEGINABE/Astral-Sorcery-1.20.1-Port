package hellfirepvp.astralsorcery.common.item.block;

import hellfirepvp.astralsorcery.common.block.tile.BlockCrystalCluster;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeGenItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalGenerator;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/** Has the properties of the crystal that grows. */
public class ItemBlockCelestialCrystalCluster extends ItemBlockCrystalCluster implements CrystalAttributeGenItem {

    public ItemBlockCelestialCrystalCluster(@Nonnull BlockCrystalCluster cluster) {
        super(cluster, new Item.Properties().rarity(Rarity.RARE));
    }

    @Override
    public int getGeneratedPropertyTiers() {
        return ItemsAS.CELESTIAL_CRYSTAL.get().getGeneratedPropertyTiers();
    }

    @Override
    public int getMaxPropertyTiers() {
        return ItemsAS.CELESTIAL_CRYSTAL.get().getMaxPropertyTiers();
    }

    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull Level level, @Nonnull Entity entity, int slot,
                              boolean isSelected) {
        if (!level.isClientSide() && getAttributes(stack) == null) {
            setAttributes(stack, CrystalGenerator.generateNewAttributes(stack));
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CrystalAttributes attributes = getAttributes(stack);
        if (attributes != null) {
            attributes.addTooltip(tooltip);
        }
    }
}
