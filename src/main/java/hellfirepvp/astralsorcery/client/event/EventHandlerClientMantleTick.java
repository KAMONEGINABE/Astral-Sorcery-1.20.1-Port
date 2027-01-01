/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.event;

import hellfirepvp.astralsorcery.client.effect.MantleEffects;
import hellfirepvp.astralsorcery.common.constellation.mantle.MantleEffect;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;

/**
 * Client-side counterpart to EventHandlerMantleTick.
 * Shows the particles of all worn mantles.
 * Registered from {@link hellfirepvp.astralsorcery.client.ClientProxy#attachEventHandlers}.
 */
@OnlyIn(Dist.CLIENT)
public class EventHandlerClientMantleTick {

    @SubscribeEvent
    public void onPlayerTick(@Nonnull TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.side != net.minecraftforge.fml.LogicalSide.CLIENT) return;

        MantleEffect effect = ItemMantle.getEffect(event.player, null);
        if (effect != null) {
            MantleEffects.play(event.player, effect);
        }
    }
}
