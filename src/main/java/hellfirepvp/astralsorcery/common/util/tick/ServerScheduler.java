/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.util.tick;

import net.minecraftforge.event.TickEvent;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Runs things on the server thread some ticks later. */
public final class ServerScheduler implements ITickHandler {

    public static final ServerScheduler INSTANCE = new ServerScheduler();

    private static final class Task {
        private final Runnable action;
        private int ticksLeft;

        private Task(Runnable action, int ticksLeft) {
            this.action = action;
            this.ticksLeft = ticksLeft;
        }
    }

    private final List<Task> tasks = new ArrayList<>();

    private ServerScheduler() {}

    /** Only call this on the server thread. */
    public void schedule(@Nonnull Runnable action, int ticks) {
        tasks.add(new Task(action, ticks));
    }

    public void clear() {
        tasks.clear();
    }

    @Override
    public void tick(@Nonnull TickEvent.Type type, @Nonnull Object... context) {
        List<Task> due = new ArrayList<>();
        tasks.removeIf(task -> --task.ticksLeft <= 0 && due.add(task));
        // Run after the removal, as tasks may schedule the next one
        due.forEach(task -> task.action.run());
    }

    @Nonnull
    @Override
    public EnumSet<TickEvent.Type> getHandledTypes() {
        return EnumSet.of(TickEvent.Type.SERVER);
    }

    @Override
    public boolean canFire(@Nonnull TickEvent.Phase phase) {
        return phase == TickEvent.Phase.END;
    }

    @Nonnull
    @Override
    public String getName() {
        return "Server Scheduler";
    }
}
