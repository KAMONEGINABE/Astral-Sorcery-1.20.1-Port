package hellfirepvp.astralsorcery.common.data.research;

import java.util.UUID;
import net.minecraft.Util;

public class PlayerPerkAllocation {
    private static final UUID UNLOCK_UUID = Util.NIL_UUID;
    private final PerkAllocationType type;
    private final UUID lockUUID;

    private PlayerPerkAllocation(PerkAllocationType type, UUID lockUUID) {
        this.type = type;
        this.lockUUID = lockUUID;
    }

    public static PlayerPerkAllocation unlock() {
        return new PlayerPerkAllocation(PerkAllocationType.UNLOCKED, UNLOCK_UUID);
    }

    public static PlayerPerkAllocation granted(UUID lockUUID) {
        return new PlayerPerkAllocation(PerkAllocationType.GRANTED, lockUUID);
    }

    final PerkAllocationType getType() {
        return this.type;
    }

    final UUID getLockUUID() {
        return this.lockUUID;
    }
}
