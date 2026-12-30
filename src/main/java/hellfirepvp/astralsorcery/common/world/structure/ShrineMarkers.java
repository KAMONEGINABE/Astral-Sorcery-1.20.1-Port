package hellfirepvp.astralsorcery.common.world.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import javax.annotation.Nonnull;

/**
 * Handles DATA-mode structure block markers of the shrine templates.
 *
 * <p>{@link SinglePoolElement} always strips structure blocks while placing a
 * template, so the markers never exist in the world. They have to be read from
 * the template itself, using the position and rotation of the placed piece.</p>
 */
final class ShrineMarkers {

    /** Chance for a {@code random_top_block} marker to be covered by terrain. */
    private static final float TOP_BLOCK_CHANCE = 0.7F;

    private ShrineMarkers() {}

    /**
     * Processes all markers inside {@code boundingBox}. Called once per generated
     * chunk, so markers outside the box are left for the chunk that contains them.
     */
    static void processMarkers(@Nonnull WorldGenLevel world,
                               @Nonnull BoundingBox boundingBox,
                               @Nonnull RandomSource random,
                               @Nonnull PiecesContainer pieces) {
        StructureTemplateManager templates = world.getLevel().getStructureManager();
        for (StructurePiece piece : pieces.pieces()) {
            if (!(piece instanceof PoolElementStructurePiece poolPiece)
                    || !(poolPiece.getElement() instanceof SinglePoolElement element)) {
                continue;
            }
            for (StructureTemplate.StructureBlockInfo marker : element.getDataMarkers(
                    templates, poolPiece.getPosition(), poolPiece.getRotation(), true)) {
                if (marker.nbt() != null && boundingBox.isInside(marker.pos())) {
                    handleMarker(world, marker.pos(), marker.nbt().getString("metadata"), random);
                }
            }
        }
    }

    private static void handleMarker(@Nonnull WorldGenLevel world, @Nonnull BlockPos pos,
                                     @Nonnull String marker, @Nonnull RandomSource random) {
        switch (marker) {
            case "crystal" -> AncientShrineStructure.placeCrystal(world, pos, random);
            case "shrine_chest" -> AncientShrineStructure.placeChest(world, pos, random, false);
            case "brick_shrine_chest" -> AncientShrineStructure.placeChest(world, pos, random, true);
            case "random_top_block" -> placeTopBlock(world, pos, random);
            default -> {}
        }
    }

    private static void placeTopBlock(@Nonnull WorldGenLevel world, @Nonnull BlockPos pos,
                                      @Nonnull RandomSource random) {
        if (random.nextFloat() >= TOP_BLOCK_CHANCE) {
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (world.getBlockState(pos).canBeReplaced()) {
            world.setBlock(pos, getSurfaceBlock(world.getBiome(pos)), Block.UPDATE_CLIENTS);
        }
    }

    @Nonnull
    private static BlockState getSurfaceBlock(@Nonnull Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_BADLANDS)) {
            return Blocks.RED_SAND.defaultBlockState();
        }
        if (biome.is(Biomes.DESERT)) {
            return Blocks.SAND.defaultBlockState();
        }
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }
}
