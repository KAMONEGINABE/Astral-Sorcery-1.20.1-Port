package hellfirepvp.astralsorcery.common.container;

import hellfirepvp.astralsorcery.common.container.slot.SlotConstellationPaper;
import hellfirepvp.astralsorcery.common.container.slot.SlotUnclickable;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * The papers in the tome. They are kept in the progress of the player, so every tome holds the same ones.
 */
public class ContainerTome extends AbstractContainerMenu {

    private static final int PLAYER_SLOTS = 36;
    private static final int PAPER_SLOTS = 27;

    private final ItemStackHandler papers = new ItemStackHandler(PAPER_SLOTS);
    private final Player player;

    /** @param tomeSlot where the tome is in the inventory; it can't be moved */
    public ContainerTome(int containerId, @Nonnull Inventory inventory, int tomeSlot) {
        super(MenuTypesAS.TOME.get(), containerId);
        this.player = inventory.player;
        if (player instanceof ServerPlayer serverPlayer) {
            List<ResourceLocation> stored = ResearchHelper.getProgress(serverPlayer).getStoredConstellationPapers();
            for (int i = 0; i < Math.min(stored.size(), PAPER_SLOTS); i++) {
                ItemStack paper = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
                ItemConstellationPaper.setConstellation(paper, stored.get(i));
                papers.setStackInSlot(i, paper);
            }
        }
        for (int slot = 9; slot < PLAYER_SLOTS; slot++) {
            addPlayerSlot(inventory, slot, tomeSlot, 84 + (slot / 9 - 1) * 18);
        }
        for (int slot = 0; slot < 9; slot++) {
            addPlayerSlot(inventory, slot, tomeSlot, 142);
        }
        for (int slot = 0; slot < PAPER_SLOTS; slot++) {
            addSlot(new SlotConstellationPaper(papers, slot, 8 + slot % 9 * 18, 13 + slot / 9 * 18, this::savePapers));
        }
    }

    @Nonnull
    public static ContainerTome fromNetwork(int containerId, @Nonnull Inventory inventory, @Nonnull FriendlyByteBuf buf) {
        return new ContainerTome(containerId, inventory, buf.readVarInt());
    }

    private void addPlayerSlot(Inventory inventory, int slot, int tomeSlot, int y) {
        int x = 8 + slot % 9 * 18;
        addSlot(slot == tomeSlot ? new SlotUnclickable(inventory, slot, x, y) : new Slot(inventory, slot, x, y));
    }

    private void savePapers() {
        if (player instanceof ServerPlayer serverPlayer) {
            ResearchManager.updateConstellationPapers(serverPlayer, IntStream.range(0, PAPER_SLOTS)
                    .mapToObj(papers::getStackInSlot)
                    .map(paper -> paper.isEmpty() ? null : ItemConstellationPaper.getConstellation(paper))
                    .filter(Objects::nonNull).toList());
        }
    }

    @Nonnull
    @Override
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack before = stack.copy();
        boolean moved;
        if (index >= PLAYER_SLOTS) {
            moved = moveItemStackTo(stack, 0, PLAYER_SLOTS, false);
        } else if (getSlot(PLAYER_SLOTS).mayPlace(stack)) {
            moved = moveItemStackTo(stack, PLAYER_SLOTS, slots.size(), false);
        } else if (index < 27) {
            moved = moveItemStackTo(stack, 27, PLAYER_SLOTS, false);
        } else {
            moved = moveItemStackTo(stack, 0, 27, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.set(stack.isEmpty() ? ItemStack.EMPTY : stack);
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        return true;
    }
}
