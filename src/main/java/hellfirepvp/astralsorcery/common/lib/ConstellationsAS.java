/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.lib;

import hellfirepvp.astralsorcery.common.base.MoonPhase;
import hellfirepvp.astralsorcery.common.constellation.Constellation;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.SkyHandler;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectProperties;
import hellfirepvp.astralsorcery.common.constellation.star.StarLocation;
import hellfirepvp.astralsorcery.common.constellation.world.WorldContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;

import javax.annotation.Nonnull;

/**
 * The 16 constellations with the shapes, appearances and signature items of Astral Sorcery 1.16.5.
 *
 * <p>Registration order matters: it decides the sorting id and with it the sky of a world seed.</p>
 */
public final class ConstellationsAS {

    public static Constellation.Major DISCIDIA;
    public static Constellation.Major ARMARA;
    public static Constellation.Major VICIO;
    public static Constellation.Major AEVITAS;
    public static Constellation.Major EVORSIO;

    public static Constellation.Weak LUCERNA;
    public static Constellation.Weak MINERALIS;
    public static Constellation.Weak HOROLOGIUM;
    public static Constellation.Weak OCTANS;
    public static Constellation.Weak BOOTES;
    public static Constellation.Weak FORNAX;
    public static Constellation.Weak PELOTRIO;

    public static Constellation.Minor GELU;
    public static Constellation.Minor ULTERIA;
    public static Constellation.Minor ALCARA;
    public static Constellation.Minor VORUX;

    private ConstellationsAS() {}

    /** Creates and registers all constellations. Called once during common setup. */
    public static void init() {
        buildConstellations();
        registerSignatureItems();
    }

    private static void buildConstellations() {
        DISCIDIA = new Constellation.Major("discidia", ColorsAS.CONSTELLATION_DISCIDIA);
        shape(DISCIDIA, new int[][] {{9, 25}, {6, 18}, {13, 16}, {15, 9}, {22, 8}, {27, 2}},
                new int[][] {{0, 1}, {1, 2}, {0, 2}, {2, 3}, {2, 4}, {3, 4}, {4, 5}});

        ARMARA = new Constellation.Major("armara", ColorsAS.CONSTELLATION_ARMARA);
        shape(ARMARA, new int[][] {{26, 26}, {24, 15}, {16, 22}, {20, 5}, {15, 4}, {8, 12}, {5, 18}},
                new int[][] {{0, 1}, {1, 2}, {0, 2}, {1, 3}, {3, 4}, {4, 5}, {2, 5}, {5, 6}});

        VICIO = new Constellation.Major("vicio", ColorsAS.CONSTELLATION_VICIO);
        shape(VICIO, new int[][] {{13, 11}, {26, 10}, {23, 4}, {4, 6}, {5, 20}, {12, 25}},
                new int[][] {{0, 1}, {1, 2}, {0, 2}, {0, 3}, {3, 4}, {4, 5}, {5, 0}});

        AEVITAS = new Constellation.Major("aevitas", ColorsAS.CONSTELLATION_AEVITAS);
        shape(AEVITAS, new int[][] {{13, 4}, {15, 18}, {10, 27}, {27, 24}, {24, 19}, {25, 10}, {3, 6}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 0}, {0, 6}});

        EVORSIO = new Constellation.Major("evorsio", ColorsAS.CONSTELLATION_EVORSIO);
        shape(EVORSIO, new int[][] {{27, 17}, {19, 23}, {25, 27}, {22, 12}, {13, 3}, {16, 11}, {6, 5}},
                new int[][] {{0, 1}, {0, 2}, {0, 3}, {3, 4}, {3, 5}, {5, 6}});

