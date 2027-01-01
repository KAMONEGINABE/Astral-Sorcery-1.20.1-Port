/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.constellation;

import hellfirepvp.astralsorcery.common.constellation.BaseConstellation;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.star.StarLocation;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Invents constellations. The same seed always leads to the same one. */
public final class ConstellationGenerator {

    private static final int GRID = 25;
    private static final int MARGIN = 3;
    private static final double MIN_STAR_DISTANCE = 6;

    private ConstellationGenerator() {}

    /** The constellation that stands for a player. */
    @Nonnull
    public static IConstellation generateFor(@Nonnull UUID player) {
        RandomSource rand = RandomSource.create(player.getMostSignificantBits() ^ player.getLeastSignificantBits());
        for (int i = 0; i < rand.nextInt(5); i++) {
            rand.nextLong();
        }
        return generate(RandomSource.create(rand.nextLong()));
    }

    @Nonnull
    private static IConstellation generate(@Nonnull RandomSource rand) {
        int count = rand.nextFloat() > 0.6F ? 6 : 5;

        List<Point> stars = new ArrayList<>();
        while (stars.size() < count) {
            Point star = new Point(rand.nextInt(GRID) + MARGIN, rand.nextInt(GRID) + MARGIN);
            if (stars.stream().noneMatch(other -> other.distance(star) < MIN_STAR_DISTANCE)) {
                stars.add(star);
            }
        }
        List<Point[]> lines = new ArrayList<>();
        for (Point star : List.copyOf(stars)) {
            Point other = findConnection(rand, star, stars, lines);
            if (other == null) {
                stars.remove(star);
            } else {
                lines.add(new Point[] {star, other});
            }
        }

        GeneratedConstellation constellation = new GeneratedConstellation();
        List<StarLocation> locations = stars.stream()
                .map(star -> constellation.addStar(star.x, star.y)).toList();
        for (Point[] line : lines) {
            int from = stars.indexOf(line[0]);
            int to = stars.indexOf(line[1]);
            if (from != -1 && to != -1) {
                constellation.addConnection(locations.get(from), locations.get(to));
            }
        }
        return constellation;
    }

    /** Finds a star so that all lines so far are on the same side of the line to it. */
    @Nullable
    private static Point findConnection(@Nonnull RandomSource rand, @Nonnull Point star, @Nonnull List<Point> stars,
                                        @Nonnull List<Point[]> lines) {
        ObjectArrayList<Point> others = new ObjectArrayList<>(stars);
        others.remove(star);
        Util.shuffle(others, rand);
        return others.stream().filter(other -> lines.stream().noneMatch(line ->
                isBeside(star, other, line[0]) || isBeside(star, other, line[1]))).findFirst().orElse(null);
    }

    private static boolean isBeside(@Nonnull Point from, @Nonnull Point to, @Nonnull Point other) {
        return (to.x - from.x) * (other.y - from.y) - (other.x - from.x) * (to.y - from.y) < 0;
    }

    private static final class GeneratedConstellation extends BaseConstellation {

        @Override
        public int getSortingId() {
            return 0;
        }

        @Nonnull
        @Override
        public String getSimpleName() {
            return "";
        }

        @Nonnull
        @Override
        public String getTranslationKey() {
            return getSimpleName();
        }

        @Nonnull
        @Override
        public List<Ingredient> getConstellationSignatureItems() {
            return List.of();
        }

        @Nonnull
        @Override
        public IConstellation addSignatureItem(@Nonnull Supplier<Ingredient> ingredient) {
            return this;
        }

        @Nonnull
        @Override
        public Color getConstellationColor() {
            return ColorsAS.CONSTELLATION_TYPE_WEAK;
        }

        @Override
        public boolean canDiscover(@Nullable Player player, @Nonnull PlayerProgress progress) {
            return true;
        }

        @Override
        public int compareTo(@Nonnull IConstellation other) {
            return 0;
        }

        @Override
        public boolean equals(Object other) {
            return this == other;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }
    }
}
