package hellfirepvp.astralsorcery.mixin;

import hellfirepvp.astralsorcery.common.enchantment.dynamic.DynamicEnchantmentHelper;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lets loot tables see the enchantments an amulet or perk adds, e.g. silk touch.
 */
@Mixin(ItemPredicate.class)
public class MixinItemPredicate {

    @Redirect(
        method = "matches",
        at = @At(value = "INVOKE",
                target = "Lnet/minecraft/world/item/ItemStack;getAllEnchantments()Ljava/util/Map;", remap = false)
    )
    private Map<Enchantment, Integer> addDynamicEnchantments(ItemStack stack) {
        return DynamicEnchantmentHelper.addNewLevels(new LinkedHashMap<>(stack.getAllEnchantments()), stack);
    }
}
