package hellfirepvp.astralsorcery.client.screen.journal.page;

import hellfirepvp.astralsorcery.common.crafting.helper.ingredient.FluidIngredient;
import hellfirepvp.astralsorcery.client.ClientScheduler;
import hellfirepvp.astralsorcery.client.resource.AbstractRenderableTexture;
import hellfirepvp.astralsorcery.client.util.RenderingDrawUtils;
import hellfirepvp.astralsorcery.common.auxiliary.book.BookLookupInfo;
import hellfirepvp.astralsorcery.common.auxiliary.book.BookLookupRegistry;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.crafting.recipe.altar.builtin.AltarUpgradeRecipe;
import hellfirepvp.astralsorcery.common.data.journal.RenderablePage;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.data.research.ResearchNode;
import hellfirepvp.astralsorcery.client.util.IngredientHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Base class for journal page renderers that display crafting recipes.
 * Handles ingredient slot drawing, output rendering, tooltips, and book-lookup clicks.
 *
 * <p>1.16 → 1.20: MatrixStack/RenderStack → GuiGraphics; RenderHelper item lighting removed
 * (GuiGraphics.renderItem handles this); ITextProperties → Component.</p>
 */
@OnlyIn(Dist.CLIENT)
public abstract class RenderPageRecipeTemplate implements RenderablePage {

    @Nullable
    private final ResearchNode node;
    private final int nodePage;

    protected Map<Rectangle, Tuple<ItemStack, Ingredient>> thisFrameInputStacks = new HashMap<>();
    protected Tuple<Rectangle, ItemStack> thisFrameOutputStack = null;

    protected RenderPageRecipeTemplate(@Nullable ResearchNode node, int nodePage) {
        this.node = node;
        this.nodePage = nodePage;
    }

    protected void clearFrameRectangles() {
        thisFrameInputStacks.clear();
        thisFrameOutputStack = null;
    }

    protected void renderRecipeGrid(GuiGraphics graphics, float x, float y, AbstractRenderableTexture tex) {
        RenderingDrawUtils.drawTexturedRect(graphics, tex.getKey(),
                (int) (x + 25), (int) y, 129, 202);
    }

    protected void renderIngredientAt(GuiGraphics graphics, float x, float y, float scale, long tickOffset, Ingredient ingredient) {
        ItemStack stack = IngredientHelper.getRandomVisibleStack(ingredient, ClientScheduler.getClientTick() + tickOffset);
        if (!stack.isEmpty()) {
            renderItemAt(graphics, x, y, scale, stack);
            thisFrameInputStacks.put(
                    new Rectangle((int) x, (int) y, (int) (16 * scale), (int) (16 * scale)),
                    new Tuple<>(stack, ingredient));
        }
    }

    protected void renderOutput(GuiGraphics graphics, float x, float y, float scale, ItemStack stack) {
        if (!stack.isEmpty()) {
            renderItemAt(graphics, x, y, scale, stack);
            thisFrameOutputStack = new Tuple<>(
                    new Rectangle((int) x, (int) y, (int) (16 * scale), (int) (16 * scale)),
                    stack);
        }
    }

    protected void renderItemAt(GuiGraphics graphics, float x, float y, float scale, ItemStack stack) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    protected boolean handleBookLookupClick(double mouseX, double mouseY) {
        for (Map.Entry<Rectangle, Tuple<ItemStack, Ingredient>> entry : thisFrameInputStacks.entrySet()) {
            if (entry.getKey().contains(mouseX, mouseY)) {
                BookLookupInfo info = findOtherPage(entry.getValue().getA());
                if (info != null) {
                    info.openGui();
                    return true;
                }
            }
        }
        if (thisFrameOutputStack != null && thisFrameOutputStack.getA().contains(mouseX, mouseY)) {
            BookLookupInfo info = findOtherPage(thisFrameOutputStack.getB());
            if (info != null) {
                info.openGui();
                return true;
            }
        }
        return false;
    }

    protected boolean handleRecipeNameCopyClick(double mouseX, double mouseY, SimpleAltarRecipe recipe) {
        if (Minecraft.getInstance().options.renderDebug && Screen.hasControlDown()
                && thisFrameOutputStack != null
                && thisFrameOutputStack.getA().contains(mouseX, mouseY)) {
            String name = recipe.getId().toString();
            Minecraft.getInstance().keyboardHandler.setClipboard(name);
            net.minecraft.client.player.LocalPlayer msgPlayer = Minecraft.getInstance().player;
            if (msgPlayer != null) {
                msgPlayer.displayClientMessage(
                        Component.translatable("astralsorcery.misc.ctrlcopy.copied", name), false);
            }
            return true;
        }
        return false;
    }

    protected void renderHoverTooltips(GuiGraphics graphics, int mouseX, int mouseY, ResourceLocation recipeName) {
        renderHoverTooltips(graphics, mouseX, mouseY, recipeName, List.of());
    }

