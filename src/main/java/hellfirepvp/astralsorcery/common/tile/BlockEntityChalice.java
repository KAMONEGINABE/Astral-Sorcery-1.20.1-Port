package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.common.block.tile.BlockFountain;
import hellfirepvp.astralsorcery.common.crafting.recipe.LiquidInteraction;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktLiquidLine;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import hellfirepvp.astralsorcery.common.util.tile.ChaliceHelper;
import hellfirepvp.astralsorcery.common.util.tile.FluidTankAccess;
import hellfirepvp.astralsorcery.common.util.tile.PrecisionSingleFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Holds a lot of a liquid. Collects liquid starlight from lightwells around it, and lets its liquid react
 * with the ones in other chalices, unless it gets a redstone signal.
 */
public class BlockEntityChalice extends BlockEntityTick {

    public static final int CAPACITY_MB = 64000;
    private static final int SEARCH_DISTANCE = 16;
    private static final int WELL_DRAW_MB = 400;
    private static final int MIN_WELL_DRAW_MB = 100;
    private static final int INTERACTION_DELAY = 20;
    private static final int RANDOM_INTERACTION_DELAY = 40;

    private final PrecisionSingleFluidTank tank;
    private final FluidTankAccess access = new FluidTankAccess();
    private int nextInteraction = -1;

    public BlockEntityChalice(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.CHALICE.get(), pos, state);
        this.tank = new PrecisionSingleFluidTank(CAPACITY_MB);
        this.tank.addUpdateFunction(this::markForUpdate);
        this.access.putTank(0, tank, Direction.values());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getLevel() instanceof ServerLevel level) || getTicksExisted() < nextInteraction) {
            return;
        }
        boolean isFirst = nextInteraction < 0;
        nextInteraction = getTicksExisted() + INTERACTION_DELAY + level.getRandom().nextInt(RANDOM_INTERACTION_DELAY);
        if (!isFirst && !level.hasNeighborSignal(worldPosition) && !drawFromLightwell(level)) {
            interactWithChalice(level);
        }
    }

    private boolean drawFromLightwell(@Nonnull ServerLevel level) {
        FluidStack stored = tank.getFluid();
        if (!stored.isEmpty() && (stored.getFluid() != FluidsAS.LIQUID_STARLIGHT.get()
                || stored.getAmount() + MIN_WELL_DRAW_MB >= CAPACITY_MB)) {
            return false;
        }
        List<BlockPos> wells = ChaliceHelper.findVisibleBlocks(level, worldPosition, SEARCH_DISTANCE,
                BlocksAS.WELL.get(), 0.5);
        Collections.shuffle(wells, new Random(level.getRandom().nextLong()));
        for (BlockPos pos : wells) {
            if (!(level.getBlockEntity(pos) instanceof BlockEntityWell well)) continue;
            FluidStack available = well.getTank().drain(WELL_DRAW_MB, IFluidHandler.FluidAction.SIMULATE);
            if (available.getFluid() != FluidsAS.LIQUID_STARLIGHT.get() || available.getAmount() <= MIN_WELL_DRAW_MB) {
                continue;
            }
            int filled = tank.fill(available, IFluidHandler.FluidAction.EXECUTE);
            FluidStack moved = well.getTank().drain(filled, IFluidHandler.FluidAction.EXECUTE);
            PacketChannel.sendToAllTracking(new PktLiquidLine(Vec3.atCenterOf(pos), getLiquidCenter(worldPosition),
                    moved), level, worldPosition);
            return true;
        }
        return false;
    }

    private void interactWithChalice(@Nonnull ServerLevel level) {
        if (tank.getFluid().isEmpty() || level.getBlockState(worldPosition.below()).getBlock() instanceof BlockFountain) {
            return;
        }
        List<LiquidInteraction> allRecipes = level.getRecipeManager()
                .getAllRecipesFor(RecipeTypesAS.LIQUID_INTERACTION.get());
        List<BlockPos> chalices = ChaliceHelper.findNearbyChalices(level, worldPosition, SEARCH_DISTANCE);
        Collections.shuffle(chalices, new Random(level.getRandom().nextLong()));
        for (BlockPos pos : chalices) {
            if (!(level.getBlockEntity(pos) instanceof BlockEntityChalice other)) continue;
            FluidStack fluid = tank.getFluid();
            FluidStack otherFluid = other.tank.getFluid();
            LiquidInteraction recipe = LiquidInteraction.pickRecipe(allRecipes.stream()
                    .filter(candidate -> candidate.matches(fluid, otherFluid)).toList(), level.getRandom());
            if (recipe == null) continue;

            recipe.consumeInputs(tank, other.tank, level.getRandom());
            Vec3 from = getLiquidCenter(worldPosition);
            Vec3 otherFrom = getLiquidCenter(pos);
            Vec3 target = from.lerp(otherFrom, 0.5);
            recipe.getResult().doResult(level, new Vector3(target.x, target.y, target.z));
            PacketChannel.sendToAllTracking(new PktLiquidLine(from, target, fluid), level, worldPosition);
            PacketChannel.sendToAllTracking(new PktLiquidLine(otherFrom, target, otherFluid), level, worldPosition);
            return;
        }
    }

    /** Where the liquid floats above the chalice. */
    @Nonnull
    public static Vec3 getLiquidCenter(@Nonnull BlockPos chalice) {
        return Vec3.atBottomCenterOf(chalice).add(0, 1.4, 0);
    }

    @Nonnull
    public PrecisionSingleFluidTank getTank() {
        return tank;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (access.hasCapability(cap, side)) {
            return access.getCapability(side).cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        this.tank.readNBT(compound.getCompound("tank"));
        // Earlier versions stored a lower capacity
        this.tank.setCapacity(CAPACITY_MB);
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.put("tank", tank.writeNBT());
    }
}
