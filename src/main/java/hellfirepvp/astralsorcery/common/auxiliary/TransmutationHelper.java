package hellfirepvp.astralsorcery.common.auxiliary;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.BlockTransmutation;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Turns blocks into others when they get enough starlight for a {@link BlockTransmutation}. */
public final class TransmutationHelper {

    /** Ticks without starlight after which a block has to start over. */
    private static final int TIMEOUT = 300;
    private static final double EFFECT_RANGE = 24.0;
    private static final double PROGRESS_RANGE = 15.0;

    private static final Map<GlobalPos, ActiveTransmutation> running = new HashMap<>();

    private TransmutationHelper() {}

    /** @return true if the block was transmuted */
    public static boolean receiveStarlight(@Nonnull ServerLevel level, @Nonnull BlockPos pos, double amount) {
        BlockTransmutation recipe = findRecipe(level, level.getBlockState(pos));
        if (recipe == null) return false;

        long now = level.getGameTime();
        running.values().removeIf(active -> Math.abs(now - active.lastTick) >= TIMEOUT);
        GlobalPos key = GlobalPos.of(level.dimension(), pos.immutable());
        ActiveTransmutation active = running.get(key);
        if (active == null || active.recipe != recipe) {
            active = new ActiveTransmutation(recipe);
            running.put(key, active);
        }
        active.starlight += amount;
        active.lastTick = now;
        PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.TRANSMUTATION_TICK, pos),
                level, pos, EFFECT_RANGE);

        if (active.starlight < recipe.getStarlightRequired()) return false;
        if (!level.setBlock(pos, recipe.getOutputState(), Block.UPDATE_ALL_IMMEDIATE)) {
            active.starlight *= 0.9;
            return false;
        }
        running.remove(key);
        if (recipe.getOutputState().getBlock() instanceof BlockAltar) {
            BlockAltar.AltarType type = recipe.getOutputState().getValue(BlockAltar.ALTAR_TYPE);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) <= PROGRESS_RANGE * PROGRESS_RANGE) {
                    ResearchManager.informCraftedAltar(player, type);
                }
            }
        }
        PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.TRANSMUTATION_COMPLETE, pos),
                level, pos, EFFECT_RANGE);
        return true;
    }

    /** Called on server stop. */
    public static void clearAll() {
        running.clear();
    }

    @Nullable
    private static BlockTransmutation findRecipe(@Nonnull ServerLevel level, @Nonnull BlockState state) {
        if (state.isAir()) return null;
        return level.getRecipeManager().getAllRecipesFor(RecipeTypesAS.BLOCK_TRANSMUTATION.get()).stream()
                .filter(recipe -> recipe.matchesInput(state)).findFirst().orElse(null);
    }

    private static class ActiveTransmutation {

        private final BlockTransmutation recipe;
        private double starlight = 0;
        private long lastTick = 0;

        ActiveTransmutation(@Nonnull BlockTransmutation recipe) {
            this.recipe = recipe;
        }
    }
}
