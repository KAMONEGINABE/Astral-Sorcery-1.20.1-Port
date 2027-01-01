/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.mixin.accessor;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to how long the server believes that a player has been floating. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FloatingTicksAccessor {

    @Accessor("aboveGroundTickCount")
    void astralsorcery$setFloatingTicks(int ticks);
}
