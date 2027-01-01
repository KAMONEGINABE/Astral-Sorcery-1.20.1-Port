package hellfirepvp.astralsorcery.common.starlight;

import hellfirepvp.astralsorcery.common.starlight.transmission.TransmissionLink;
import net.minecraft.core.BlockPos;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The beams of the starlight network in the dimension of the client, sorted by their source. */
public final class ClientStarlightNetworkCache {

    private static final Map<BlockPos, List<TransmissionLink>> CACHE = new ConcurrentHashMap<>();

    private ClientStarlightNetworkCache() {}

    public static void updateSource(@Nonnull BlockPos source, @Nonnull List<TransmissionLink> links) {
        if (links.isEmpty()) {
            CACHE.remove(source);
        } else {
            CACHE.put(source.immutable(), List.copyOf(links));
        }
    }

    @Nonnull
    public static Map<BlockPos, List<TransmissionLink>> getLinks() {
        return Collections.unmodifiableMap(CACHE);
    }

    /** Called on dimension change or disconnect. */
    public static void clear() {
        CACHE.clear();
    }
}