        LUCERNA = new Constellation.Weak("lucerna", ColorsAS.CONSTELLATION_LUCERNA);
        shape(LUCERNA, new int[][] {{19, 4}, {25, 14}, {22, 22}, {15, 25}, {8, 23}, {4, 12}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}});

        MINERALIS = new Constellation.Weak("mineralis", ColorsAS.CONSTELLATION_MINERALIS);
        shape(MINERALIS, new int[][] {{17, 2}, {19, 10}, {13, 7}, {15, 15}, {22, 19}, {11, 25}, {18, 28}},
                new int[][] {{0, 1}, {0, 2}, {3, 1}, {3, 2}, {3, 4}, {3, 5}, {6, 4}, {6, 5}});

        HOROLOGIUM = new Constellation.WeakSpecial("horologium", ColorsAS.CONSTELLATION_HOROLOGIUM) {
            /** Only shows up on the day of a solar eclipse. */
            @Override
            public boolean doesShowUp(@Nonnull Level level, long day) {
                WorldContext ctx = SkyHandler.getContext(level);
                return ctx != null && ctx.getCelestialEventHandler().getSolarEclipse().isActiveDay();
            }

            @Override
            public float getDistribution(@Nonnull Level level, long day, boolean showingUp) {
                return showingUp ? 1F : 0.25F;
            }
        };
        shape(HOROLOGIUM, new int[][] {{28, 6}, {22, 10}, {16, 6}, {10, 4}, {6, 8}, {3, 27}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}});

        OCTANS = new Constellation.Weak("octans", ColorsAS.CONSTELLATION_OCTANS);
        shape(OCTANS, new int[][] {{25, 25}, {17, 5}, {11, 10}, {4, 6}},
                new int[][] {{0, 1}, {0, 2}, {1, 2}, {2, 3}});

        BOOTES = new Constellation.Weak("bootes", ColorsAS.CONSTELLATION_BOOTES);
        shape(BOOTES, new int[][] {{9, 22}, {3, 14}, {22, 27}, {16, 5}, {26, 3}, {24, 11}},
                new int[][] {{0, 1}, {0, 2}, {0, 3}, {0, 5}, {3, 4}, {4, 5}});

        FORNAX = new Constellation.Weak("fornax", ColorsAS.CONSTELLATION_FORNAX);
        shape(FORNAX, new int[][] {{18, 29}, {28, 18}, {21, 13}, {16, 18}, {19, 6}, {13, 2}, {9, 21}, {2, 17}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {2, 4}, {4, 5}, {3, 6}, {6, 7}});

        PELOTRIO = new Constellation.WeakSpecial("pelotrio", ColorsAS.CONSTELLATION_PELOTRIO) {
            /** Only shows up at new and full moon. */
            @Override
            public boolean doesShowUp(@Nonnull Level level, long day) {
                MoonPhase phase = MoonPhase.fromWorld(level);
                return phase == MoonPhase.NEW || phase == MoonPhase.FULL;
            }

            @Override
            public float getDistribution(@Nonnull Level level, long day, boolean showingUp) {
                if (showingUp) {
                    return 1F;
                }
                MoonPhase phase = MoonPhase.fromWorld(level);
                return phase == MoonPhase.WANING_1_2 || phase == MoonPhase.WAXING_1_2 ? 0.3F : 0.65F;
            }
        };
        shape(PELOTRIO, new int[][] {{17, 24}, {27, 25}, {22, 8}, {14, 14}, {8, 29}, {3, 8}, {9, 10}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {0, 4}, {4, 5}, {5, 6}, {6, 3}});

        GELU = new Constellation.Minor("gelu", ColorsAS.CONSTELLATION_GELU,
                MoonPhase.NEW, MoonPhase.WAXING_1_4, MoonPhase.WAXING_1_2) {
            @Override
            public void affectConstellationEffect(@Nonnull ConstellationEffectProperties properties) {
                properties.multiplyPotency(1.4F);
                properties.multiplySize(2);
            }
        };
        shape(GELU, new int[][] {{21, 28}, {27, 13}, {29, 4}, {12, 14}, {3, 12}, {9, 21}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 0}});

        ULTERIA = new Constellation.Minor("ulteria", ColorsAS.CONSTELLATION_ULTERIA,
                MoonPhase.WANING_1_2, MoonPhase.WANING_3_4, MoonPhase.NEW) {
            @Override
            public void affectConstellationEffect(@Nonnull ConstellationEffectProperties properties) {
                properties.multiplyEffectAmplifier(2F);
                properties.multiplyPotency(0.5F);
                properties.multiplySize(0.5);
            }
        };
        shape(ULTERIA, new int[][] {{4, 28}, {7, 22}, {9, 14}, {21, 15}, {15, 8}, {24, 3}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {2, 4}, {3, 4}, {4, 5}});

        ALCARA = new Constellation.Minor("alcara", ColorsAS.CONSTELLATION_ALCARA,
                MoonPhase.WANING_1_2, MoonPhase.WAXING_1_2) {
            @Override
            public void affectConstellationEffect(@Nonnull ConstellationEffectProperties properties) {
                properties.setCorrupted(true);
                properties.multiplySize(1.2);
            }
        };
        shape(ALCARA, new int[][] {{24, 27}, {17, 16}, {12, 9}, {23, 9}, {21, 2}, {10, 21}, {3, 20}},
                new int[][] {{0, 1}, {1, 2}, {1, 3}, {3, 4}, {4, 2}, {1, 5}, {5, 6}, {6, 2}});

        VORUX = new Constellation.Minor("vorux", ColorsAS.CONSTELLATION_VORUX,
                MoonPhase.FULL, MoonPhase.WAXING_3_4, MoonPhase.WANING_3_4) {
            @Override
            public void affectConstellationEffect(@Nonnull ConstellationEffectProperties properties) {
                properties.multiplyEffectAmplifier(0.8F);
                properties.multiplyPotency(5F);
                properties.multiplySize(1.2);
            }
        };
        shape(VORUX, new int[][] {{7, 29}, {15, 12}, {23, 7}, {28, 14}, {3, 6}},
                new int[][] {{0, 1}, {1, 2}, {2, 3}, {1, 4}});
    }

    /** Adds stars and the connections between them (indices into the stars), then registers the constellation. */
    private static void shape(@Nonnull Constellation constellation, @Nonnull int[][] stars,
                              @Nonnull int[][] connections) {
        StarLocation[] locations = new StarLocation[stars.length];
        for (int i = 0; i < stars.length; i++) {
            locations[i] = constellation.addStar(stars[i][0], stars[i][1]);
        }
        for (int[] connection : connections) {
            constellation.addConnection(locations[connection[0]], locations[connection[1]]);
        }
        ConstellationRegistry.addConstellation(constellation);
    }

    private static void registerSignatureItems() {
        DISCIDIA.addSignatureItem(Items.FLINT);
        DISCIDIA.addSignatureItem(Tags.Items.INGOTS_IRON);
        DISCIDIA.addSignatureItem(ItemTags.ARROWS);
        DISCIDIA.addSignatureItem(Tags.Items.DUSTS_REDSTONE);
        ARMARA.addSignatureItem(Tags.Items.INGOTS_IRON);
        ARMARA.addSignatureItem(Tags.Items.LEATHER);
        ARMARA.addSignatureItem(Items.CLAY_BALL);
        ARMARA.addSignatureItem(Tags.Items.DUSTS_GLOWSTONE);
        VICIO.addSignatureItem(Tags.Items.FEATHERS);
        VICIO.addSignatureItem(Items.SUGAR);
        VICIO.addSignatureItem(Items.STRING);
        VICIO.addSignatureItem(ItemTags.FISHES);
        AEVITAS.addSignatureItem(ItemTags.SAPLINGS);
        AEVITAS.addSignatureItem(TagsAS.Items.DUSTS_STARDUST);
        AEVITAS.addSignatureItem(Tags.Items.SEEDS_WHEAT);
        AEVITAS.addSignatureItem(Items.SUGAR_CANE);
        EVORSIO.addSignatureItem(Tags.Items.COBBLESTONE);
        EVORSIO.addSignatureItem(Items.FLINT);
        EVORSIO.addSignatureItem(Tags.Items.GUNPOWDER);
        EVORSIO.addSignatureItem(Items.TNT);
        LUCERNA.addSignatureItem(Tags.Items.DUSTS_GLOWSTONE);
        LUCERNA.addSignatureItem(Items.TORCH);
        LUCERNA.addSignatureItem(Tags.Items.DUSTS_REDSTONE);
        LUCERNA.addSignatureItem(ItemTags.COALS);
        MINERALIS.addSignatureItem(Tags.Items.ORES_IRON);
        MINERALIS.addSignatureItem(Tags.Items.INGOTS_GOLD);
        MINERALIS.addSignatureItem(Tags.Items.INGOTS_IRON);
        MINERALIS.addSignatureItem(Tags.Items.DUSTS_REDSTONE);
        HOROLOGIUM.addSignatureItem(TagsAS.Items.DUSTS_STARDUST);
        HOROLOGIUM.addSignatureItem(Tags.Items.GEMS_DIAMOND);
        HOROLOGIUM.addSignatureItem(Tags.Items.ENDER_PEARLS);
        HOROLOGIUM.addSignatureItem(Items.CLOCK);
        OCTANS.addSignatureItem(ItemTags.FISHES);
        OCTANS.addSignatureItem(Items.FISHING_ROD);
        OCTANS.addSignatureItem(Tags.Items.DYES_BLUE);
        OCTANS.addSignatureItem(Items.CLAY_BALL);
        BOOTES.addSignatureItem(Tags.Items.CROPS_WHEAT);
        BOOTES.addSignatureItem(Tags.Items.BONES);
        BOOTES.addSignatureItem(Items.APPLE);
        BOOTES.addSignatureItem(Tags.Items.LEATHER);
        FORNAX.addSignatureItem(Items.COAL);
        FORNAX.addSignatureItem(Tags.Items.DUSTS_REDSTONE);
        FORNAX.addSignatureItem(Tags.Items.INGOTS_IRON);
        FORNAX.addSignatureItem(Tags.Items.GUNPOWDER);
        PELOTRIO.addSignatureItem(Items.ROTTEN_FLESH);
        PELOTRIO.addSignatureItem(Items.BLAZE_POWDER);
        PELOTRIO.addSignatureItem(Items.APPLE);
        PELOTRIO.addSignatureItem(Tags.Items.EGGS);
        GELU.addSignatureItem(Items.SNOWBALL);
        GELU.addSignatureItem(Items.ICE);
        GELU.addSignatureItem(Tags.Items.GEMS_QUARTZ);
        GELU.addSignatureItem(Tags.Items.FEATHERS);
        ULTERIA.addSignatureItem(TagsAS.Items.INGOTS_STARMETAL);
        ULTERIA.addSignatureItem(Tags.Items.LEATHER);
        ULTERIA.addSignatureItem(Tags.Items.GEMS_DIAMOND);
        ULTERIA.addSignatureItem(Tags.Items.RODS_BLAZE);
        ALCARA.addSignatureItem(Tags.Items.CROPS_NETHER_WART);
        ALCARA.addSignatureItem(Tags.Items.ENDER_PEARLS);
        ALCARA.addSignatureItem(Items.SOUL_SAND);
        ALCARA.addSignatureItem(ItemTags.COALS);
        VORUX.addSignatureItem(Items.BLAZE_POWDER);
        VORUX.addSignatureItem(() -> Ingredient.of(ItemsAS.NOCTURNAL_POWDER.get()));
        VORUX.addSignatureItem(Tags.Items.GUNPOWDER);
        VORUX.addSignatureItem(Items.NETHER_BRICK);
    }
}
