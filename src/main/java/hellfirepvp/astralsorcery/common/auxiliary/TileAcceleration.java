package hellfirepvp.astralsorcery.common.auxiliary;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.tile.BlockEntityLens;
import hellfirepvp.astralsorcery.common.tile.BlockEntityObservatory;
import hellfirepvp.astralsorcery.common.tile.BlockEntityPrism;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTelescope;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTranslucentBlock;
import hellfirepvp.astralsorcery.common.tile.BlockEntityTreeBeaconComponent;
import hellfirepvp.astralsorcery.common.tile.BlockEntityVanishing;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Has block entities tick more often than usual. */
public final class TileAcceleration {

    public static final List<String> DEFAULT_BLACKLIST = List.of(
            PistonMovingBlockEntity.class.getName(),
            RandomizableContainerBlockEntity.class.getName(),
            "appeng", "refinedstorage",
            BlockEntityLens.class.getName(), BlockEntityPrism.class.getName(),
            BlockEntityCollectorCrystal.class.getName(), BlockEntityAltar.class.getName(),
            BlockEntityAttunementAltar.class.getName(), BlockEntityObservatory.class.getName(),
            BlockEntityRitualLink.class.getName(), BlockEntityRitualPedestal.class.getName(),
            BlockEntitySpectralRelay.class.getName(), BlockEntityTelescope.class.getName(),
            BlockEntityTranslucentBlock.class.getName(), BlockEntityTreeBeaconComponent.class.getName(),
            BlockEntityVanishing.class.getName());

    /** Block entities that failed once, until the game is restarted. */
    private static final Set<Class<?>> FAILED = new HashSet<>();

    private TileAcceleration() {}

    public static boolean canAccelerate(@Nonnull ServerLevel level, @Nonnull BlockPos pos) {
        BlockEntity tile = level.getBlockEntity(pos);
        return tile != null && !FAILED.contains(tile.getClass())
                && getTicker(level, pos, tile) != null && !isBlacklisted(tile);
    }

    /** Whether the speed of time mustn't change for that block entity. */
    public static boolean isBlacklisted(@Nonnull BlockEntity tile) {
        ResourceLocation id = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(tile.getType());
        String className = tile.getClass().getName();
        for (String filter : CommonConfig.CONFIG.tileAccelerationBlacklist.get()) {
            if (className.startsWith(filter) || id != null && id.toString().startsWith(filter)) return true;
            for (Class<?> type = tile.getClass(); type != null; type = type.getSuperclass()) {
                if (type.getName().equals(filter)) return true;
            }
        }
        return false;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static BlockEntityTicker<BlockEntity> getTicker(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                                            @Nonnull BlockEntity tile) {
        return (BlockEntityTicker<BlockEntity>) level.getBlockState(pos).getTicker(level, tile.getType());
    }

    /**
     * Has the block entity tick several times, or less often if that takes too long.
     *
     * @return false if it failed, and mustn't be accelerated any more
     */
    public static boolean accelerate(@Nonnull ServerLevel level, @Nonnull BlockPos pos, int times, long maxNanos) {
        BlockEntity tile = level.getBlockEntity(pos);
        BlockEntityTicker<BlockEntity> ticker = tile != null ? getTicker(level, pos, tile) : null;
        if (ticker == null) return false;
        long start = System.nanoTime();
        try {
            for (int i = 0; i < times && !tile.isRemoved() && System.nanoTime() - start < maxNanos; i++) {
                ticker.tick(level, pos, level.getBlockState(pos), tile);
            }
            return true;
        } catch (RuntimeException exc) {
            FAILED.add(tile.getClass());
            AstralSorcery.log.warn("Couldn't accelerate {}. Consider adding it to the blacklist.",
                    tile.getClass().getName(), exc);
            return false;
        }
    }
}
