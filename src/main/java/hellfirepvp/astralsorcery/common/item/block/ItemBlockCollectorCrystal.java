/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.item.block;

import hellfirepvp.astralsorcery.common.auxiliary.ConstellationTooltip;
import hellfirepvp.astralsorcery.common.constellation.ConstellationItem;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.crystal.CalculationContext;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Item class for Collector Crystal block items (both rock and celestial variants).
 * Carries {@link CrystalAttributes} and attuned constellation on the item stack so
 * they can be transferred to the tile entity when the block is placed.
 *
 * <p>1.16 → 1.20: BlockItem stable; removed maxStackSize(1) from Item.Properties
 * (handled elsewhere); Group/creative tab removed (registered via creative tab event).</p>
 */
public class ItemBlockCollectorCrystal extends BlockItem implements CrystalAttributeItem, ConstellationItem {

    private static final String TAG_CONSTELLATION = "constellation";
    private static final String TAG_TRAIT = "trait";

    public ItemBlockCollectorCrystal(@Nonnull Block block) {
        super(block, new Item.Properties().stacksTo(1));
    }

    @Nonnull
    @Override
    public Component getName(@Nonnull ItemStack stack) {
        IWeakConstellation constellation = getAttunedConstellation(stack);
        return constellation != null
                ? Component.translatable(getDescriptionId(stack) + ".typed", constellation.getConstellationName())
                : super.getName(stack);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CrystalAttributes attributes = getAttributes(stack);
        if (attributes == null) return;
        IWeakConstellation constellation = getAttunedConstellation(stack);
        CrystalAttributes.TooltipResult result = attributes.addTooltip(tooltip, CalculationContext.Builder
                .withSource(CrystalPropertiesAS.Sources.SOURCE_COLLECTOR_CRYSTAL.createInstance(constellation))
                .addUsage(CrystalPropertiesAS.Usages.USE_COLLECTOR_CRYSTAL)
                .addUsage(CrystalPropertiesAS.Usages.USE_LENS_TRANSFER)
                .build());
        ConstellationTooltip.add(tooltip, result,
                new ConstellationTooltip.Line("crystal.info.astralsorcery.collect.type", constellation,
                        ProgressionTier.CONSTELLATION_CRAFT),
                new ConstellationTooltip.Line("crystal.info.astralsorcery.trait", getTraitConstellation(stack),
                        ProgressionTier.TRAIT_CRAFT));
    }

    // ========================================================================
    // ConstellationItem
    // ========================================================================

    @Nullable
    @Override
    public IWeakConstellation getAttunedConstellation(ItemStack stack) {
        CompoundTag data = NBTHelper.getPersistentData(stack);
        if (!data.contains(TAG_CONSTELLATION)) return null;
        ResourceLocation cstKey = ResourceLocation.tryParse(data.getString(TAG_CONSTELLATION));
        IConstellation cst = cstKey != null ? ConstellationRegistry.getConstellation(cstKey) : null;
        return cst instanceof IWeakConstellation wc ? wc : null;
    }

    @Override
    public boolean setAttunedConstellation(ItemStack stack, @Nullable IWeakConstellation cst) {
        CompoundTag data = NBTHelper.getPersistentData(stack);
        if (cst != null) {
            data.putString(TAG_CONSTELLATION, cst.getRegistryName().toString());
        } else {
            data.remove(TAG_CONSTELLATION);
        }
        return true;
    }

    @Nullable
    @Override
    public IMinorConstellation getTraitConstellation(ItemStack stack) {
        CompoundTag data = NBTHelper.getPersistentData(stack);
        if (!data.contains(TAG_TRAIT)) return null;
        ResourceLocation traitKey = ResourceLocation.tryParse(data.getString(TAG_TRAIT));
        IConstellation cst = traitKey != null ? ConstellationRegistry.getConstellation(traitKey) : null;
        return cst instanceof IMinorConstellation mc ? mc : null;
    }

    @Override
    public boolean setTraitConstellation(ItemStack stack, @Nullable IMinorConstellation cst) {
        CompoundTag data = NBTHelper.getPersistentData(stack);
        if (cst != null) {
            data.putString(TAG_TRAIT, cst.getRegistryName().toString());
        } else {
            data.remove(TAG_TRAIT);
        }
        return true;
    }
}
