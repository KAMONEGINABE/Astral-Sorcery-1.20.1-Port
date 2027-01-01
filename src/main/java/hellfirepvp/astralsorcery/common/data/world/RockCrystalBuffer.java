package hellfirepvp.astralsorcery.common.data.world;

import hellfirepvp.astralsorcery.common.data.world.base.SectionWorldData;
import hellfirepvp.astralsorcery.common.data.world.base.WorldCacheDomain;
import hellfirepvp.astralsorcery.common.data.world.base.WorldSection;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Remembers where rock crystal ores generated, as the resonating wand shows them. */
public class RockCrystalBuffer extends SectionWorldData<RockCrystalBuffer.BufferSection> {

    private static final int CHUNK_SIZE = 16;

    public RockCrystalBuffer(@Nonnull WorldCacheDomain.SaveKey<?> key) {
        super(key, CHUNK_SIZE);
    }

    @Nonnull
    @Override
    protected BufferSection createNewSection(int sectionX, int sectionZ) {
        return new BufferSection(sectionX, sectionZ);
    }

    @Nonnull
    public List<BlockPos> collectPositions(@Nonnull ChunkPos center, int chunkRadius) {
        List<BlockPos> out = new ArrayList<>();
        for (int xx = -chunkRadius; xx <= chunkRadius; xx++) {
            for (int zz = -chunkRadius; zz <= chunkRadius; zz++) {
                BufferSection section = getSection(
                        new ChunkPos(center.x + xx, center.z + zz).getWorldPosition());
                if (section != null) {
                    out.addAll(section.positions);
                }
            }
        }
        return out;
    }

    public void addOre(@Nonnull BlockPos pos) {
        BufferSection section = getOrCreateSection(pos);
        if (section.positions.add(pos.immutable())) {
            markDirty(section);
        }
    }

    public void removeOre(@Nonnull BlockPos pos) {
        BufferSection section = getSection(pos);
        if (section != null && section.positions.remove(pos)) {
            markDirty(section);
        }
    }

    public static class BufferSection extends WorldSection {

        private static final String TAG_POSITIONS = "positions";

        private final Set<BlockPos> positions = new HashSet<>();

        private BufferSection(int sectionX, int sectionZ) {
            super(sectionX, sectionZ);
        }

        @Override
        public void writeToNBT(@Nonnull CompoundTag tag) {
            tag.putLongArray(TAG_POSITIONS, positions.stream().mapToLong(BlockPos::asLong).toArray());
        }

        @Override
        public void readFromNBT(@Nonnull CompoundTag tag) {
            positions.clear();
            for (long pos : tag.getLongArray(TAG_POSITIONS)) {
                positions.add(BlockPos.of(pos));
            }
        }
    }
}
