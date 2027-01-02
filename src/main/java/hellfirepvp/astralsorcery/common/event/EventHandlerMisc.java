/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.event;

import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.lib.CapabilitiesAS;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.ChunkEvent;
import hellfirepvp.astralsorcery.common.item.ItemTome;
import hellfirepvp.astralsorcery.common.item.crystal.ItemCrystalBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;

import hellfirepvp.astralsorcery.common.effect.EffectDropModifier;
import hellfirepvp.astralsorcery.mixin.accessor.AreaEffectCloudAccessor;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

import javax.annotation.Nonnull;

/**
 * Miscellaneous Forge event handlers.
 *
 * <p>Handles: lectern + ItemTome â†’ open journal; crystal item toss owner tracking.</p>
 *
 * <p>1.16 â†’ 1.20: EntityJoinWorldEvent â†’ EntityJoinLevelEvent;
 * TileEntity â†’ BlockEntity; nobody can sleep during a solar eclipse;
 * ItemEntity.setThrower(Entity) stable; LecternBlockEntity.getBook() stable.</p>
 */
public final class EventHandlerMisc {

    private EventHandlerMisc() {}

    /**
     * Tag crystal item entities with the thrower's UUID so they can be
     * attributed to the correct player when picked up or processed.
     */
    @SubscribeEvent
    public static void onCrystalToss(@Nonnull ItemTossEvent event) {
        if (event.getPlayer().level().isClientSide()) return;
        ItemStack thrown = event.getEntity().getItem();
        if (thrown.getItem() instanceof ItemCrystalBase) {
            event.getEntity().setThrower(event.getPlayer().getUUID());
        }
    }

    /** A solar eclipse is as dark as the night, but it isn't one. */
    @SubscribeEvent
    public static void onSleep(@Nonnull PlayerSleepInBedEvent event) {
        WorldContext ctx = SkyHandler.getContext(event.getEntity().level());
        if (ctx != null && ctx.getCelestialEventHandler().getSolarEclipse().isActiveNow() && event.getResultStatus() == null) {
            event.setResult(Player.BedSleepingProblem.NOT_POSSIBLE_NOW);
        }
    }

    /** Creepers would otherwise leave a cloud that spreads the drop modifier. */
    @SubscribeEvent
    public static void onSpawnEffectCloud(@Nonnull EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof AreaEffectCloudAccessor cloud && cloud.astralSorcery$getEffects().stream()
                .anyMatch(effect -> effect.getEffect() instanceof EffectDropModifier)) {
            event.setCanceled(true);
        }
    }

    /**
     * If a player right-clicks a lectern that contains an ItemTome (the Astral
     * Journal), open the journal screen instead of the vanilla book UI.
     */
    @SubscribeEvent
    public static void onLecternInteract(@Nonnull PlayerInteractEvent.RightClickBlock event) {
        BlockPos pos = event.getPos();
        net.minecraft.world.level.Level interactLevel = event.getLevel();
        BlockEntity be = interactLevel.getBlockEntity(pos);
        if (!(be instanceof LecternBlockEntity lectern)) return;
        if (!(lectern.getBook().getItem() instanceof ItemTome)) return;
        event.setCanceled(true);
        if (interactLevel.isClientSide()) {
            DistExecutor.safeRunWhenOn(Dist.CLIENT,
                    () -> hellfirepvp.astralsorcery.client.screen.ClientScreenHandler::openJournalScreen);
        }
    }


    /** Decides which liquid is hidden below a chunk when it loads for the first time. */
    @SubscribeEvent
    public static void onChunkLoad(@Nonnull ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        chunk.getCapability(CapabilitiesAS.CHUNK_FLUID()).ifPresent(entry -> {
            if (!entry.isInitialized()) {
                entry.generate(level.getSeed() ^ (long) chunk.getPos().x << 32 ^ chunk.getPos().z);
                chunk.setUnsaved(true);
            }
        });
    }
}
