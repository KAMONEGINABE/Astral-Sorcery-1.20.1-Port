package hellfirepvp.astralsorcery.common.entity;

import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalProperty;
import hellfirepvp.astralsorcery.common.item.ItemChisel;
import hellfirepvp.astralsorcery.common.item.crystal.ItemCrystalBase;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * A dropped crystal. It doesn't despawn and breaks into two when a player hits it with a chisel.
 */
public class EntityCrystal extends EntityItemExplosionResistant implements InteractableEntity {

    public EntityCrystal(EntityType<? extends EntityCrystal> type, Level level) {
        super(type, level);
        this.lifespan = Integer.MAX_VALUE;
    }

    public EntityCrystal(EntityType<? extends EntityCrystal> type, Level level,
                          double x, double y, double z, @Nonnull ItemStack stack) {
        super(type, level, x, y, z, stack);
        this.lifespan = Integer.MAX_VALUE;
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
        ItemStack stack = getItem();
        if (!(stack.getItem() instanceof ItemCrystalBase crystal)) return;
        CrystalAttributes attributes = crystal.getAttributes(stack);
        if (attributes == null) return;
        boolean split = random.nextFloat() < 0.35F && splitCrystal(crystal, stack, attributes,
                chisel.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE), random);
        if (split || random.nextFloat() < 0.35F) {
            chisel.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        }
    }

    private boolean splitCrystal(ItemCrystalBase base, ItemStack thisStack,
                                   CrystalAttributes attrs, int fortune,
                                   @Nonnull RandomSource rng) {
        ItemCrystalBase splinter = base.getInertDuplicateItem();
        ItemStack created = new ItemStack(splinter);

        int maxSplit = Mth.ceil(attrs.getTotalTierLevel() / 2f);
        if (maxSplit >= attrs.getTotalTierLevel()) return false;

        int lostModifiers = 0;
        if (maxSplit > 1 && rng.nextFloat() < (0.6f / (fortune + 1))) {
            lostModifiers++;
            if (maxSplit > 2 && rng.nextFloat() < (0.2f / (fortune + 1))) {
                lostModifiers++;
            }
        }

        CrystalAttributes resultThis = attrs;
        CrystalAttributes.Builder splitBuilder = CrystalAttributes.Builder.newBuilder(false);
        for (int i = 0; i < maxSplit; i++) {
            List<CrystalProperty> props = new ArrayList<>(resultThis.getProperties());
            if (props.isEmpty()) break;
            CrystalProperty prop = props.get(rng.nextInt(props.size()));
            resultThis = resultThis.modifyLevel(prop, -1);
            if (lostModifiers > 0) {
                lostModifiers--;
            } else {
                splitBuilder.addProperty(prop, 1);
            }
        }

        base.setAttributes(thisStack, resultThis);
        splinter.setAttributes(created, splitBuilder.build());
        ItemUtils.dropItemNaturally(level(), getX(), getY() + 0.25, getZ(), created);
        return true;
    }
}
