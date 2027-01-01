package hellfirepvp.astralsorcery.common.data.config.registry.sets;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Random;

/** A liquid, how much of it there is below a chunk and how common it is compared to the others. */
public record FluidRarityEntry(Fluid fluid, int guaranteedAmount, int additionalRandomAmount, int rarity) {

    @Nonnull
    public Fluid getFluid() {
        return fluid;
    }

    public int getRandomAmount(@Nonnull Random random) {
        return guaranteedAmount + (additionalRandomAmount > 0 ? random.nextInt(additionalRandomAmount) : 0);
    }

    /** @return null if the text is malformed or there is no such liquid */
    @Nullable
    public static FluidRarityEntry deserialize(@Nonnull String text) {
        String[] split = text.split(";");
        ResourceLocation name = ResourceLocation.tryParse(split[0]);
        Fluid fluid = name == null ? null : ForgeRegistries.FLUIDS.getValue(name);
        if (split.length != 4 || fluid == null || fluid == Fluids.EMPTY) return null;
        try {
            return new FluidRarityEntry(fluid, Integer.parseInt(split[1]), Integer.parseInt(split[2]),
                    Integer.parseInt(split[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
