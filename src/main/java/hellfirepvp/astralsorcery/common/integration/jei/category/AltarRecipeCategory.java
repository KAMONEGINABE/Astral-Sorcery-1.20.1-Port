package hellfirepvp.astralsorcery.common.integration.jei.category;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.client.util.RenderingConstellationUtils;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar.AltarType;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.helper.WrappedIngredient;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/**
 * JEI category for the recipes of one altar tier: the 5x5 grid with the relay inputs in a circle around it.
 */
public class AltarRecipeCategory implements IRecipeCategory<SimpleAltarRecipe> {

    private static final int WIDTH = 116;
    private static final int HEIGHT = 162;
    private static final int SLOT_STEP = 19;
    private static final int RELAY_RADIUS = 60;

    private final AltarType altarType;
    private final RecipeType<SimpleAltarRecipe> recipeType;
    private final IDrawable background;
    private final IDrawable icon;

    public AltarRecipeCategory(@Nonnull IGuiHelper guiHelper, @Nonnull AltarType altarType) {
        this.altarType = altarType;
        this.recipeType = getRecipeType(altarType);
        this.background = guiHelper.createDrawable(
                AstralSorcery.key("textures/gui/jei/" + getName(altarType) + ".png"), 0, 0, WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(getAltarItem(altarType));
    }

    @Nonnull
    public static RecipeType<SimpleAltarRecipe> getRecipeType(@Nonnull AltarType type) {
        return RecipeType.create(AstralSorcery.MODID, getName(type), SimpleAltarRecipe.class);
    }

    @Nonnull
    private static String getName(@Nonnull AltarType type) {
        return type == AltarType.RADIANCE ? "altar_trait" : "altar_" + type.getSerializedName();
    }

    @Nonnull
    private static ItemStack getAltarItem(@Nonnull AltarType type) {
        return new ItemStack(switch (type) {
            case DISCOVERY -> ItemsAS.ALTAR_DISCOVERY_ITEM.get();
            case ATTUNEMENT -> ItemsAS.ALTAR_ATTUNEMENT_ITEM.get();
            case CONSTELLATION -> ItemsAS.ALTAR_CONSTELLATION_ITEM.get();
            case RADIANCE -> ItemsAS.ALTAR_RADIANCE_ITEM.get();
        });
    }

    @Override
    @Nonnull
    public RecipeType<SimpleAltarRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    @Nonnull
    public Component getTitle() {
        return Component.translatable("jei.category.astralsorcery." + getName(altarType));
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
    public void draw(@Nonnull SimpleAltarRecipe recipe, @Nonnull IRecipeSlotsView slots,
                     @Nonnull GuiGraphics graphics, double mouseX, double mouseY) {
        IConstellation focus = recipe.getFocusConstellation() == null ? null
                : ConstellationRegistry.getConstellation(recipe.getFocusConstellation());
        if (focus != null) {
            RenderingConstellationUtils.renderConstellationIntoGUI(graphics, Color.BLACK, focus,
                    0, 0, 50, 50, 1.2F, () -> 0.9F);
        }
    }

    @Override
    public void setRecipe(@Nonnull IRecipeLayoutBuilder builder, @Nonnull SimpleAltarRecipe recipe,
                          @Nonnull IFocusGroup focuses) {
        List<Ingredient> inputs = recipe.getIngredients();
        for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
            if (altarType.hasSlot(slot)) {
                builder.addSlot(RecipeIngredientRole.INPUT,
                        12 + slot % SimpleAltarRecipe.GRID_SIZE * SLOT_STEP,
                        58 + slot / SimpleAltarRecipe.GRID_SIZE * SLOT_STEP).addIngredients(inputs.get(slot));
            }
        }

        List<WrappedIngredient> relayInputs = recipe.getRelayInputs();
        for (int i = 0; i < relayInputs.size(); i++) {
            double angle = i * 2 * Math.PI / relayInputs.size() + Math.PI;
            builder.addSlot(RecipeIngredientRole.INPUT, Mth.floor(50 + Math.sin(angle) * RELAY_RADIUS),
                    Mth.floor(96 + Math.cos(angle) * RELAY_RADIUS)).addIngredients(relayInputs.get(i).getIngredient());
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 49, 19).addItemStack(recipe.getOutputForRender(List.of()));
    }

    /** Higher altars can craft the recipes of all lower tiers as well. */
    public static void registerCatalysts(@Nonnull IRecipeCatalystRegistration registration) {
        for (AltarType recipeTier : AltarType.values()) {
            for (AltarType altar : AltarType.values()) {
                if (altar.isAtLeast(recipeTier)) {
                    registration.addRecipeCatalyst(getAltarItem(altar), getRecipeType(recipeTier));
                }
            }
        }
    }
}
