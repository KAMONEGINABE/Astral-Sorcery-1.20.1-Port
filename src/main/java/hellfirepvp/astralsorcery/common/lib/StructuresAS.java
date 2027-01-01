/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.lib;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.block.marble.BlockPillar;
import hellfirepvp.astralsorcery.common.block.marble.BlockPillar.PillarType;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.lib.structure.MatchableState;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.lib.structure.SimpleMatchableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.Lazy;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

/**
 * The multiblock structures, around the block that needs them.
 *
 * <p>Each layer is drawn from north to south, with the needed block in its middle:
 * <pre>
 *   B marble bricks    M raw marble         R runed marble      v pillar, lower end
 *   A marble arch      S raw sooty marble   L liquid starlight  | pillar
 *   C chiseled marble  E engraved marble    W water             ^ pillar, upper end
 *   {@literal @} the block itself   o must be empty      (space) anything
 * </pre></p>
 */
public final class StructuresAS {

    private StructuresAS() {}

    private static final Supplier<PatternBlockArray> ALTAR_ATTUNEMENT = pattern("altar_attunement",
            () -> altar(BlockAltar.AltarType.ATTUNEMENT),
            corners(2, 3, 'C'),
            corners(1, 3, '^'),
            corners(0, 3, 'v'),
            layer(-1,
                    " AAAAAAA ",
                    "ACBBBBBCA",
                    "ABSSBSSBA",
                    "ABSSSSSBA",
                    "ABBSSSBBA",
                    "ABSSSSSBA",
                    "ABSSBSSBA",
                    "ACBBBBBCA",
                    " AAAAAAA "));

    private static final Supplier<PatternBlockArray> ALTAR_CONSTELLATION = pattern("altar_constellation",
            () -> altar(BlockAltar.AltarType.CONSTELLATION),
            corners(3, 4, 'C'),
            corners(2, 4, '^'),
            corners(1, 4, 'v'),
            corners(0, 4, 'R'),
            layer(-1,
                    "BBB     BBB",
                    "BMMBBBBBMMB",
                    "BMSSSSSSSMB",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    "BMSSSSSSSMB",
                    "BMMBBBBBMMB",
                    "BBB     BBB"));

    private static final Supplier<PatternBlockArray> ALTAR_RADIANCE = pattern("altar_trait",
            () -> altar(BlockAltar.AltarType.RADIANCE),
            layer(4, "BBB BBB", "B     B", "B     B", "       ", "B     B", "B     B", "BBB BBB"),
            layer(3,
                    "CB     BC",
                    "B       B",
                    "         ",
                    "         ",
                    "         ",
                    "         ",
                    "         ",
                    "B       B",
                    "CB     BC"),
            corners(2, 4, '^'),
            corners(1, 4, 'v'),
            corners(0, 4, 'R'),
            layer(-1,
                    "BBB     BBB",
                    "BMMBBBBBMMB",
                    "BMSSSSSSSMB",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    " BSSSSSSSB ",
                    "BMSSSSSSSMB",
                    "BMMBBBBBMMB",
                    "BBB     BBB"));

    private static final Supplier<PatternBlockArray> INFUSER = pattern("infuser",
            () -> BlocksAS.INFUSER.get().defaultBlockState(),
            corners(1, 2, 'C'),
            corners(0, 2, '|'),
            layer(-1, "  RRR  ", " C   C ", "R RRR R", "R RWR R", "R RRR R", " C   C ", "  RRR  "),
            layer(-2, "MMMMM", "M   M", "M   M", "M   M", "MMMMM"));

    private static final Supplier<PatternBlockArray> RITUAL_PEDESTAL = pattern("ritual_pedestal",
            () -> BlocksAS.RITUAL_PEDESTAL.get().defaultBlockState(),
            layer(2, "  ooo  ", " ooooo ", "ooooooo", "ooooooo", "ooooooo", " ooooo ", "  ooo  "),
            layer(1, "  ooo  ", " ooooo ", "ooooooo", "ooooooo", "ooooooo", " ooooo ", "  ooo  "),
            layer(0, "  ooo  ", " ooooo ", "ooooooo", "ooo@ooo", "ooooooo", " ooooo ", "  ooo  "),
            layer(-1,
                    "   AAA   ",
                    "  ABBBA  ",
                    " ABMBMBA ",
                    "ABMMBMMBA",
                    "ABBBCBBBA",
                    "ABMMBMMBA",
                    " ABMBMBA ",
                    "  ABBBA  ",
                    "   AAA   "));

