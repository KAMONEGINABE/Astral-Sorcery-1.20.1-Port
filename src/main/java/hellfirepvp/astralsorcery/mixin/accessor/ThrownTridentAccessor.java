/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.mixin.accessor;

import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to the trident a thrown one came from. */
@Mixin(ThrownTrident.class)
public interface ThrownTridentAccessor {

    @Accessor("tridentItem")
    ItemStack astralsorcery$getTridentItem();
}
