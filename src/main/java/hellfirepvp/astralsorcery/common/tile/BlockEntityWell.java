package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.WellLiquefaction;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.starlight.IStarlightReceiver;
import hellfirepvp.astralsorcery.common.starlight.StarlightNetworkHelper;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.tile.FluidTankAccess;
import hellfirepvp.astralsorcery.common.util.tile.PrecisionSingleFluidTank;
import hellfirepvp.astralsorcery.common.util.tile.TileInventoryFiltered;
import hellfirepvp.astralsorcery.common.util.world.SkyCollectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/**
 * Turns starlight into a liquid, by a catalyst that breaks at some point.
 */
public class BlockEntityWell extends BlockEntityTick implements IStarlightReceiver {

    public static final int CAPACITY_MB = 2000;
    private static final int TANK_SYNC_INTERVAL = 10;
    /** Below this, the content is replaced if the catalyst makes another liquid. */
    private static final int REPLACEABLE_MB = 10;
    private static final float FULL_STARLIGHT_HEIGHT = 120F;

    private final PrecisionSingleFluidTank tank;
    private final FluidTankAccess access = new FluidTankAccess();
    private TileInventoryFiltered inventory;

    @Nullable
    private WellLiquefaction runningRecipe = null;
    private double starlightBuffer = 0.0;
    private float skyNoise = -1F;
    private int syncedAmount = 0;

