package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.crafting.nojson.WorldFreezingRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.WorldMeltableRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.freezing.WorldFreezingRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.meltable.WorldMeltableRecipe;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.util.block.iterator.BlockRandomPositionGenerator;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.function.Consumer;

/** Melts the blocks below it. Corrupted, it freezes them. */
public class CEffectFornax extends PositionListEffect<PositionListEffect.Entry> {

    public static final Config CONFIG = new Config("fornax", 8, 2);

    public CEffectFornax() {
        super(ConstellationsAS.FORNAX, 1, new BlockRandomPositionGenerator().andFilter(pos -> pos.getY() < 0));
        excludeRitualPositions();
        selectSphericalPositions();
    }

    @Nonnull
    @Override
    protected Entry createElement(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        return new Entry(pos);
    }

    @Nonnull
    @Override
    protected Entry recreateElement(@Nonnull BlockPos pos) {
        return new Entry(pos);
    }

    @Override
    public void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                           @Nonnull ConstellationEffectProperties properties) {
        peekNewPosition(level, pos, properties).ifLeft(entry -> {
            if (!convert(level, pos, entry.getPos(), properties.isCorrupted())) {
                sendConstellationPing(level, entry.getPos());
            }
        });
    }

    private static boolean convert(@Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull BlockPos at,
                                   boolean freeze) {
        Consumer<ItemStack> output = stack -> ItemUtils.dropItemNaturally(level,
                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, stack);
        if (freeze) {
            WorldFreezingRecipe recipe = WorldFreezingRegistry.INSTANCE.getRecipeFor(level, at);
            if (recipe == null) return false;
            recipe.doOutput(level, at, level.getBlockState(at), output);
        } else {
            WorldMeltableRecipe recipe = WorldMeltableRegistry.INSTANCE.getRecipeFor(level, at);
            if (recipe == null) return false;
            recipe.doOutput(level, at, level.getBlockState(at), output);
        }
        return true;
    }

    @Nonnull
    @Override
    public Config getConfig() {
        return CONFIG;
    }
}
