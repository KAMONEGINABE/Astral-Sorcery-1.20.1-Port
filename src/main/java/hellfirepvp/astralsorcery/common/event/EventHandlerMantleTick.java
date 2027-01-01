/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.event;

import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;

/**
 * Drives per-player-tick callbacks for all active {@link MantleEffect} instances.
 * Replaces the 1.16 observerlib ITickHandler registered per MantleEffect subclass.
 * Registered on the Forge event bus in CommonProxy.
 */
public class EventHandlerMantleTick {

    @SubscribeEvent
    public void onPlayerTick(@Nonnull TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player.level().isClientSide()) return;

        MantleEffect effect = ItemMantle.getEffect(event.player, null);
        if (effect != null) {
            effect.onServerTick(event.player);
        }
    }
}
