package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Menu of the altars: the player inventory in the slots 0 to 35, followed by those slots of the 5x5 grid
 * the altar tier offers.
 */
public abstract class ContainerAltarBase extends AbstractContainerMenu {

    protected static final int PLAYER_SLOTS = 36;
    private static final int HOTBAR_START = 27;

    @Nonnull
    private final BlockEntityAltar altar;

    protected ContainerAltarBase(@Nullable MenuType<?> type, int containerId, @Nonnull Inventory playerInv,
                                 @Nonnull BlockEntityAltar altar) {
        super(type, containerId);
        this.altar = altar;

        boolean isSmall = altar.getAltarType() == BlockAltar.AltarType.DISCOVERY;
        addPlayerSlots(playerInv, isSmall ? 8 : 48, isSmall ? 84 : 120);
        addAltarSlots(isSmall ? 44 : 84, isSmall ? -7 : 11);

        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return altar.getStoredStarlight();
            }

            @Override
            public void set(int value) {
                altar.setStoredStarlight(value);
            }
        });
    }

    private void addPlayerSlots(@Nonnull Inventory playerInv, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, left + col * 18, top + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, left + col * 18, top + 58));
        }
    }

    private void addAltarSlots(int left, int top) {
        for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
            if (altar.getAltarType().hasSlot(slot)) {
                this.addSlot(new SlotItemHandler(altar.getInventory(), slot,
                        left + slot % SimpleAltarRecipe.GRID_SIZE * 18,
                        top + slot / SimpleAltarRecipe.GRID_SIZE * 18));
            }
        }
    }

    @Nonnull
    protected static BlockEntityAltar readAltar(@Nonnull Inventory playerInv, @Nonnull FriendlyByteBuf buf) {
        if (playerInv.player.level().getBlockEntity(buf.readBlockPos()) instanceof BlockEntityAltar altar) {
            return altar;
        }
        throw new IllegalStateException("Expected BlockEntityAltar at position from buffer");
    }

    @Nonnull
    public BlockEntityAltar getAltar() {
        return altar;
    }

    /** Moves between the hotbar and the other slots, and from the altar into the player inventory. */
    @Override
    @Nonnull
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack previous = stack.copy();
        boolean moved;
        if (index < HOTBAR_START) {
            moved = this.moveItemStackTo(stack, HOTBAR_START, PLAYER_SLOTS, false);
        } else if (index < PLAYER_SLOTS) {
            moved = this.moveItemStackTo(stack, 0, HOTBAR_START, false);
        } else {
            moved = this.moveItemStackTo(stack, 0, PLAYER_SLOTS, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return previous;
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        return stillValid(ContainerLevelAccess.create(Objects.requireNonNull(altar.getLevel()), altar.getBlockPos()),
                player, altar.getBlockState().getBlock());
    }
}
