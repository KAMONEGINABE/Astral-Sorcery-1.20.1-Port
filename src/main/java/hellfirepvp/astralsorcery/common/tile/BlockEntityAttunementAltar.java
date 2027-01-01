package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.AttunementEffects;
import hellfirepvp.astralsorcery.common.base.MoonPhase;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.star.StarLocation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.crafting.nojson.AttunementCraftingRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttunementRecipe;
import hellfirepvp.astralsorcery.common.entity.EntityFlare;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Finds the constellation the spectral relays around it are laid out as, and runs the recipes for it.
 */
public class BlockEntityAttunementAltar extends BlockEntityTick {

    /** Time the parts that hover around the altar take to rise. */
    public static final int MAX_ACTIVATION_TICK = 60;

    private static final int SPIN_DURATION = 400;
    private static final double RESTING_SPIN = 0.0725;
    private static final int SEARCH_INTERVAL = 20;
    /** Stars have coordinates from 0 to 30, which is twice the size of the structure. */
    private static final int STRUCTURE_RADIUS = 7;

    @Nullable
    private IConstellation activeConstellation = null;
    @Nullable
    private AttunementRecipe.Active<?> currentRecipe = null;

    private int activationTick = 0;
    private int prevActivationTick = 0;
    private int spinTick = 0;
    private int prevSpinTick = 0;
    @Nullable
    private Object clientEffects = null;

    /** Older versions kept a crystal in the altar. */
    private ItemStack legacyCrystal = ItemStack.EMPTY;

    public BlockEntityAttunementAltar(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.ATTUNEMENT_ALTAR.get(), pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        Level level = getLevel();
        if (level == null) return;
        AttunementRecipe.Active<?> recipe = currentRecipe;

        if (level.isClientSide()) {
            tickClient();
            if (recipe != null) {
                recipe.tick(LogicalSide.CLIENT, this);
            }
            return;
        }
        if (!legacyCrystal.isEmpty()) {
            Block.popResource(level, getBlockPos().above(), legacyCrystal);
            legacyCrystal = ItemStack.EMPTY;
            setChanged();
        }
        // Both have to be checked every tick, as they update themselves
        boolean seesSky = doesSeeSky();
        boolean complete = hasMultiblock();
        if (!seesSky || !complete) {
            if (activeConstellation != null || recipe != null) {
                activeConstellation = null;
                currentRecipe = null;
                markForUpdate();
            }
            return;
        }
        if (getTicksExisted() % SEARCH_INTERVAL == 0) {
            updateActiveConstellation(level);
        }
        if (recipe == null) {
            startMatchingRecipe();
            return;
        }
        recipe.tick(LogicalSide.SERVER, this);
        if (!recipe.matches(this)) {
            currentRecipe = null;
            markForUpdate();
        } else if (recipe.isFinished(this)) {
            recipe.finishRecipe(this);
            EntityFlare.spawnAmbientFlare((ServerLevel) level, worldPosition, 5, 3);
            EntityFlare.spawnAmbientFlare((ServerLevel) level, worldPosition, 5, 3);
            currentRecipe = null;
            markForUpdate();
        }
    }

    private void updateActiveConstellation(@Nonnull Level level) {
        IConstellation found = searchActiveConstellation(level);
        if (activeConstellation != found) {
            activeConstellation = found;
            markForUpdate();
        }
        if (found == null) return;
        // Relays can't collect starlight for other altars while they are part of a constellation
        for (BlockPos pos : getConstellationPositions(found)) {
            if (level.getBlockEntity(pos) instanceof BlockEntitySpectralRelay relay && !relay.getHeldItem().isEmpty()) {
                Block.popResource(level, pos.above(), relay.getHeldItem());
                relay.setHeldItem(ItemStack.EMPTY);
            }
        }
    }

    @Nullable
    private IConstellation searchActiveConstellation(@Nonnull Level level) {
        for (IConstellation constellation : ConstellationRegistry.getAllConstellations()) {
            if (getConstellationPositions(constellation).stream().allMatch(pos -> isStar(level, pos))) {
                return isConstellationActive(constellation) ? constellation : null;
            }
        }
        return null;
    }

    private static boolean isStar(@Nonnull Level level, @Nonnull BlockPos pos) {
        BlockEntity tile = level.getBlockEntity(pos);
        return tile instanceof BlockEntitySpectralRelay || tile instanceof BlockEntityAttunementAltar;
    }

    private boolean isConstellationActive(@Nonnull IConstellation constellation) {
        Level level = getLevel();
        WorldContext context = SkyHandler.getContext(level);
        return level != null && context != null
                && context.getConstellationHandler().isActiveCurrently(constellation, MoonPhase.fromWorld(level));
    }

