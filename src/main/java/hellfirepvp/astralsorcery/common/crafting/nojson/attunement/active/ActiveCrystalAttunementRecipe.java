package hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active;

import hellfirepvp.astralsorcery.common.advancement.AstralAdvancementTriggers;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMinorConstellation;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttuneCrystalRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttunementRecipe;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedCrystalBase;
import hellfirepvp.astralsorcery.common.item.crystal.ItemCrystalBase;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class ActiveCrystalAttunementRecipe extends AttunementRecipe.Active<AttuneCrystalRecipe> {

    public static final int DURATION = 500;

    private static final double HOVER_HEIGHT = 1.4;

    private final int entityId;

    public ActiveCrystalAttunementRecipe(@Nonnull AttuneCrystalRecipe recipe, @Nonnull IConstellation constellation,
                                         int crystalEntityId) {
        super(recipe, constellation);
        this.entityId = crystalEntityId;
    }

    public ActiveCrystalAttunementRecipe(@Nonnull AttuneCrystalRecipe recipe, @Nonnull CompoundTag nbt) {
        super(recipe, nbt);
        this.entityId = nbt.getInt("entityId");
    }

    @Override
    protected int getDuration() {
        return DURATION;
    }

    @Override
    public boolean matches(@Nonnull BlockEntityAttunementAltar altar) {
        ItemEntity crystal = getCrystal(altar);
        return super.matches(altar) && crystal != null
                && AttuneCrystalRecipe.isApplicableCrystal(crystal, getConstellation());
    }

    /** Holds the crystal above the altar. */
    @Override
    protected void doTick(@Nonnull LogicalSide side, @Nonnull BlockEntityAttunementAltar altar) {
        ItemEntity crystal = getCrystal(altar);
        if (crystal != null) {
            Vec3 pos = Vec3.atBottomCenterOf(altar.getBlockPos()).add(0, HOVER_HEIGHT, 0);
            crystal.setPos(pos);
            crystal.setOldPosAndRot();
            crystal.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void finishRecipe(@Nonnull BlockEntityAttunementAltar altar) {
        ItemEntity crystal = getCrystal(altar);
        if (crystal == null) return;
        ItemStack stack = crystal.getItem();
        if (!(stack.getItem() instanceof ItemCrystalBase base)) return;

        ItemAttunedCrystalBase tuned = base.getTunedItemVariant();
        ItemStack result = new ItemStack(tuned, stack.getCount());
        result.setTag(stack.getTag());
        if (getConstellation() instanceof IWeakConstellation weak && tuned.getAttunedConstellation(result) == null) {
            tuned.setAttunedConstellation(result, weak);
        } else if (getConstellation() instanceof IMinorConstellation minor) {
            tuned.setTraitConstellation(result, minor);
        }
        crystal.setItem(result);
        if (crystal.getOwner() instanceof ServerPlayer thrower) {
            AstralAdvancementTriggers.ATTUNE_CRYSTAL.trigger(thrower, getConstellation());
        }
    }

    @Nullable
    private ItemEntity getCrystal(@Nonnull BlockEntityAttunementAltar altar) {
        Level level = altar.getLevel();
        return level != null && level.getEntity(entityId) instanceof ItemEntity item && item.isAlive() ? item : null;
    }

    @Override
    public void writeToNBT(@Nonnull CompoundTag nbt) {
        super.writeToNBT(nbt);
        nbt.putInt("entityId", entityId);
    }
}
