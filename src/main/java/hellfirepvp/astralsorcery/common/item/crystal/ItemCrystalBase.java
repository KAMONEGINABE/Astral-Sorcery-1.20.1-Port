/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.item.crystal;

import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeGenItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalGenerator;
import hellfirepvp.astralsorcery.common.entity.EntityCrystal;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * A crystal with random {@link CrystalAttributes}, which it gets when it has none yet.
 */
public abstract class ItemCrystalBase extends ItemAS implements CrystalAttributeGenItem {

    public ItemCrystalBase(@Nonnull Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    /** What this becomes on the attunement altar. */
    @Nonnull
    public abstract ItemAttunedCrystalBase getTunedItemVariant();

    /** What breaks off this when it is split with a chisel. */
    @Nonnull
    public abstract ItemCrystalBase getInertDuplicateItem();

    @Nonnull
    protected Color getItemEntityColor() {
        return ColorsAS.ROCK_CRYSTAL;
    }

    @Override
    public int getGeneratedPropertyTiers() {
        return 5;
    }

    @Override
    public int getMaxPropertyTiers() {
        return 7;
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
        addAttributeTooltip(stack, tooltip);
    }

    @Nonnull
    @OnlyIn(Dist.CLIENT)
    protected CrystalAttributes.TooltipResult addAttributeTooltip(@Nonnull ItemStack stack,
                                                                  @Nonnull List<Component> tooltip) {
        CrystalAttributes attributes = getAttributes(stack);
        return attributes != null ? attributes.addTooltip(tooltip) : CrystalAttributes.TooltipResult.ALL_MISSING;
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    /** Dropped crystals don't despawn, withstand explosions and can be split with a chisel. */
    @Nonnull
    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        EntityCrystal crystal = new EntityCrystal(EntityTypesAS.ITEM_CRYSTAL.get(), level,
                location.getX(), location.getY(), location.getZ(), stack);
        crystal.load(location.saveWithoutId(new CompoundTag()));
        crystal.lifespan = Integer.MAX_VALUE;
        crystal.applyColor(getItemEntityColor());
        if (location instanceof ItemEntity item) {
            crystal.setReplacedEntity(item);
        }
        return crystal;
    }
}
