package hellfirepvp.astralsorcery.common.constellation.effect;

import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.util.tile.TileUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeConfigSpec;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Random;

/**
 * What a ritual does in the world. Every ritual pedestal has its own instance, which remembers
 * for example the plants around it.
 */
public abstract class ConstellationEffect {

    protected static final Random RAND = new Random();
    private static final double PING_RANGE = 32;

    private final IWeakConstellation constellation;
    private boolean needsLoadedChunk = false;

    protected ConstellationEffect(@Nonnull IWeakConstellation constellation) {
        this.constellation = constellation;
    }

    protected void setChunkNeedsToBeLoaded() {
        this.needsLoadedChunk = true;
    }

    public boolean needsChunkToBeLoaded() {
        return needsLoadedChunk;
    }

    @Nonnull
    public IWeakConstellation getConstellation() {
        return constellation;
    }

    /**
     * Runs several times per tick or only every few ticks, depending on how much starlight there is.
     *
     * @param pos        center of the ritual: the pedestal, or the ritual anchor it is linked to
     * @param properties range and strength
     */
    public abstract void playEffect(@Nonnull ServerLevel level, @Nonnull BlockPos pos,
                                    @Nonnull ConstellationEffectProperties properties);

    @Nonnull
    public abstract Config getConfig();

    @Nonnull
    public ConstellationEffectProperties createProperties(int mirrors) {
        return new ConstellationEffectProperties(
                getConfig().range.get() + mirrors * getConfig().rangePerLens.get());
    }

    /** The pedestal of a ritual that takes place at the given position. */
    @Nullable
    protected static BlockEntityRitualPedestal getPedestal(@Nonnull Level level, @Nonnull BlockPos pos) {
        BlockPos pedestal = pos;
        if (TileUtils.getTileAt(level, pos, BlockEntity.class, false) instanceof BlockEntityRitualLink link
                && link.getLinkedTo() != null) {
            pedestal = link.getLinkedTo().subtract(BlockEntityRitualPedestal.RITUAL_ANCHOR_OFFSET);
        }
        return TileUtils.getTileAt(level, pedestal, BlockEntityRitualPedestal.class, false);
    }

    /** Box around the center of the ritual that reaches as far as the ritual does. */
    @Nonnull
    protected static AABB getArea(@Nonnull BlockPos pos, @Nonnull ConstellationEffectProperties properties) {
        return new AABB(pos).inflate(properties.getSize());
    }

    /** Shows players that the ritual looked at this position. */
    protected void sendConstellationPing(@Nonnull ServerLevel level, @Nonnull BlockPos at) {
        PacketChannel.sendToNearby(new PktPlayEffect(PktPlayEffect.EffectType.CONSTELLATION_PING, at,
                constellation.getConstellationColor().brighter().getRGB()), level, at, PING_RANGE);
    }

    public void readFromNBT(@Nonnull CompoundTag tag) {}

    public void writeToNBT(@Nonnull CompoundTag tag) {}

    /** Settings that all rituals have. */
    public static class Config {

        private final String name;
        private final double defaultRange;
        private final double defaultRangePerLens;

        public ForgeConfigSpec.BooleanValue enabled;
        public ForgeConfigSpec.DoubleValue range;
        public ForgeConfigSpec.DoubleValue rangePerLens;

        public Config(@Nonnull String name, double defaultRange, double defaultRangePerLens) {
            this.name = name;
            this.defaultRange = defaultRange;
            this.defaultRangePerLens = defaultRangePerLens;
        }

        public final void build(@Nonnull ForgeConfigSpec.Builder builder) {
            builder.push(name);
            createEntries(builder);
            builder.pop();
        }

        protected void createEntries(@Nonnull ForgeConfigSpec.Builder builder) {
            enabled = builder.comment("Set this to false to disable this ritual effect")
                    .define("enabled", true);
            range = builder.comment("Radius (in blocks) in which the ritual does its effects")
                    .defineInRange("range", defaultRange, 1.0, 512.0);
            rangePerLens = builder.comment("Increase of the radius for each active lens that enhances the ritual")
                    .defineInRange("rangePerLens", defaultRangePerLens, 0.0, 128.0);
        }
    }
}
