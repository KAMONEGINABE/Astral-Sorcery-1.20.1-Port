package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.FountainEffects;
import hellfirepvp.astralsorcery.common.block.tile.fountain.BlockFountainPrime;
import hellfirepvp.astralsorcery.common.crafting.nojson.FountainEffectRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffect;
import hellfirepvp.astralsorcery.common.fluid.FluidLiquidStarlight;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.tile.PrecisionSingleFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The evershifting fountain. Runs on liquid starlight from the chalice above it, and does what the
 * {@link BlockFountainPrime} below it says.
 */
public class BlockEntityFountain extends BlockEntityTick {

    private static final int CAPACITY_MB = 16000;
    private static final int STARLIGHT_CAPACITY_MB = 12800;
    private static final int STARLIGHT_DRAW_INTERVAL = 100;
    private static final int STARLIGHT_DRAW_MB = 400;

    private final PrecisionSingleFluidTank tank = new PrecisionSingleFluidTank(CAPACITY_MB);
    private final LazyOptional<IFluidHandler> fluidCap = LazyOptional.of(() -> new TankWrapper(tank));

    @Nullable
    private FountainEffect<?> currentEffect = null;
    /** Only there on the server. */
    @Nullable
    private Object effectContext = null;
    private int operationTick = 0;
    private int liquidStarlight = 0;
    private int ticksUntilDraw = 0;

    public BlockEntityFountain(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.FOUNTAIN.get(), pos, state);
        this.tank.addUpdateFunction(this::markForUpdate);
    }

    @Override
    public void tick() {
        super.tick();
        if (getLevel() instanceof ServerLevel level) {
            if (hasMultiblock()) {
                operate(level);
            }
        } else if (isClientSide()) {
            FountainEffects.tick(this);
        }
    }

    private void operate(@Nonnull ServerLevel level) {
        FountainEffect<?> effect = level.getBlockState(worldPosition.below()).getBlock()
                instanceof BlockFountainPrime prime ? prime.getEffect() : null;
        drawLiquidStarlight(level, effect != null);
        if (effect != null && !consumeLiquidStarlight(1)) {
            effect = null;
        }
        if (effect != currentEffect) {
            currentEffect = effect;
            effectContext = null;
            operationTick = 0;
            markForUpdate();
        }
        if (effect == null) return;
        if (getSegment() != FountainEffect.OperationSegment.RUNNING) {
            operationTick++;
            markForUpdate();
        }
        if (getSegment() == FountainEffect.OperationSegment.RUNNING) {
            run(level, effect);
        }
    }

    @SuppressWarnings("unchecked")
    private <C> void run(@Nonnull ServerLevel level, @Nonnull FountainEffect<C> effect) {
        if (effectContext == null) {
            effectContext = effect.createContext(this);
        }
        effect.tickRunning(level, this, (C) effectContext);
    }

    private void drawLiquidStarlight(@Nonnull ServerLevel level, boolean needed) {
        if (--ticksUntilDraw > 0) return;
        ticksUntilDraw = STARLIGHT_DRAW_INTERVAL;
        if (!needed || liquidStarlight >= STARLIGHT_CAPACITY_MB
                || !(level.getBlockEntity(worldPosition.above()) instanceof BlockEntityChalice chalice)
                || !(chalice.getTank().getFluid().getFluid() instanceof FluidLiquidStarlight)) {
            return;
        }
        liquidStarlight += chalice.getTank().drain(STARLIGHT_DRAW_MB, IFluidHandler.FluidAction.EXECUTE).getAmount();
        setChanged();
    }

    /** @return false if there wasn't enough, in which case nothing is left */
    public boolean consumeLiquidStarlight(int amount) {
        boolean enough = liquidStarlight >= amount;
        liquidStarlight = enough ? liquidStarlight - amount : 0;
        setChanged();
        return enough;
    }

    @Nonnull
    public PrecisionSingleFluidTank getTank() {
        return tank;
    }

    public int getLiquidStarlight() {
        return liquidStarlight;
    }

    @Nullable
    public FountainEffect<?> getCurrentEffect() {
        return currentEffect;
    }

    public int getOperationTick() {
        return operationTick;
    }

    @Nonnull
    public FountainEffect.OperationSegment getSegment() {
        return currentEffect == null ? FountainEffect.OperationSegment.INACTIVE
                : FountainEffect.OperationSegment.at(operationTick);
    }

    @Nonnull
    @Override
    public PatternBlockArray getRequiredStructure() {
        return StructuresAS.getFountain();
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return fluidCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidCap.invalidate();
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        tank.readNBT(compound.getCompound("tank"));
        operationTick = compound.getInt("tickActiveFountainEffect");
        liquidStarlight = compound.getInt("mbLiquidStarlight");
        currentEffect = compound.contains("currentEffect")
                ? FountainEffectRegistry.getEffect(ResourceLocation.tryParse(compound.getString("currentEffect")))
                : null;
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.put("tank", tank.writeNBT());
        compound.putInt("tickActiveFountainEffect", operationTick);
        compound.putInt("mbLiquidStarlight", liquidStarlight);
        if (currentEffect != null) {
            compound.putString("currentEffect", currentEffect.getId().toString());
        }
    }

    private static class TankWrapper implements IFluidHandler {

        private final PrecisionSingleFluidTank tank;

        TankWrapper(@Nonnull PrecisionSingleFluidTank tank) {
            this.tank = tank;
        }

        @Override
        public int getTanks() { return 1; }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tankIndex) { return tank.getFluid(); }

        @Override
        public int getTankCapacity(int tankIndex) { return tank.getCapacity(); }

        @Override
        public boolean isFluidValid(int tankIndex, FluidStack stack) {
            return tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack stored = tank.getFluid();
            if (stored.isEmpty() || !stored.isFluidEqual(resource)) return FluidStack.EMPTY;
            return drain(resource.getAmount(), action);
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    }
}
