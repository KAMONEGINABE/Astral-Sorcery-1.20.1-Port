package hellfirepvp.astralsorcery.common.crafting.nojson.fountain;

import hellfirepvp.astralsorcery.common.tile.BlockEntityFountain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nonnull;

/**
 * What an evershifting fountain does, which depends on the prime below it.
 *
 * @param <C> what the effect remembers about a fountain while it works
 */
public abstract class FountainEffect<C> {

    private final ResourceLocation id;

    protected FountainEffect(@Nonnull ResourceLocation id) {
        this.id = id;
    }

    @Nonnull
    public ResourceLocation getId() {
        return id;
    }

    @Nonnull
    public abstract C createContext(@Nonnull BlockEntityFountain fountain);

    /** Called every tick on the server once the fountain is warmed up. */
    public abstract void tickRunning(@Nonnull ServerLevel level, @Nonnull BlockEntityFountain fountain,
                                     @Nonnull C context);

    /** The phases of a fountain, in the order in which it goes through them. */
    public enum OperationSegment {

        /** There is no prime or no liquid starlight. */
        INACTIVE(0),
        STARTUP(60),
        PREPARATION(200),
        RUNNING(0);

        private final int duration;

        OperationSegment(int duration) {
            this.duration = duration;
        }

        @Nonnull
        public static OperationSegment at(int operationTick) {
            if (operationTick <= 0) return INACTIVE;
            if (operationTick <= STARTUP.duration) return STARTUP;
            return operationTick <= STARTUP.duration + PREPARATION.duration ? PREPARATION : RUNNING;
        }

        /** @return how far the fountain is in this phase, from 0 to 1 */
        public float getPercent(int operationTick) {
            int start = this == STARTUP ? 0 : STARTUP.duration;
            return duration == 0 ? 1F : Math.min(1F, Math.max(0, operationTick - start) / (float) duration);
        }
    }
}