    private static final Supplier<PatternBlockArray> ATTUNEMENT_ALTAR = pattern("attunement_altar",
            () -> BlocksAS.ATTUNEMENT_ALTAR.get().defaultBlockState(),
            corners(4, 8, 'C'),
            corners(3, 8, '^'),
            corners(2, 8, '|'),
            corners(1, 8, 'v'),
            corners(0, 8, 'R'),
            layer(-1,
                    "AAA             AAA",
                    "A AAAAAAAAAAAAAAA A",
                    "AASSSSSSSSSSSSSSSAA",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    " ASSSSSSSSSSSSSSSA ",
                    "AASSSSSSSSSSSSSSSAA",
                    "A AAAAAAAAAAAAAAA A",
                    "AAA             AAA"));

    private static final Supplier<PatternBlockArray> SPECTRAL_RELAY = pattern("spectral_relay",
            () -> BlocksAS.SPECTRAL_RELAY.get().defaultBlockState(),
            layer(-1, "CAC", "ASA", "CAC"));

    private static final Supplier<PatternBlockArray> ENHANCED_COLLECTOR_CRYSTAL = pattern("enhanced_collector_crystal",
            () -> BlocksAS.CELESTIAL_COLLECTOR_CRYSTAL.get().defaultBlockState(),
            layer(1, "ooo", "ooo", "ooo"),
            layer(0, "ooo", "o@o", "ooo"),
            layer(-1, "ooo", "ooo", "ooo"),
            layer(-2, "C"),
            layer(-3, "E   E", "     ", "  |  ", "     ", "E   E"),
            layer(-4, "CRRRC", "RLLLR", "RLELR", "RLLLR", "CRRRC"),
            layer(-5, "MMM", "MMM", "MMM"));

    private static final Supplier<PatternBlockArray> GATEWAY = pattern("celestial_gateway",
            () -> BlocksAS.GATEWAY.get().defaultBlockState(),
            corners(0, 3, 'E'),
            layer(-1, "RAAAAAR", "ASSSSSA", "ASSSSSA", "ASSSSSA", "ASSSSSA", "ASSSSSA", "RAAAAAR"));

    private static final Supplier<PatternBlockArray> FOUNTAIN = pattern("fountain",
            () -> BlocksAS.FOUNTAIN.get().defaultBlockState(),
            layer(3, " ooooo ", "ooooooo", "ooooooo", "ooooooo", "ooooooo", "ooooooo", " ooooo "),
            layer(2,
                    "    ^    ",
                    "  ooooo  ",
                    " ooooooo ",
                    " ooooooo ",
                    "^ooooooo^",
                    " ooooooo ",
                    " ooooooo ",
                    "  ooooo  ",
                    "    ^    "),
            layer(1,
                    "    v    ",
                    "  ooooo  ",
                    " ooooooo ",
                    " ooooooo ",
                    "vooo ooov",
                    " ooooooo ",
                    " ooooooo ",
                    "  ooooo  ",
                    "    v    "),
            layer(0,
                    "  RRSRR  ",
                    " RoooooR ",
                    "RoooooooR",
                    "RoooooooR",
                    "Sooo@oooS",
                    "RoooooooR",
                    "RoooooooR",
                    " RoooooR ",
                    "  RRSRR  "),
            layer(-1,
                    "    ^    ",
                    "  ooooo  ",
                    " ooooooo ",
                    " ooooooo ",
                    "^ooo ooo^",
                    " ooooooo ",
                    " ooooooo ",
                    "  ooooo  ",
                    "    ^    "),
            layer(-2,
                    "    v    ",
                    "  ooooo  ",
                    " ooooooo ",
                    " ooooooo ",
                    "vooooooov",
                    " ooooooo ",
                    " ooooooo ",
                    "  ooooo  ",
                    "    v    "),
            layer(-3, " ooooo ", "ooooooo", "ooooooo", "ooooooo", "ooooooo", "ooooooo", " ooooo "),
            layer(-4, " ooooo ", "ooooooo", "ooooooo", "ooooooo", "ooooooo", "ooooooo", " ooooo "),
            layer(-5, " ooooo ", "ooooooo", "ooooooo", "ooooooo", "ooooooo", "ooooooo", " ooooo "),
            layer(-6, " ooooo ", "ooooooo", "ooooooo", "ooooooo", "ooooooo", "ooooooo", " ooooo "));

