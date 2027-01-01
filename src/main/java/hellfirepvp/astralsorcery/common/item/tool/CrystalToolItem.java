package hellfirepvp.astralsorcery.common.item.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import hellfirepvp.astralsorcery.common.crystal.CalculationContext;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributeItem;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

/** A tool made of crystals, whose attributes affect its durability and speed or damage. */
public interface CrystalToolItem extends CrystalAttributeItem {

    @OnlyIn(Dist.CLIENT)
    default void addToolTooltip(@Nonnull ItemStack stack, @Nonnull List<Component> tooltip) {
        CrystalAttributes attributes = getAttributes(stack);
        if (attributes != null) {
            attributes.addTooltip(tooltip, CalculationContext.Builder.newBuilder()
                    .addUsage(CrystalPropertiesAS.Usages.USE_TOOL_DURABILITY)
                    .addUsage(CrystalPropertiesAS.Usages.USE_TOOL_EFFECTIVENESS)
                    .build());
        }
    }

    @Nonnull
    static Multimap<Attribute, AttributeModifier> createModifiers(@Nonnull UUID damageId, double damage,
                                                                  @Nonnull UUID speedId, double speed) {
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(damageId, "Tool modifier", damage,
                        AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(speedId, "Tool modifier", speed,
                        AttributeModifier.Operation.ADDITION));
    }
}
