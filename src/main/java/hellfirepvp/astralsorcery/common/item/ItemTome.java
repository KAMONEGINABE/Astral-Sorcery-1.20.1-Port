package hellfirepvp.astralsorcery.common.item;

import hellfirepvp.astralsorcery.client.screen.ClientScreenHandler;
import hellfirepvp.astralsorcery.common.container.ContainerTome;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.item.base.PerkExperienceRevealer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nonnull;

/**
 * Tome of Knowledge — the Astral Sorcery journal that tracks discoveries,
 * constellations, and research progress. Opened by right-clicking; sneaking opens the
 * storage for constellation papers.
 *
 * <p>1.16 -> 1.20 changes: ActionResult -> InteractionResultHolder,
 * World -> Level, PlayerEntity -> Player.</p>
 */
public class ItemTome extends ItemAS implements PerkExperienceRevealer {

    public ItemTome() {
        super(new Properties().stacksTo(1));
    }

    @Nonnull
    @Override
    public InteractionResultHolder<ItemStack> use(@Nonnull Level level, @Nonnull Player player,
                                                  @Nonnull InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                openJournalClient();
            }
        } else if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) {
            int slot = player.getInventory().selected;
            NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                    (id, inventory, opener) -> new ContainerTome(id, inventory, slot),
                    Component.translatable("screen.astralsorcery.tome")), buf -> buf.writeVarInt(slot));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Nonnull
    @Override
    public InteractionResult useOn(@Nonnull UseOnContext context) {
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (state.getBlock() instanceof LecternBlock && LecternBlock.tryPlaceBook(context.getPlayer(), level,
                context.getClickedPos(), state, context.getItemInHand())) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return InteractionResult.PASS;
    }

    @OnlyIn(Dist.CLIENT)
    private static void openJournalClient() {
        ClientScreenHandler.openJournalScreen();
    }
}
