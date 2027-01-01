/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.item.crystal;

import hellfirepvp.astralsorcery.common.auxiliary.ConstellationTooltip;
import hellfirepvp.astralsorcery.common.constellation.ConstellationItem;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.item.base.IConstellationFocus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * A crystal attuned to a constellation, and maybe to a minor constellation as its trait.
 */
public abstract class ItemAttunedCrystalBase extends ItemCrystalBase implements ConstellationItem, IConstellationFocus {

    private static final String TAG_CONSTELLATION = "constellation";
    private static final String TAG_TRAIT = "trait";

    public ItemAttunedCrystalBase(@Nonnull Item.Properties properties) {
        super(properties);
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
        ConstellationTooltip.add(tooltip, addAttributeTooltip(stack, tooltip),
                new ConstellationTooltip.Line("crystal.info.astralsorcery.attuned", getAttunedConstellation(stack),
                        ProgressionTier.ATTUNEMENT),
                new ConstellationTooltip.Line("crystal.info.astralsorcery.trait", getTraitConstellation(stack),
                        ProgressionTier.ATTUNEMENT));
    }

    @Nullable
    @Override
    public IConstellation getFocusConstellation(ItemStack stack) {
        return getAttunedConstellation(stack);
    }

    @Nullable
    @Override
    public IWeakConstellation getAttunedConstellation(ItemStack stack) {
        return readConstellation(stack, TAG_CONSTELLATION) instanceof IWeakConstellation weak ? weak : null;
    }

    @Override
    public boolean setAttunedConstellation(ItemStack stack, @Nullable IWeakConstellation constellation) {
        writeConstellation(stack, TAG_CONSTELLATION, constellation);
        return true;
    }

    @Nullable
    @Override
    public IMinorConstellation getTraitConstellation(ItemStack stack) {
        return readConstellation(stack, TAG_TRAIT) instanceof IMinorConstellation minor ? minor : null;
    }

    @Override
    public boolean setTraitConstellation(ItemStack stack, @Nullable IMinorConstellation constellation) {
        writeConstellation(stack, TAG_TRAIT, constellation);
        return true;
    }

    @Nullable
    private static IConstellation readConstellation(@Nonnull ItemStack stack, @Nonnull String key) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(key) ? IConstellation.readFromNBT(tag, key) : null;
    }

    private static void writeConstellation(@Nonnull ItemStack stack, @Nonnull String key,
                                           @Nullable IConstellation constellation) {
        if (constellation != null) {
            constellation.writeToNBT(stack.getOrCreateTag(), key);
        } else {
            stack.removeTagKey(key);
        }
    }
}