    /** @param outputInfo additional lines for the result of the recipe */
    protected void renderHoverTooltips(GuiGraphics graphics, int mouseX, int mouseY, ResourceLocation recipeName,
                                       List<Component> outputInfo) {
        List<Component> tooltip = new ArrayList<>();

        for (Map.Entry<Rectangle, Tuple<ItemStack, Ingredient>> entry : thisFrameInputStacks.entrySet()) {
            if (entry.getKey().contains(mouseX, mouseY)) {
                addItemTooltip(entry.getValue().getA(), tooltip);
                if (Minecraft.getInstance().options.advancedItemTooltips) {
                    addIngredientTooltip(entry.getValue().getB(), tooltip);
                }
                break;
            }
        }
        if (tooltip.isEmpty() && thisFrameOutputStack != null
                && thisFrameOutputStack.getA().contains(mouseX, mouseY)) {
            addItemTooltip(thisFrameOutputStack.getB(), tooltip);
            if (!outputInfo.isEmpty()) {
                tooltip.add(Component.empty());
                tooltip.addAll(outputInfo);
            }
            if (Minecraft.getInstance().options.renderDebug) {
                tooltip.add(Component.empty());
                tooltip.add(Component.translatable("astralsorcery.misc.recipename", recipeName.toString())
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            }
        }
        if (!tooltip.isEmpty()) {
            graphics.renderComponentTooltip(Minecraft.getInstance().font, tooltip, mouseX, mouseY);
        }
    }

    private static void addIngredientTooltip(Ingredient ingredient, List<Component> out) {
        IngredientHelper.guessTag(ingredient).ifPresent(tag -> {
            out.add(Component.empty());
            out.add(Component.translatable("astralsorcery.misc.input.tag", tag.location().toString())
                    .withStyle(ChatFormatting.GRAY));
        });
        if (ingredient instanceof FluidIngredient fluidIngredient) {
            fluidIngredient.getFluids().stream().map(FluidStack::getDisplayName)
                    .reduce((a, b) -> Component.translatable("astralsorcery.misc.input.fluid.chain", a, b))
                    .ifPresent(fluids -> {
                        out.add(Component.empty());
                        out.add(Component.translatable("astralsorcery.misc.input.fluid", fluids)
                                .withStyle(ChatFormatting.GRAY));
                    });
        }
    }

    /** @return the page that explains the item, if the player can open it from here */
    @Nullable
    private BookLookupInfo findOtherPage(ItemStack stack) {
        BookLookupInfo info = BookLookupRegistry.findPage(stack);
        return info != null && info.canSee(ResearchHelper.getClientProgress()) && !info.getResearchNode().equals(node)
                ? info : null;
    }

    private void addItemTooltip(ItemStack stack, List<Component> out) {
        try {
            TooltipFlag flag = Minecraft.getInstance().options.advancedItemTooltips
                    ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL;
            out.addAll(stack.getTooltipLines(Minecraft.getInstance().player, flag));
        } catch (Exception ignored) {
            out.add(Component.translatable("astralsorcery.misc.tooltipError")
                    .withStyle(ChatFormatting.RED));
        }
        if (findOtherPage(stack) != null) {
            out.add(Component.empty());
            out.add(Component.translatable("astralsorcery.misc.craftInformation").withStyle(ChatFormatting.GRAY));
        }
    }

    protected void addAltarRecipeTooltip(SimpleAltarRecipe recipe, List<Component> tooltip) {
        if (recipe.getStarlightRequired() > 0) {
            // Cycles through all altars the player could craft this in.
            ProgressionTier reached = ResearchHelper.getClientProgress().getTierReached();
            List<BlockAltar.AltarType> altars = Arrays.stream(BlockAltar.AltarType.values())
                    .filter(type -> reached.isThisLaterOrEqual(type.getRequiredProgression())).toList();
            if (!altars.isEmpty()) {
                BlockAltar.AltarType altar = altars.get((int) (ClientScheduler.getClientTick() / 30 % altars.size()));
                float perc = recipe.getStarlightRequired() / (float) altar.getStarlightCapacity();
                String amount;
                if      (perc <= 0.1f)  { amount = "lowest"; }
                else if (perc <= 0.25f) { amount = "low"; }
                else if (perc <= 0.5f)  { amount = "avg"; }
                else if (perc <= 0.75f) { amount = "more"; }
                else if (perc <= 0.9f)  { amount = "high"; }
                else if (perc <= 1f)    { amount = "highest"; }
                else                    { amount = "toomuch"; }
                String key = "astralsorcery.journal.recipe.altar.starlight.";
                tooltip.add(Component.translatable(key + "desc"));
                tooltip.add(Component.translatable(key + "format",
                        Component.translatable("block.astralsorcery.altar_" + altar.getSerializedName()),
                        Component.translatable(key + amount)));
            }
        }
        if (recipe instanceof AltarUpgradeRecipe) {
            tooltip.add(Component.translatable("astralsorcery.journal.recipe.altar.upgrade"));
        }
    }

    @Nullable
    protected ResearchNode getResearchNode() { return node; }
    protected int getNodePage()              { return nodePage; }
}
