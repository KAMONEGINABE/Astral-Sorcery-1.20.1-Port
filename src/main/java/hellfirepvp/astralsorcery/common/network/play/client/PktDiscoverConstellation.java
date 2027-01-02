/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.client;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.CelestialHandler;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityObservatory;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import hellfirepvp.astralsorcery.common.util.MiscUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * Client → Server: Player claims to have identified a constellation
 * through the telescope GUI. Server validates:
 * <ol>
 *   <li>Player is near a telescope</li>
 *   <li>It is nighttime</li>
 *   <li>The constellation is currently visible</li>
 *   <li>The player has seen a drawing of it, and hasn't already discovered it</li>
 * </ol>
 * On success, records the discovery and syncs to client.
 */
public class PktDiscoverConstellation {

    private static final int TELESCOPE_DISTANCE = 8;

    @Nonnull
    private final ResourceLocation constellationKey;

    public PktDiscoverConstellation(@Nonnull ResourceLocation constellationKey) {
        this.constellationKey = constellationKey;
    }

    public static void encode(@Nonnull PktDiscoverConstellation pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeResourceLocation(pkt.constellationKey);
    }

    @Nonnull
    public static PktDiscoverConstellation decode(@Nonnull FriendlyByteBuf buf) {
        return new PktDiscoverConstellation(buf.readResourceLocation());
    }

    public static void handle(@Nonnull PktDiscoverConstellation pkt,
                               @Nonnull Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            performDiscovery(player, pkt.constellationKey);
        });
        ctx.get().setPacketHandled(true);
    }

    /** Whether the player has a telescope with open sky above it. */
    private static boolean isLookingThroughTelescope(@Nonnull ServerPlayer player) {
        Level level = player.level();
        return player.isHolding(ItemsAS.HAND_TELESCOPE.get()) && MiscUtils.canSeeSky(level, player.blockPosition().above())
                || BlockPos.betweenClosedStream(player.getBoundingBox().inflate(TELESCOPE_DISTANCE))
                        .filter(level::isLoaded)
                        .filter(pos -> level.getBlockEntity(pos) instanceof BlockEntityTelescope
                                || level.getBlockEntity(pos) instanceof BlockEntityObservatory)
                        .anyMatch(pos -> MiscUtils.canSeeSky(level, pos.above()));
    }

    private static void performDiscovery(@Nonnull ServerPlayer player,
                                          @Nonnull ResourceLocation constellationKey) {
        Level level = player.level();

        // Must be nighttime
        if (!DayTimeHelper.isNight(level)) {
            AstralSorcery.log.debug("Discovery denied for {}: not nighttime",
                    player.getName().getString());
            return;
        }

        // Constellation must exist in the registry
        IConstellation constellation = ConstellationRegistry.getConstellation(constellationKey);
        if (constellation == null) {
            AstralSorcery.log.debug("Discovery denied: unknown constellation {}",
                    constellationKey);
            return;
        }

        // Constellation must be currently visible
        boolean visible = CelestialHandler.getVisibleConstellations(level).stream()
                .anyMatch(c -> c.getRegistryName().equals(constellationKey));
        if (!visible) {
            AstralSorcery.log.debug("Discovery denied for {}: constellation {} not visible",
                    player.getName().getString(), constellationKey);
            return;
        }

        if (!isLookingThroughTelescope(player)) {
            AstralSorcery.log.debug("Discovery denied for {}: no telescope", player.getName().getString());
            return;
        }

        // Player progress check
        PlayerProgress progress = PlayerProgressHelper.getProgress(player);
        if (progress == null) return;

        // Already discovered?
        // Only constellations the player has a drawing of can be recognised in the sky
        if (progress.hasDiscovered(constellationKey) || !progress.hasSeen(constellationKey)
                || !constellation.canDiscover(player, progress)) {
            return;
        }

        if (ResearchManager.discoverConstellation(player, constellationKey)) {
            player.sendSystemMessage(Component.translatable("astralsorcery.progress.constellation.discover.chat",
                    constellation.getConstellationName().withStyle(ChatFormatting.GRAY)).withStyle(ChatFormatting.BLUE));
        }
    }
}
