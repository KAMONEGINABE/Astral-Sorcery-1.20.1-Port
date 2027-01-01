package hellfirepvp.astralsorcery.common.crafting.nojson.attunement;

import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.nojson.CustomRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.Objects;

/** Something the attunement altar does with its active constellation. */
public abstract class AttunementRecipe<T extends AttunementRecipe.Active<?>> extends CustomRecipe {

    public AttunementRecipe(@Nonnull ResourceLocation key) {
        super(key);
    }

    public abstract boolean canStartCrafting(@Nonnull BlockEntityAttunementAltar altar);

    /** Only called after {@link #canStartCrafting}. */
    @Nonnull
    public abstract T createRecipe(@Nonnull BlockEntityAttunementAltar altar);

    /** Reads a running recipe on the client. */
    @Nonnull
    public abstract T deserialize(@Nonnull CompoundTag nbt);

    /** The space above the altar where what is attuned has to be. */
    @Nonnull
    protected static AABB getAttunementArea(@Nonnull BlockEntityAttunementAltar altar) {
        return new AABB(altar.getBlockPos().above()).inflate(1.0);
    }

    /** What is closest to the middle of the space above the altar. */
    @Nullable
    protected static <E extends Entity> E findClosest(@Nonnull BlockEntityAttunementAltar altar,
                                                      @Nonnull Class<E> type) {
        Level level = altar.getLevel();
        if (level == null) return null;
        Vec3 center = Vec3.atBottomCenterOf(altar.getBlockPos()).add(0, 1.5, 0);
        return level.getEntitiesOfClass(type, getAttunementArea(altar)).stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)))
                .orElse(null);
    }

    /** A recipe that is running. */
    public abstract static class Active<T extends AttunementRecipe<? extends Active<T>>> {

        private final T recipe;
        private final IConstellation constellation;
        private int tick = 0;

        protected Active(@Nonnull T recipe, @Nonnull IConstellation constellation) {
            this.recipe = recipe;
            this.constellation = constellation;
        }

        protected Active(@Nonnull T recipe, @Nonnull CompoundTag nbt) {
            this(recipe, Objects.requireNonNull(ConstellationRegistry.getConstellation(
                    ResourceLocation.tryParse(nbt.getString("constellation")))));
            this.tick = nbt.getInt("tick");
        }

        @Nonnull
        public final T getRecipe() {
            return recipe;
        }

        @Nonnull
        public final IConstellation getConstellation() {
            return constellation;
        }

        public final int getTick() {
            return tick;
        }

        public final void tick(@Nonnull LogicalSide side, @Nonnull BlockEntityAttunementAltar altar) {
            doTick(side, altar);
            tick++;
        }

        public void startCrafting(@Nonnull BlockEntityAttunementAltar altar) {}

        public abstract void finishRecipe(@Nonnull BlockEntityAttunementAltar altar);

        protected abstract void doTick(@Nonnull LogicalSide side, @Nonnull BlockEntityAttunementAltar altar);

        protected abstract int getDuration();

        public final boolean isFinished(@Nonnull BlockEntityAttunementAltar altar) {
            return tick >= getDuration();
        }

        /** Whether everything is still in place. Otherwise the recipe stops. */
        public boolean matches(@Nonnull BlockEntityAttunementAltar altar) {
            return constellation.equals(altar.getActiveConstellation()) && recipe.canStartCrafting(altar);
        }

        public void writeToNBT(@Nonnull CompoundTag nbt) {
            nbt.putInt("tick", tick);
            nbt.putString("constellation", constellation.getRegistryName().toString());
        }
    }
}
