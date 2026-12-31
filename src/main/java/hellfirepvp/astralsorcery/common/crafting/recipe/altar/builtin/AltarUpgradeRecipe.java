package hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin;

import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.advancement.AstralAdvancementTriggers;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Base for the recipes that turn an altar into the next tier.
 */
public abstract class AltarUpgradeRecipe extends SimpleAltarRecipe {

    protected AltarUpgradeRecipe(@Nonnull SimpleAltarRecipe other) {
        super(other);
    }

    @Nonnull
    protected abstract BlockAltar.AltarType getUpgradedType();

    @Override
    @Nonnull
    public List<ItemStack> getOutputs(@Nonnull BlockEntityAltar altar) {
        return List.of();
    }

    @Override
    public boolean matches(@Nullable Player crafter, @Nonnull BlockEntityAltar altar,
                           boolean ignoreStarlightRequirement) {
        return altar.getAltarType() == getAltarType() && super.matches(crafter, altar, ignoreStarlightRequirement);
    }

    @Override
    public void onRecipeCompletion(@Nonnull BlockEntityAltar altar, @Nonnull ActiveSimpleAltarRecipe craft) {
        altar.setAltarType(getUpgradedType());
        ServerPlayer player = craft.getCraftingPlayer(altar);
        if (player != null) {
            ResearchManager.informCraftedAltar(player, getUpgradedType());
            AstralAdvancementTriggers.ALTAR_CRAFT.trigger(player, this, getOutput());
            AstralAdvancementTriggers.ALTAR_UPGRADE.trigger(player);
        }
    }
}
