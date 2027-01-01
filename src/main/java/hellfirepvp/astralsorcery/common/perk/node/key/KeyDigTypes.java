package hellfirepvp.astralsorcery.common.perk.node.key;

import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.event.EventFlags;
import hellfirepvp.astralsorcery.common.perk.node.KeyPerk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;

public class KeyDigTypes
extends KeyPerk {
    public KeyDigTypes(ResourceLocation name, float x, float y) {
        super(name, x, y);
    }

    @Override
    public void attachListeners(LogicalSide side, IEventBus bus) {
        super.attachListeners(side, bus);
        bus.addListener(this::onHarvest);
        bus.addListener(this::onHarvestSpeed);
    }

    private void onHarvest(PlayerEvent.HarvestCheck event) {
        if (event.canHarvest()) {
            return;
        }
        Player player = event.getEntity();
        PlayerProgress prog = ResearchHelper.getProgress(player, getSide(player));
        if (prog.getPerkData().hasPerkEffect(this) && isPickaxe(player.getMainHandItem())
                && !isPickaxeBlock(event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    private void onHarvestSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        PlayerProgress prog = ResearchHelper.getProgress(player, getSide(player));
        BlockState broken = event.getState();
        if (!prog.getPerkData().hasPerkEffect(this) || !isPickaxe(player.getMainHandItem()) || isPickaxeBlock(broken)) {
            return;
        }
        if (broken.is(BlockTags.MINEABLE_WITH_AXE) || broken.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            EventFlags.CHECK_BREAK_SPEED.executeWithFlag(() -> {
                float speed = player.getDigSpeed(Blocks.STONE.defaultBlockState(), event.getPosition().orElse(null));
                event.setNewSpeed(Math.max(event.getNewSpeed(), speed));
            });
        }
    }

    private static boolean isPickaxe(ItemStack stack) {
        return !stack.isEmpty() && stack.canPerformAction(ToolActions.PICKAXE_DIG);
    }

    /** Blocks that need a hoe or a better pickaxe stay as they are. */
    private static boolean isPickaxeBlock(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_HOE);
    }
}
