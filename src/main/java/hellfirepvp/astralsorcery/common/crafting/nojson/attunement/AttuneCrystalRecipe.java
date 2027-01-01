package hellfirepvp.astralsorcery.common.crafting.nojson.attunement;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.constellation.ConstellationItem;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active.ActiveCrystalAttunementRecipe;
import hellfirepvp.astralsorcery.common.item.crystal.ItemCrystalBase;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Attunes a crystal above the altar to a bright or dim constellation, or gives an attuned one a faint one as trait.
 */
public class AttuneCrystalRecipe extends AttunementRecipe<ActiveCrystalAttunementRecipe> {

    public AttuneCrystalRecipe() {
        super(AstralSorcery.key("attune_crystal"));
    }

    @Override
    public boolean canStartCrafting(@Nonnull BlockEntityAttunementAltar altar) {
        Level level = altar.getLevel();
        return level != null && DayTimeHelper.isNight(level) && findApplicableCrystal(altar) != null;
    }

    @Nonnull
    @Override
    public ActiveCrystalAttunementRecipe createRecipe(@Nonnull BlockEntityAttunementAltar altar) {
        return new ActiveCrystalAttunementRecipe(this, Objects.requireNonNull(altar.getActiveConstellation()),
                Objects.requireNonNull(findApplicableCrystal(altar)).getId());
    }

    @Nonnull
    @Override
    public ActiveCrystalAttunementRecipe deserialize(@Nonnull CompoundTag nbt) {
        return new ActiveCrystalAttunementRecipe(this, nbt);
    }

    @Nullable
    private static ItemEntity findApplicableCrystal(@Nonnull BlockEntityAttunementAltar altar) {
        IConstellation constellation = altar.getActiveConstellation();
        ItemEntity item = constellation != null ? findClosest(altar, ItemEntity.class) : null;
        return item != null && isApplicableCrystal(item, constellation) ? item : null;
    }

    public static boolean isApplicableCrystal(@Nonnull ItemEntity entity, @Nonnull IConstellation constellation) {
        ItemStack stack = entity.getItem();
        if (!entity.isAlive() || !(stack.getItem() instanceof ItemCrystalBase)) {
            return false;
        }
        boolean attuned = false;
        boolean hasTrait = false;
        if (stack.getItem() instanceof ConstellationItem item) {
            attuned = item.getAttunedConstellation(stack) != null;
            hasTrait = item.getTraitConstellation(stack) != null;
        }
        return constellation instanceof IWeakConstellation && !attuned
                || constellation instanceof IMinorConstellation && attuned && !hasTrait;
    }
}
