/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.integration.jei.category;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.crafting.recipe.LiquidInteraction;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.util.RecipeHelper;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;

import javax.annotation.Nonnull;

/**
 * JEI recipe category for liquid interaction recipes.
 * Shows two input fluids -> output item.
 */
public class LiquidInteractionRecipeCategory implements IRecipeCategory<LiquidInteraction> {

    public static final RecipeType<LiquidInteraction> RECIPE_TYPE =
            RecipeType.create(AstralSorcery.MODID, "liquid_interaction", LiquidInteraction.class);

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(AstralSorcery.MODID, "textures/gui/jei/interaction.png");

    private static final int FLUID_SIZE = 16;
    private static final int CHANCE_RIGHT = 74;
    private static final int CHANCE_Y = 44;
    private static final int CHANCE_COLOR = 0x333333;

    private final IDrawable background;
    private final IDrawable icon;

    public LiquidInteractionRecipeCategory(@Nonnull IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(TEXTURE, 0, 0, 112, 54);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlocksAS.CHALICE.get()));
    }

    @Override
    @Nonnull
    public RecipeType<LiquidInteraction> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    @Nonnull
    public Component getTitle() {
        return Component.translatable("jei.astralsorcery.liquid_interaction");
    }

    @Override
    @Nonnull
    public IDrawable getBackground() {
        return background;
    }

    @Override
    @Nonnull
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(@Nonnull IRecipeLayoutBuilder builder,
                           @Nonnull LiquidInteraction recipe,
                           @Nonnull IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 20)
                .setFluidRenderer(recipe.getReactant1().getAmount(), false, FLUID_SIZE, FLUID_SIZE)
                .addFluidStack(recipe.getReactant1().getFluid(), recipe.getReactant1().getAmount());
        builder.addSlot(RecipeIngredientRole.INPUT, 94, 20)
                .setFluidRenderer(recipe.getReactant2().getAmount(), false, FLUID_SIZE, FLUID_SIZE)
                .addFluidStack(recipe.getReactant2().getFluid(), recipe.getReactant2().getAmount());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 48, 19)
                .addItemStack(recipe.getOutputItem());
    }

    @Override
    public void draw(@Nonnull LiquidInteraction recipe, @Nonnull IRecipeSlotsView slots, @Nonnull GuiGraphics graphics,
                     double mouseX, double mouseY) {
        ItemStack chalice = new ItemStack(BlocksAS.CHALICE.get());
        graphics.renderItem(chalice, 3, 36);
        graphics.renderItem(chalice, 93, 36);

        Font font = Minecraft.getInstance().font;
        Component chance = Component.translatable("jei.astralsorcery.tip.chance", Math.round(getChance(recipe) * 100F));
        graphics.drawString(font, chance, CHANCE_RIGHT - font.width(chance), CHANCE_Y, CHANCE_COLOR, false);
    }

    /** How likely this happens, out of everything that happens with the same liquids. */
    private static float getChance(@Nonnull LiquidInteraction recipe) {
        RecipeManager manager = RecipeHelper.getRecipeManager();
        if (manager == null) {
            return 1F;
        }
        int total = manager.getAllRecipesFor(RecipeTypesAS.LIQUID_INTERACTION.get()).stream()
                .filter(recipe::hasSameReactants).mapToInt(LiquidInteraction::getWeight).sum();
        return total <= 0 ? 1F : recipe.getWeight() / (float) total;
    }

    public static void registerCatalysts(@Nonnull IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(BlocksAS.CHALICE.get()), RECIPE_TYPE);
    }
}
