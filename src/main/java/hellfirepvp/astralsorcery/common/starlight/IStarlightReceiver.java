package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.util.block.ILocatable;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/** Block entity that takes the starlight of links ending at it. */
public interface IStarlightReceiver extends ILocatable {

    /**
     * Receive starlight from the network.
     *
     * @param amount        the amount of starlight being delivered
     * @param constellation the constellation of the incoming starlight
     */
    void receiveStarlight(double amount, @Nullable ResourceLocation constellation);
}
