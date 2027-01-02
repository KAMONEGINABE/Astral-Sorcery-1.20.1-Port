package hellfirepvp.astralsorcery.common.data.world;

import hellfirepvp.astralsorcery.common.data.config.registry.FluidRarityRegistry;
import hellfirepvp.astralsorcery.common.data.config.registry.sets.FluidRarityEntry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import java.util.Random;

/** The liquid hidden below a chunk, which the evershifting fountain brings up. Without any, it is water. */
public class ChunkFluidEntry {

    @Nonnull
    private FluidStack chunkFluid = FluidStack.EMPTY;
    private int amount = 0;
    private boolean initialized = false;

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isEmpty() {
        return chunkFluid.isEmpty() || amount <= 0;
    }

    /** Decides about the liquid, unless that happened already. */
    public void generate(long seed) {
        if (initialized) return;
        Random random = new Random(seed);
        FluidRarityEntry entry = FluidRarityRegistry.getRandomEntry(random);
        if (entry != null) {
            setFluid(entry.getFluid(), entry.getRandomAmount(random));
        }
        initialized = true;
    }

    public void setFluid(@Nonnull Fluid fluid, int amount) {
        this.chunkFluid = new FluidStack(fluid, FluidType.BUCKET_VOLUME);
        this.amount = amount;
        this.initialized = true;
    }

    @Nonnull
    public FluidStack drain(int maxAmount, @Nonnull IFluidHandler.FluidAction action) {
        if (!initialized || isEmpty()) {
            return new FluidStack(Fluids.WATER, maxAmount);
        }
        FluidStack drained = new FluidStack(chunkFluid, Math.min(maxAmount, amount));
        if (action.execute()) {
            amount -= drained.getAmount();
            if (amount <= 0) {
                chunkFluid = FluidStack.EMPTY;
            }
        }
        return drained;
    }

    @Nonnull
    public CompoundTag writeToNBT() {
        CompoundTag tag = new CompoundTag();
        tag.put("chunkFluid", chunkFluid.writeToNBT(new CompoundTag()));
        tag.putInt("mbAmount", amount);
        tag.putBoolean("initialized", initialized);
        return tag;
    }

    public void readFromNBT(@Nonnull CompoundTag tag) {
        chunkFluid = tag.contains("chunkFluid", Tag.TAG_COMPOUND)
                ? FluidStack.loadFluidStackFromNBT(tag.getCompound("chunkFluid")) : FluidStack.EMPTY;
        amount = tag.getInt("mbAmount");
        initialized = tag.getBoolean("initialized");
    }
}
