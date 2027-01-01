package hellfirepvp.astralsorcery.common.item.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nonnull;

/**
 * Base values of the crystal tools, which the attributes of the crystal improve.
 */
public class CrystalToolTier implements Tier {

    public static final CrystalToolTier INSTANCE = new CrystalToolTier();

    private CrystalToolTier() {}

    @Override
    public int getUses() {
        return 16192;
    }

    @Override
    public float getSpeed() {
        return 4.5F;
    }

    @Override
    public float getAttackDamageBonus() {
        return 3.5F;
    }

    @Override
    public int getLevel() {
        return 3;
    }

    @Override
    public int getEnchantmentValue() {
        return 24;
    }

    @Nonnull
    @Override
    public TagKey<Block> getTag() {
        return BlockTags.NEEDS_DIAMOND_TOOL;
    }

    /** Crystal tools can't be repaired. */
    @Nonnull
    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.EMPTY;
    }
}
