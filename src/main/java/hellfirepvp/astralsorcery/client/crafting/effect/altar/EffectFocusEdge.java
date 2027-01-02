package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;

/** Two lights that run along the edge of the altar structure. */
@OnlyIn(Dist.CLIENT)
public class EffectFocusEdge extends AltarRecipeEffect implements IFocusEffect {

    private void playEdge(@Nonnull ActiveSimpleAltarRecipe craft, @Nonnull Vec3 pos) {
        fadingParticle(pos, getFocusColor(craft, RAND), 0.1F + RAND.nextFloat() * 0.5F).setMaxAge(50);
        if (RAND.nextInt(12) == 0) {
            EffectHelper.lightbeam(pos, pos.add(0, 3F + RAND.nextFloat() * 2F, 0), getFocusColor(craft, RAND),
                    1F, 48);
        }
    }

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        ActiveSimpleAltarRecipe craft = altar.getActiveRecipe();
        if (craft == null || state != ActiveSimpleAltarRecipe.CraftState.ACTIVE) return;

        double reach = pillarReach(altar.getAltarType());
        double length = reach * 2 + 1;
        float done = getClientTick() % 200L / 200F;
        Vec3 corner = Vec3.atLowerCornerOf(altar.getBlockPos()).add(-reach, 0.1, -reach);
        double x = Math.min(1F, done * 2F) * length;
        double z = Math.min(1F, 2F - done * 2F) * length;
        playEdge(craft, corner.add(x, 0, z));
        playEdge(craft, corner.add(length - x, 0, length - z));
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
