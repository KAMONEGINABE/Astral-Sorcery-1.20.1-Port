package hellfirepvp.astralsorcery.common.data.research;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Facade for accessing player research data on both sides.
 *
 * <p>Client-side delegates to {@link PlayerProgressManager#getClientProgress()}.
 * Server-side reads the player capability directly.
 *
 * <p>1.16 → 1.20: removed file-I/O and UUID-map server cache —
 * server progress is now stored as a Forge capability on the player entity
 * and never held in a static map.</p>
 */
public final class ResearchHelper {

    private ResearchHelper() {}

    @OnlyIn(Dist.CLIENT)
    @Nonnull
    public static PlayerProgress getClientProgress() {
        return PlayerProgressManager.getClientProgress();
    }

    /**
     * @return what the given player has achieved. Not {@link PlayerProgress#isValid() valid} if there is
     *         nothing known about them.
     */
    @Nonnull
    public static PlayerProgress getProgress(@Nullable Player player, @Nonnull LogicalSide side) {
        if (side.isClient()) {
            return getClientProgress();
        }
        PlayerProgress progress = player instanceof ServerPlayer serverPlayer
                ? PlayerProgressManager.getProgress(serverPlayer) : null;
        return progress != null ? progress : PlayerProgress.createInvalid();
    }

    @Nonnull
    public static PlayerProgress getProgress(@Nonnull ServerPlayer player) {
        PlayerProgress p = PlayerProgressManager.getProgress(player);
        return p != null ? p : new PlayerProgress();
    }
}
