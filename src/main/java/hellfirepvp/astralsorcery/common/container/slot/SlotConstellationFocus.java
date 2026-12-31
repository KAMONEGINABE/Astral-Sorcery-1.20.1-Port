package hellfirepvp.astralsorcery.common.container.slot;

import hellfirepvp.astralsorcery.common.item.base.IConstellationFocus;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * Slot for the attuned crystal that focuses an altar on a constellation.
 */
public class SlotConstellationFocus extends Slot {

    private final BlockEntityAltar altar;

    public SlotConstellationFocus(@Nonnull BlockEntityAltar altar, int x, int y) {
        super(new SimpleContainer(1), 0, x, y);
        this.altar = altar;
    }

    @Override
    public boolean mayPlace(@Nonnull ItemStack stack) {
        return stack.getItem() instanceof IConstellationFocus focus && focus.getFocusConstellation(stack) != null;
    }

    @Override
    @Nonnull
    public ItemStack getItem() {
        return altar.getFocusItem();
    }

    @Override
    public void set(@Nonnull ItemStack stack) {
        altar.setFocusItem(stack);
        setChanged();
    }

    @Override
    @Nonnull
    public ItemStack remove(int amount) {
        ItemStack focus = altar.getFocusItem();
        altar.setFocusItem(ItemStack.EMPTY);
        return focus;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