    private void startMatchingRecipe() {
        for (AttunementRecipe<?> recipe : AttunementCraftingRegistry.INSTANCE.getRecipes()) {
            if (recipe.canStartCrafting(this)) {
                AttunementRecipe.Active<?> active = recipe.createRecipe(this);
                currentRecipe = active;
                active.startCrafting(this);
                markForUpdate();
                return;
            }
        }
    }

    /** The places the stars of the constellation have around this altar. */
    @Nonnull
    public Set<BlockPos> getConstellationPositions(@Nonnull IConstellation constellation) {
        return constellation.getStars().stream().map(this::getStarPosition).collect(Collectors.toSet());
    }

    /** Where a star of a constellation is around this altar. */
    @Nonnull
    public BlockPos getStarPosition(@Nonnull StarLocation star) {
        return getBlockPos().offset(star.x / 2 - STRUCTURE_RADIUS, 0, star.y / 2 - STRUCTURE_RADIUS);
    }

    @Nullable
    public IConstellation getActiveConstellation() {
        return activeConstellation;
    }

    @Nullable
    public AttunementRecipe.Active<?> getActiveRecipe() {
        return currentRecipe;
    }

    /** Whether the altar could attune something right now. */
    public boolean isActive() {
        Level level = getLevel();
        IConstellation constellation = activeConstellation;
        return level != null && !isRemoved() && constellation != null && hasMultiblock() && doesSeeSky()
                && DayTimeHelper.isNight(level) && isConstellationActive(constellation);
    }

    @Nonnull
    @Override
    public PatternBlockArray getRequiredStructure() {
        return StructuresAS.getAttunementAltar();
    }

    // ========================================================================
    // Client
    // ========================================================================

    @OnlyIn(Dist.CLIENT)
    private void tickClient() {
        prevActivationTick = activationTick;
        activationTick = Mth.clamp(activationTick + (isActive() ? 1 : -1), 0, MAX_ACTIVATION_TICK);
        prevSpinTick = spinTick;
        // The parts only stop where they are supposed to rest, which is an eighth of a turn apart
        if (isActive() || spinTick % (SPIN_DURATION / 8) != 0) {
            spinTick++;
        }
        if (clientEffects == null) {
            clientEffects = new AttunementEffects(this);
        }
        ((AttunementEffects) clientEffects).tick();
    }

    /** How far the parts around the altar have risen, from 0 to 1. */
    @OnlyIn(Dist.CLIENT)
    public float getActivation(float partialTick) {
        return Mth.lerp(partialTick, prevActivationTick, activationTick) / MAX_ACTIVATION_TICK;
    }

    /** Angle of the parts around the altar. */
    @OnlyIn(Dist.CLIENT)
    public double getSpin(float partialTick) {
        return (RESTING_SPIN + Mth.lerp(partialTick, prevSpinTick, spinTick) / SPIN_DURATION) * Math.PI * 2;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public AABB getRenderBoundingBox() {
        return super.getRenderBoundingBox().inflate(3.5, 2, 3.5);
    }

    // ========================================================================
    // NBT
    // ========================================================================

    @Override
    public void writeNetNBT(@Nonnull CompoundTag compound) {
        super.writeNetNBT(compound);
        IConstellation constellation = activeConstellation;
        if (constellation != null) {
            compound.putString("activeConstellation", constellation.getRegistryName().toString());
        }
        AttunementRecipe.Active<?> recipe = currentRecipe;
        if (recipe != null) {
            CompoundTag tag = new CompoundTag();
            tag.putString("recipe", recipe.getRecipe().getKey().toString());
            recipe.writeToNBT(tag);
            compound.put("currentRecipe", tag);
        }
    }

    @Override
    public void readNetNBT(@Nonnull CompoundTag compound) {
        super.readNetNBT(compound);
        activeConstellation = ConstellationRegistry.getConstellation(
                ResourceLocation.tryParse(compound.getString("activeConstellation")));
        CompoundTag tag = compound.getCompound("currentRecipe");
        AttunementRecipe<?> recipe = tag.isEmpty() ? null : AttunementCraftingRegistry.INSTANCE.getRecipe(
                ResourceLocation.tryParse(tag.getString("recipe")));
        currentRecipe = recipe != null ? recipe.deserialize(tag) : null;
    }

    @Override
    public void readSaveNBT(@Nonnull CompoundTag compound) {
        super.readSaveNBT(compound);
        legacyCrystal = ItemStack.of(compound.getCompound("heldCrystal"));
    }

    @Override
    public void writeSaveNBT(@Nonnull CompoundTag compound) {
        super.writeSaveNBT(compound);
        if (!legacyCrystal.isEmpty()) {
            compound.put("heldCrystal", legacyCrystal.save(new CompoundTag()));
        }
    }
}
