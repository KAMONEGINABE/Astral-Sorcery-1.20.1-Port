/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.auxiliary;

import hellfirepvp.astralsorcery.common.util.tick.TickManager;
import hellfirepvp.astralsorcery.common.util.tick.TimeoutList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;

import javax.annotation.Nonnull;
import java.util.UUID;

/** Remembers for a moment what has an effect on a player, so that other effects can take it into account. */
public final class PlayerAffectionFlags {

    private static final int DURATION = 10;
    private static final TimeoutList<Affection> AFFECTIONS = new TimeoutList<>(null, TickEvent.Type.SERVER);

    private PlayerAffectionFlags() {}

    public static void attachTickListener(@Nonnull TickManager manager) {
        manager.register(AFFECTIONS);
    }

    public static void markAffected(@Nonnull Player player, @Nonnull ResourceLocation source) {
        AFFECTIONS.setOrAddTimeout(DURATION, new Affection(player.getUUID(), source));
    }

    public static boolean isAffected(@Nonnull Player player, @Nonnull ResourceLocation source) {
        return AFFECTIONS.contains(new Affection(player.getUUID(), source));
    }

    public static void clearServer() {
        AFFECTIONS.clear();
    }

    private record Affection(@Nonnull UUID player, @Nonnull ResourceLocation source) {}
}
