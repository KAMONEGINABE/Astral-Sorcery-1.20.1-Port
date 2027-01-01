package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.common.item.ItemChisel;
import hellfirepvp.astralsorcery.common.item.ItemStarmetalIngot;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * A dropped starmetal ingot. A player who hits it with a chisel gets stardust, which mostly uses up an ingot.
 */
public class EntityStarmetal extends EntityItemHighlighted implements InteractableEntity {

    public EntityStarmetal(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
    }

    public EntityStarmetal(EntityType<? extends ItemEntity> type, Level level,
                            double x, double y, double z, @Nonnull ItemStack stack) {
        super(type, level);
        setPos(x, y, z);
        setItem(stack);
        this.lifespan = stack.isEmpty() ? 6000 : Integer.MAX_VALUE;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean skipAttackInteraction(@Nonnull Entity attacker) {
        if (attacker instanceof ServerPlayer player && player.getMainHandItem().getItem() instanceof ItemChisel) {
            chisel(player, player.getMainHandItem());
        }
        return true;
    }

    private void chisel(@Nonnull ServerPlayer player, @Nonnull ItemStack chisel) {
        if (!(getItem().getItem() instanceof ItemStarmetalIngot)) return;
        boolean split = random.nextFloat() < 0.4F
                && createStardust(chisel.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE));
        if (split || random.nextFloat() < 0.35F) {
            chisel.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
    }

    private boolean createStardust(int fortune) {
        ItemStack stardust = new ItemStack(ItemsAS.STARDUST.get());
        ItemUtils.dropItemNaturally(level(), getX(), getY() + 0.25, getZ(), stardust);

        float breakChance = 0.90f - Math.min(fortune, 10) * 0.06f;
        if (random.nextFloat() < breakChance) {
            ItemStack thisStack = getItem();
            thisStack.shrink(1);
            setItem(thisStack);
        }
        return true;
    }
}
