package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.Random;

/** An altar effect that shows the color of the constellation which the recipe needs. */
@OnlyIn(Dist.CLIENT)
public interface IFocusEffect {

    /** Returns white or, for every fourth particle, the color of the constellation. */
    @Nonnull
    default Color getFocusColor(@Nonnull ActiveSimpleAltarRecipe craft, @Nonnull Random random) {
        ResourceLocation focus = craft.getRecipe().getFocusConstellation();
        IConstellation constellation = focus == null ? null : ConstellationRegistry.getConstellation(focus);
        if (constellation == null || random.nextInt(4) != 0) {
            return Color.WHITE;
        }
        Color color = constellation.getConstellationColor();
        return random.nextInt(3) == 0 ? color.brighter() : color;
    }
}
