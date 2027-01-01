package hellfirepvp.astralsorcery.common.perk;

import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import java.awt.Color;

public enum AllocationStatus {
    UNALLOCATED,
    ALLOCATED,
    GRANTED,
    UNLOCKABLE;

    public boolean isAllocated() {
        return this == ALLOCATED || this == GRANTED;
    }

    public Color getPerkConnectionColor() {
        if (isAllocated()) {
            return ColorsAS.PERK_CONNECTION_ALLOCATED;
        }
        return this == UNLOCKABLE ? ColorsAS.PERK_CONNECTION_UNLOCKABLE : ColorsAS.PERK_CONNECTION_UNALLOCATED;
    }

    public Color getPerkColor() {
        if (isAllocated()) {
            return ColorsAS.PERK_ALLOCATED;
        }
        return this == UNLOCKABLE ? ColorsAS.PERK_UNLOCKABLE : ColorsAS.PERK_UNALLOCATED;
    }
}
