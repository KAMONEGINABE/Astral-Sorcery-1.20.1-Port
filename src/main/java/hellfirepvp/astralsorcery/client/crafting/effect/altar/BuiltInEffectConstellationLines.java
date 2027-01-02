package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Sparkles on the lines from the altar to the tops of its pillars. */
@OnlyIn(Dist.CLIENT)
public class BuiltInEffectConstellationLines extends AltarRecipeEffect {

    @Nonnull
    private static Color mixColors(@Nonnull Color from, @Nonnull Color to, float part) {
        float[] first = Color.RGBtoHSB(from.getRed(), from.getGreen(), from.getBlue(), null);
        float[] second = Color.RGBtoHSB(to.getRed(), to.getGreen(), to.getBlue(), null);
        return Color.getHSBColor(Mth.lerp(part, first[0], second[0]), Mth.lerp(part, first[1], second[1]),
                Mth.lerp(part, first[2], second[2]));
    }

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        if (state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        for (int i = 0; i < 4; i++) {
            Vec3 pillar = randomPillarOffset(altar.getAltarType()).add(0, pillarHeight(altar.getAltarType()), 0);
            particle(altarCenter(altar).add(pillar.scale(RAND.nextFloat())),
                    mixColors(ColorsAS.CONSTELLATION_TYPE_MAJOR, ColorsAS.CONSTELLATION_TYPE_MINOR, RAND.nextFloat()),
                    0.2F + RAND.nextFloat() * 0.2F);
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
