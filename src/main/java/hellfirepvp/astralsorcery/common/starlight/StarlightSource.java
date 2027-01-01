package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import hellfirepvp.astralsorcery.common.crystal.CrystalAttributes;
import hellfirepvp.astralsorcery.common.crystal.CrystalCalculations;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.tile.BlockEntityCollectorCrystal;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.world.SkyCollectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Objects;

/**
 * A collector crystal as the starlight network knows it. Keeps producing starlight while
 * the chunk of the crystal isn't loaded.
 */
public class StarlightSource {

    /** Crystals closer to each other than this take starlight from each other. */
    private static final double MIN_DISTANCE = 16.0;

    @Nonnull
    private final BlockPos pos;
    @Nullable
    private IWeakConstellation constellation = null;
    @Nullable
    private CrystalAttributes attributes = null;
    private boolean doesSeeSky = false;
    private boolean autoLink = false;
    private boolean enhanced = false;
    private double distanceMultiplier = 1.0;
    @Nullable
    private BlockPos closestSource = null;
    private float skyNoise = -1F;

    public StarlightSource(@Nonnull BlockPos pos) {
        this.pos = pos.immutable();
    }

    @Nonnull
    public BlockPos getPos() {
        return pos;
    }

    @Nullable
    public IWeakConstellation getConstellation() {
        return constellation;
    }

    /** Whether this links itself to altars and crafting tables, like the crystals of shrines do. */
    public boolean isAutoLink() {
        return autoLink;
    }

    /** The closest source that takes starlight from this one. */
    @Nullable
    public BlockPos getClosestSource() {
        return closestSource;
    }

    /** Part of the starlight that other sources nearby leave for this one. */
    public double getDistanceMultiplier() {
        return distanceMultiplier;
    }

    /** @return true if anything changed */
    public boolean update(@Nonnull BlockEntityCollectorCrystal crystal) {
        boolean changed = constellation != crystal.getAttunedConstellation()
                || !Objects.equals(attributes, crystal.getAttributes())
                || doesSeeSky != crystal.doesSeeSky()
                || autoLink == crystal.isPlayerMade()
                || enhanced != crystal.isEnhanced();
        constellation = crystal.getAttunedConstellation();
        attributes = crystal.getAttributes();
        doesSeeSky = crystal.doesSeeSky();
        autoLink = !crystal.isPlayerMade();
        enhanced = crystal.isEnhanced();
        return changed;
    }

    void updateProximity(@Nonnull Collection<StarlightSource> sources) {
        double closest = Double.MAX_VALUE;
        closestSource = null;
        for (StarlightSource other : sources) {
            double distance = pos.distSqr(other.pos);
            if (other != this && distance < closest) {
                closest = distance;
                closestSource = other.pos;
            }
        }
        double distance = Math.sqrt(closest);
        if (distance <= MIN_DISTANCE) {
            distanceMultiplier = distance / MIN_DISTANCE;
        } else {
            distanceMultiplier = 1.0;
            closestSource = null;
        }
    }

    /** Starlight this gives in the current tick. */
    public double produce(@Nonnull ServerLevel level) {
        WorldContext ctx = SkyHandler.getContext(level);
        if (!doesSeeSky || attributes == null || constellation == null || ctx == null) return 0;
        if (skyNoise < 0F) {
            skyNoise = SkyCollectionHelper.getSkyNoiseDistribution(level, pos);
        }
        double time = 0.3 + 0.7 * DayTimeHelper.getCurrentDaytimeDistribution(level);
        return CommonConfig.CONFIG.baseCollectorOutput.get()
                * CrystalCalculations.getCollectorCrystalCollectionRate(attributes, constellation)
                * (enhanced ? 0.6 + 0.5 * time : 0.2 + 0.8 * time)
                * distanceMultiplier
                * (1.0 + 0.3 * skyNoise)
                * (0.4 + 0.6 * ctx.getDistributionHandler().getDistribution(constellation));
    }

    @Nonnull
    CompoundTag writeToNBT() {
        CompoundTag tag = new CompoundTag();
        tag.put("pos", NBTHelper.writeBlockPosToNBT(pos, new CompoundTag()));
        if (constellation != null) {
            tag.putString("constellation", constellation.getRegistryName().toString());
        }
        if (attributes != null) {
            attributes.store(tag);
        }
        tag.putBoolean("doesSeeSky", doesSeeSky);
        tag.putBoolean("autoLink", autoLink);
        tag.putBoolean("enhanced", enhanced);
        return tag;
    }

    @Nonnull
    static StarlightSource readFromNBT(@Nonnull CompoundTag tag) {
        StarlightSource source = new StarlightSource(NBTHelper.readBlockPosFromNBT(tag.getCompound("pos")));
        ResourceLocation key = ResourceLocation.tryParse(tag.getString("constellation"));
        if (key != null && ConstellationRegistry.getConstellation(key) instanceof IWeakConstellation weak) {
            source.constellation = weak;
        }
        source.attributes = CrystalAttributes.getCrystalAttributes(tag);
        source.doesSeeSky = tag.getBoolean("doesSeeSky");
        source.autoLink = tag.getBoolean("autoLink");
        source.enhanced = tag.getBoolean("enhanced");
        return source;
    }
}
