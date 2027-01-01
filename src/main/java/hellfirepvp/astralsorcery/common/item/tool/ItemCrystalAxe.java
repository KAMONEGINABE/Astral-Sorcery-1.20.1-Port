package hellfirepvp.astralsorcery.common.item.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import hellfirepvp.astralsorcery.common.crystal.CrystalCalculations;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemCrystalAxe extends AxeItem implements CrystalToolItem {

    public ItemCrystalAxe() {
        super(CrystalToolTier.INSTANCE, 0F, 0F, new Properties().setNoRepair());
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return CrystalCalculations.getToolDurability(super.getMaxDamage(stack), stack);
    }

    @Override
    public float getDestroySpeed(@Nonnull ItemStack stack, @Nonnull BlockState state) {
        // Leaves are for hoes in vanilla, but crystal axes cut them too
        float speed = state.is(BlockTags.LEAVES) ? getTier().getSpeed() : super.getDestroySpeed(stack, state);
        return speed > 1F ? CrystalCalculations.getToolEfficiency(speed, stack) : speed;
    }

    /** Hitting something wears this off as much as breaking a block. */
    @Override
    public boolean hurtEnemy(@Nonnull ItemStack stack, @Nonnull LivingEntity target, @Nonnull LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, entity -> entity.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Nonnull
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot != EquipmentSlot.MAINHAND ? ImmutableMultimap.of()
                : CrystalToolItem.createModifiers(BASE_ATTACK_DAMAGE_UUID, 11.0, BASE_ATTACK_SPEED_UUID, -3.0);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
                                @Nonnull TooltipFlag flag) {
        addToolTooltip(stack, tooltip);
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
