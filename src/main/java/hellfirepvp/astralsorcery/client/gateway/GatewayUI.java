/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.client.gateway;

import hellfirepvp.astralsorcery.client.constellation.ConstellationGenerator;
import hellfirepvp.astralsorcery.common.auxiliary.gateway.GatewayNode;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * What a player on a gateway sees around them: other gateways of the same dimension as stars in their
 * direction, those of other dimensions wherever there is room.
 */
@OnlyIn(Dist.CLIENT)
public final class GatewayUI {

    public static final double SPHERE_RADIUS = 5.5;
    /** Gateways that are closer than this aren't shown. */
    private static final double MIN_DISTANCE = 16;
    /** In degrees; of gateways that are closer together only the nearest is shown. */
    private static final float MIN_ANGLE = 7F;
    private static final float MIN_ANGLE_OTHER_DIMENSION = 15F;
    /** In degrees; how exactly players have to look at a star to choose it. */
    private static final float FOCUS_ANGLE = 4F;

    private final ResourceKey<Level> dimension;
    private final BlockPos pos;
    private final Vec3 center;
    private final Map<ResourceKey<Level>, Collection<GatewayNode>> source;
    private final List<Entry> entries = new ArrayList<>();
    private final Map<UUID, IConstellation> playerConstellations = new HashMap<>();

    public GatewayUI(@Nonnull Player player, @Nonnull BlockPos pos, @Nonnull Vec3 center) {
        this.dimension = player.level().dimension();
        this.pos = pos;
        this.center = center;
        this.source = ClientGatewayCache.getGateways();

        source.getOrDefault(dimension, List.of()).stream().filter(node -> node.hasAccess(player))
                .sorted(Comparator.comparingDouble(node -> Vec3.atLowerCornerOf(node.pos()).distanceToSqr(center)))
                .forEach(this::addInDirection);
        source.forEach((other, nodes) -> {
            if (!other.equals(dimension)) {
                nodes.stream().filter(node -> node.hasAccess(player)).forEach(node -> addAnywhere(other, node));
            }
        });
    }

    private void addInDirection(@Nonnull GatewayNode node) {
        Vec3 direction = Vec3.atLowerCornerOf(node.pos()).subtract(center);
        if (direction.length() < MIN_DISTANCE) return;
        Vec3 above = new Vec3(direction.x, Math.max(direction.y, 0), direction.z);
        addIfFree(Entry.of(dimension, node, above.normalize().scale(SPHERE_RADIUS)), MIN_ANGLE);
    }

    private void addAnywhere(@Nonnull ResourceKey<Level> inDimension, @Nonnull GatewayNode node) {
        Random rand = new Random(getSeed(-6395079716991528811L, node.pos()));
        for (int tries = 0; tries <= 50; tries++) {
            Vec3 at = Vector3.positiveYRandom(rand).normalize().multiply(SPHERE_RADIUS).toVec3();
            if (addIfFree(Entry.of(inDimension, node, at), MIN_ANGLE_OTHER_DIMENSION)) return;
        }
    }

    private boolean addIfFree(@Nonnull Entry entry, float minAngle) {
        if (entries.stream().anyMatch(other -> other.isNear(entry.yaw, entry.pitch, minAngle))) {
            return false;
        }
        return entries.add(entry);
    }

    static long getSeed(long base, @Nonnull BlockPos pos) {
        return base | (long) pos.getX() << 48 | (long) pos.getY() << 24 | pos.getZ();
    }

    /** Whether this still shows that gateway as it is now. */
    public boolean isFor(@Nonnull Level level, @Nonnull BlockPos gateway) {
        return dimension.equals(level.dimension()) && pos.equals(gateway)
                && source == ClientGatewayCache.getGateways();
    }

    @Nonnull
    public BlockPos getPos() {
        return pos;
    }

    @Nonnull
    public Vec3 getCenter() {
        return center;
    }

    @Nonnull
    public List<Entry> getEntries() {
        return entries;
    }

    /** What is known about the gateway itself. */
    @Nullable
    public GatewayNode getNode() {
        return ClientGatewayCache.getGateway(dimension, pos);
    }

    @Nullable
    public Entry getFocused(float yaw, float pitch) {
        return entries.stream().filter(entry -> entry.isNear(yaw, pitch, FOCUS_ANGLE)).findFirst().orElse(null);
    }

    @Nonnull
    public IConstellation getConstellation(@Nonnull UUID player) {
        return playerConstellations.computeIfAbsent(player, ConstellationGenerator::generateFor);
    }

    /**
     * A gateway that is shown.
     *
     * @param offset its place, from the center
     */
    public record Entry(@Nonnull ResourceKey<Level> dimension, @Nonnull GatewayNode node, @Nonnull Vec3 offset,
                        float yaw, float pitch) {

        @Nonnull
        private static Entry of(@Nonnull ResourceKey<Level> dimension, @Nonnull GatewayNode node,
                                @Nonnull Vec3 offset) {
            return new Entry(dimension, node, offset,
                    (float) Math.toDegrees(Mth.atan2(-offset.x, offset.z)),
                    (float) -Math.toDegrees(Math.asin(Mth.clamp(offset.y / offset.length(), -1, 1))));
        }

        private boolean isNear(float otherYaw, float otherPitch, float angle) {
            return Math.abs(pitch - otherPitch) < angle && Mth.degreesDifferenceAbs(yaw, otherYaw) <= angle;
        }

        public boolean isSameGateway(@Nonnull Entry other) {
            return dimension.equals(other.dimension) && node.pos().equals(other.node.pos());
        }
    }
}
