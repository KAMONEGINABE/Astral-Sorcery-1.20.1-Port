package hellfirepvp.astralsorcery.common.perk.node.focus;

import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.perk.node.ConstellationPerk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;

public abstract class FocusPerk
extends ConstellationPerk {
    public FocusPerk(ResourceLocation name, IConstellation cst, float x, float y) {
        super(name, cst, x, y);
        setCategory(CATEGORY_FOCUS);
    }

    @Override
    public boolean mayUnlockPerk(PlayerProgress progress, Player player) {
        return super.mayUnlockPerk(progress, player) && !progress.getPerkData().hasPerkEffect(perk -> perk.getCategory().equals(CATEGORY_FOCUS));
    }
}
