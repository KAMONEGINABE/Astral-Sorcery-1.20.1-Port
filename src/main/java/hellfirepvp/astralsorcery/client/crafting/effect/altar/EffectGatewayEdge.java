package hellfirepvp.astralsorcery.client.crafting.effect.altar;

import com.mojang.blaze3d.vertex.PoseStack;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.awt.Color;

/** Particles that rise from the edge of the altar structure. */
@OnlyIn(Dist.CLIENT)
public class EffectGatewayEdge extends AltarRecipeEffect {

    @Override
    public void onTick(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state) {
        double reach = pillarReach(altar.getAltarType());
        double length = reach * 2 + 1;
        Vec3 corner = Vec3.atLowerCornerOf(altar.getBlockPos()).add(-reach, 0, -reach);
        for (int i = 0; i < 6; i++) {
            double side = RAND.nextBoolean() ? length : 0;
            double along = RAND.nextFloat() * length;
            Color color = switch (RAND.nextInt(4)) {
                case 0 -> Color.WHITE;
                case 1 -> ColorsAS.CELESTIAL_CRYSTAL;
                default -> ColorsAS.DEFAULT_GENERIC_PARTICLE;
            };
            particle(RAND.nextBoolean() ? corner.add(side, 0, along) : corner.add(along, 0, side), color,
                    0.25F + RAND.nextFloat() * 0.15F).setGravity(-0.0005F).setMaxAge(20 + RAND.nextInt(30));
        }
    }

    @Override
    public void onRender(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe.CraftState state,
                         @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource bufferSource,
                         float partialTick, int packedLight) {}

    @Override
    public void onCraftingFinish(@Nonnull BlockEntityAltar altar, boolean isChaining) {}
}