    public static PatternBlockArray getAltarAttunement() {
        return ALTAR_ATTUNEMENT.get();
    }

    public static PatternBlockArray getAltarConstellation() {
        return ALTAR_CONSTELLATION.get();
    }

    public static PatternBlockArray getAltarRadiance() {
        return ALTAR_RADIANCE.get();
    }

    public static PatternBlockArray getInfuser() {
        return INFUSER.get();
    }

    public static PatternBlockArray getRitualPedestal() {
        return RITUAL_PEDESTAL.get();
    }

    public static PatternBlockArray getAttunementAltar() {
        return ATTUNEMENT_ALTAR.get();
    }

    public static PatternBlockArray getSpectralRelay() {
        return SPECTRAL_RELAY.get();
    }

    public static PatternBlockArray getEnhancedCollectorCrystal() {
        return ENHANCED_COLLECTOR_CRYSTAL.get();
    }

    public static PatternBlockArray getGateway() {
        return GATEWAY.get();
    }

    public static PatternBlockArray getFountain() {
        return FOUNTAIN.get();
    }

    /**
     * Patterns are built when they are first needed, as there are no blocks yet when this class loads.
     *
     * @param center the block that needs the structure
     */
    private static Supplier<PatternBlockArray> pattern(String name, Supplier<BlockState> center, Layer... layers) {
        return Lazy.of(() -> {
            PatternBlockArray pattern = new PatternBlockArray(AstralSorcery.key("pattern_" + name));
            pattern.addBlock(blockOf(center.get()), 0, 0, 0);
            for (Layer layer : layers) {
                layer.addTo(pattern);
            }
            return pattern;
        });
    }

    private static BlockState altar(BlockAltar.AltarType type) {
        return BlocksAS.ALTAR.get().defaultBlockState().setValue(BlockAltar.ALTAR_TYPE, type);
    }

    private static Layer layer(int y, String... rows) {
        return pattern -> {
            int radius = rows.length / 2;
            for (int z = 0; z < rows.length; z++) {
                for (int x = 0; x < rows[z].length(); x++) {
                    add(pattern, rows[z].charAt(x), x - radius, y, z - radius);
                }
            }
        };
    }

    private static Layer corners(int y, int radius, char block) {
        return pattern -> {
            for (int x : new int[] {-radius, radius}) {
                for (int z : new int[] {-radius, radius}) {
                    add(pattern, block, x, y, z);
                }
            }
        };
    }

    private static void add(PatternBlockArray pattern, char symbol, int x, int y, int z) {
        switch (symbol) {
            case ' ', '@' -> { }
            case 'o' -> pattern.addBlock(MatchableState.REQUIRES_AIR, x, y, z);
            case 'v' -> pattern.addBlock(pillar(PillarType.BOTTOM), x, y, z);
            case '|' -> pattern.addBlock(pillar(PillarType.MIDDLE), x, y, z);
            case '^' -> pattern.addBlock(pillar(PillarType.TOP), x, y, z);
            default -> pattern.addBlock(exactState(symbol), x, y, z);
        }
    }

    private static BlockState exactState(char symbol) {
        return (switch (symbol) {
            case 'B' -> BlocksAS.MARBLE_BRICKS.get();
            case 'M' -> BlocksAS.MARBLE_RAW.get();
            case 'R' -> BlocksAS.MARBLE_RUNED.get();
            case 'A' -> BlocksAS.MARBLE_ARCH.get();
            case 'C' -> BlocksAS.MARBLE_CHISELED.get();
            case 'E' -> BlocksAS.MARBLE_ENGRAVED.get();
            case 'S' -> BlocksAS.BLACK_MARBLE_RAW.get();
            case 'L' -> BlocksAS.FLUID_LIQUID_STARLIGHT.get();
            case 'W' -> Blocks.WATER;
            default -> throw new IllegalArgumentException("Unknown block in structure: " + symbol);
        }).defaultBlockState();
    }

    /** Pillars find their shape on their own, so any is fine. */
    private static MatchableState pillar(PillarType shape) {
        return blockOf(BlocksAS.MARBLE_PILLAR.get().defaultBlockState().setValue(BlockPillar.PILLAR_TYPE, shape));
    }

    private static MatchableState blockOf(BlockState display) {
        return new SimpleMatchableBlock(display.getBlock()) {
            @Nonnull
            @Override
            public BlockState getDescriptiveState(long tick) {
                return display;
            }
        };
    }

    private interface Layer {

        void addTo(PatternBlockArray pattern);
    }
}