    public BlockEntityWell(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.WELL.get(), pos, state);
        this.tank = new PrecisionSingleFluidTank(CAPACITY_MB);
        this.tank.setAllowInput(false);
        this.tank.addUpdateFunction(this::setChanged);
        this.access.putTank(0, tank, Direction.values());
        this.inventory = new TileInventoryFiltered(this, () -> 1, slot -> this.runningRecipe = null, Direction.DOWN);
        this.inventory.filterMaxStackSize((slot, stack) -> 1);
        this.inventory.canExtract((slot, amount, existing) -> false);
        this.inventory.canInsert((slot, toAdd, existing) ->
                toAdd.isEmpty() || existing.isEmpty() && findRecipe(toAdd) != null);
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();
        if (!isClientSide()) {
            StarlightNetworkHelper.registerReceiver(getLevel(), getBlockPos(), this);
            WorldNetworkHandler handler = StarlightNetworkHelper.getHandler(getLevel());
            if (handler != null) handler.attemptAutoLinkTo(getBlockPos());
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (!isClientSide() && !isChunkUnloaded()) {
            WorldNetworkHandler handler = StarlightNetworkHelper.getHandler(getLevel());
            if (handler != null) handler.removeAutoLinkTo(getBlockPos());
            StarlightNetworkHelper.removeNode(getLevel(), getBlockPos());
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (getLevel() instanceof ServerLevel level) {
            if (doesSeeSky()) {
                collectStarlight(level);
            }
            if (!getCatalyst().isEmpty()) {
                produceLiquid(level);
            }
            starlightBuffer = 0.0;
            if (syncedAmount != tank.getFluidAmount() && getTicksExisted() % TANK_SYNC_INTERVAL == 0) {
                syncedAmount = tank.getFluidAmount();
                markForUpdate();
            }
        } else if (isClientSide()) {
            playCatalystEffect();
        }
    }

    private void collectStarlight(@Nonnull ServerLevel level) {
        if (skyNoise < 0F) {
            skyNoise = SkyCollectionHelper.getSkyNoiseDistribution(level, worldPosition);
        }
        double daytime = 0.3 + 0.7 * DayTimeHelper.getCurrentDaytimeDistribution(level);
        float height = Mth.clamp(worldPosition.getY() / FULL_STARLIGHT_HEIGHT, 0F, 1F);
        starlightBuffer += Math.max(0.0001, daytime * height * (1.0 + 1.2 * skyNoise));
    }

    private void produceLiquid(@Nonnull ServerLevel level) {
        if (runningRecipe == null) {
            runningRecipe = findRecipe(getCatalyst());
        }
        WellLiquefaction recipe = runningRecipe;
        if (recipe == null || !level.isEmptyBlock(worldPosition.above())) {
            breakCatalyst();
            return;
        }
        int crystalTier = getCrystalTier(getCatalyst());
        double gain = Math.sqrt(starlightBuffer) * crystalTier * recipe.getProductionMultiplier();
        if (gain > 0.0) {
            fill(recipe.getOutputFluid(), gain);
        }
        if (level.getRandom().nextInt(1 + (int) (1000F * crystalTier * recipe.getShatterMultiplier())) == 0) {
            breakCatalyst();
        }
    }

    private static int getCrystalTier(@Nonnull ItemStack catalyst) {
        if (catalyst.getItem() instanceof CrystalAttributeItem crystal) {
            CrystalAttributes attributes = crystal.getAttributes(catalyst);
            if (attributes != null) {
                return attributes.getTotalTierLevel();
            }
        }
        return 1;
    }

    private void fill(@Nonnull Fluid produced, double amount) {
        if (tank.getFluidAmount() < REPLACEABLE_MB) {
            tank.setFluid(produced);
        }
        if (tank.getFluid().getFluid() == produced || tank.getFluidAmount() <= 0) {
            tank.addAmount(amount);
        }
    }

    public void breakCatalyst() {
        inventory.setStackInSlot(0, ItemStack.EMPTY);
        if (getLevel() instanceof ServerLevel level) {
            PacketChannel.sendToAllTracking(new PktPlayEffect(PktPlayEffect.EffectType.WELL_CATALYST_BREAK,
                    worldPosition), level, worldPosition);
            level.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1F, 1F);
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void playCatalystEffect() {
        Level level = getLevel();
        if (level == null || getCatalyst().isEmpty() || level.getRandom().nextInt(6) != 0) {
            return;
        }
        WellLiquefaction recipe = findRecipe(getCatalyst());
        if (recipe != null) {
            RandomSource random = level.getRandom();
            EffectHelper.sparkle(Vec3.atBottomCenterOf(worldPosition).add((random.nextFloat() - 0.5) * 0.3,
                            1 + random.nextFloat() * 0.2, (random.nextFloat() - 0.5) * 0.3),
                    new Color(recipe.getColor()), 0.2F, 25 + random.nextInt(20));
        }
    }

    @Nullable
    private WellLiquefaction findRecipe(@Nonnull ItemStack catalyst) {
        return getLevel() == null ? null : findRecipe(getLevel(), catalyst);
    }

    @Nullable
    public static WellLiquefaction findRecipe(@Nonnull Level level, @Nonnull ItemStack catalyst) {
        return level.getRecipeManager().getAllRecipesFor(RecipeTypesAS.WELL_LIQUEFACTION.get()).stream()
                .filter(recipe -> recipe.matches(catalyst)).findFirst().orElse(null);
    }

    @Override
    public void receiveStarlight(double amount, @Nullable ResourceLocation constellation) {
        starlightBuffer += amount;
    }

    @Override
    public double getMaxStarlightInput() {
        return Double.MAX_VALUE;
    }

    @Nullable
    @Override
    public Level getReceiverLevel() {
        return getLevel();
    }

    @Nonnull
    public ItemStack getCatalyst() {
        return inventory.getStackInSlot(0);
    }

    public void setCatalyst(@Nonnull ItemStack stack) {
        inventory.setStackInSlot(0, stack);
    }

    @Nonnull
    public PrecisionSingleFluidTank getTank() {
        return tank;
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (access.hasCapability(cap, side)) {
            return access.getCapability(side).cast();
        }
        if (inventory.hasCapability(cap, side)) {
            return inventory.getCapability().cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        if (compound.contains("inventory", Tag.TAG_COMPOUND)) {
            this.inventory = this.inventory.deserialize(compound.getCompound("inventory"));
        } else if (compound.contains("catalyst", Tag.TAG_COMPOUND)) {
            // Wells placed with earlier versions
            this.inventory.setStackInSlot(0, ItemStack.of(compound.getCompound("catalyst")));
        }
        this.runningRecipe = null;
        if (compound.contains("tank", Tag.TAG_COMPOUND)) {
            this.tank.readNBT(compound.getCompound("tank"));
            this.tank.setCapacity(CAPACITY_MB);
            this.tank.setAllowInput(false);
        }
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.put("inventory", inventory.serialize());
        compound.put("tank", tank.writeNBT());
    }
}
