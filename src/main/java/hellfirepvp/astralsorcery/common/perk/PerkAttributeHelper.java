package hellfirepvp.astralsorcery.common.perk;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nonnull;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

public class PerkAttributeHelper {
    private static final Map<UUID, PerkAttributeMap> playerPerkAttributes = new HashMap<UUID, PerkAttributeMap>();
    private static final Map<UUID, PerkAttributeMap> playerPerkAttributesClient = new HashMap<UUID, PerkAttributeMap>();

    private PerkAttributeHelper() {
    }

    @Nonnull
    public static PerkAttributeMap getOrCreateMap(Player player, LogicalSide dist) {
        if (dist.isClient()) {
            return playerPerkAttributesClient.computeIfAbsent(player.getUUID(), uuid -> new PerkAttributeMap(dist));
        }
        return playerPerkAttributes.computeIfAbsent(player.getUUID(), uuid -> new PerkAttributeMap(dist));
    }

    public static PerkAttributeMap getMockInstance(LogicalSide side) {
        return new PerkAttributeMap(side);
    }

    @OnlyIn(Dist.CLIENT)
    public static void clearClient() {
        playerPerkAttributesClient.clear();
    }

    public static void clearServer() {
        playerPerkAttributes.clear();
    }
}
