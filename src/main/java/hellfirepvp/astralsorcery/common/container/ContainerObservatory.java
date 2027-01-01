package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.entity.EntityObservatoryHelper;
import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityObservatory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/** Open while a player looks through an observatory, which follows their view then. Has no slots. */
public class ContainerObservatory extends AbstractContainerMenu {

    private final BlockEntityObservatory observatory;

    public ContainerObservatory(int containerId, @Nonnull BlockEntityObservatory observatory) {
        super(MenuTypesAS.OBSERVATORY.get(), containerId);
        this.observatory = observatory;
    }

    @Nonnull
    public static ContainerObservatory fromNetwork(int containerId, @Nonnull Inventory inventory,
                                                   @Nonnull FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof BlockEntityObservatory observatory) {
            return new ContainerObservatory(containerId, observatory);
        }
        throw new IllegalStateException("No observatory at " + pos);
    }

    @Nonnull
    public BlockEntityObservatory getObservatory() {
        return observatory;
    }

    @Nonnull
    @Override
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        return !observatory.isRemoved() && player.getVehicle() instanceof EntityObservatoryHelper helper
                && observatory.isHelper(helper);
    }
}
