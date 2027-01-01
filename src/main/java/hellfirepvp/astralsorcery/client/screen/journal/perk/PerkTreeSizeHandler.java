package hellfirepvp.astralsorcery.client.screen.journal.perk;

import hellfirepvp.astralsorcery.client.screen.helper.SizeHandler;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.perk.tree.PerkTreePoint;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nullable;

/**
 * {@link SizeHandler} for the perk tree — bounds the layout by all registered perk positions.
 */
@OnlyIn(Dist.CLIENT)
public class PerkTreeSizeHandler extends SizeHandler {

    public PerkTreeSizeHandler() {
        setWidthHeightNodes(10f);
        setSpaceBetweenNodes(10f);
    }

    @Override
    @Nullable
    public float[] buildRequiredRectangle() {
        float leftMost = 0, rightMost = 0, upperMost = 0, lowerMost = 0;
        for (PerkTreePoint<?> point : PerkTree.PERK_TREE.getPerkPoints(LogicalSide.CLIENT)) {
            float x = point.getOffset().x;
            float y = point.getOffset().y;
            if (x < leftMost)  leftMost  = x;
            if (x > rightMost) rightMost = x;
            if (y > lowerMost) lowerMost = y;
            if (y < upperMost) upperMost = y;
        }
        return new float[] { leftMost, rightMost, upperMost, lowerMost };
    }
}
