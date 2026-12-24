package qmech.compat.jei;

import java.util.List;
import java.util.Optional;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import qmech.common.QMLang;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.registries.QMBlocks;
import qmech.common.research.ClientResearch;
import qmech.common.research.ResearchDefinition;

/**
 * Every recipe shows, gated or not. The research line is red while the viewer lacks the research and grey once they
 * have it, drawn each frame from {@link ClientResearch} so it turns grey on an open page as soon as the research syncs.
 */
public class LaboratoryRecipeCategory extends AbstractRecipeCategory<RecipeHolder<LaboratoryRecipe>> {

    private static final int COLUMNS = 3;
    private static final int SLOT_SIZE = 18;
    private static final int WIDTH = 150;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_RESEARCH_LINES = 2;

    private static final int LEFT = (WIDTH - 114) / 2;
    private static final int ARROW_X = LEFT + 60;
    private static final int ARROW_Y = 18;
    private static final int OUTPUT_X = LEFT + 93;
    private static final int OUTPUT_Y = 19;
    private static final int COST_Y = COLUMNS * SLOT_SIZE + 4;
    private static final int RESEARCH_Y = COST_Y + LINE_HEIGHT;
    private static final int HEIGHT = RESEARCH_Y + MAX_RESEARCH_LINES * LINE_HEIGHT;

    private static final int TEXT_COLOR = 0xFF808080;
    private static final int MISSING_RESEARCH_COLOR = 0xFFAA0000;

    public LaboratoryRecipeCategory(IGuiHelper guiHelper) {
        super(QMJeiPlugin.LABORATORY, QMBlocks.LABORATORY_WORKBENCH.get().getName(), guiHelper.createDrawableItemLike(QMBlocks.LABORATORY_WORKBENCH.get()),
                WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<LaboratoryRecipe> holder, IFocusGroup focuses) {
        List<SizedIngredient> ingredients = holder.value().ingredients();
        for (int slot = 0; slot < LaboratoryWorkbenchBlockEntity.INPUT_SLOTS; slot++) {
            IRecipeSlotBuilder input = builder.addInputSlot(LEFT + 1 + (slot % COLUMNS) * SLOT_SIZE, 1 + (slot / COLUMNS) * SLOT_SIZE).setStandardSlotBackground();
            if (slot < ingredients.size()) {
                input.addItemStacks(List.of(ingredients.get(slot).getItems()));
            }
        }
        builder.addOutputSlot(OUTPUT_X, OUTPUT_Y).setOutputSlotBackground().addItemStack(holder.value().result());
        builder.setShapeless();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<LaboratoryRecipe> holder, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrowWidget(holder.value().time()).setPosition(ARROW_X, ARROW_Y);
    }

    @Override
    public void draw(RecipeHolder<LaboratoryRecipe> holder, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        LaboratoryRecipe recipe = holder.value();
        drawCentered(guiGraphics, font, recipe.cost().getVisualOrderText(), COST_Y, TEXT_COLOR);
        recipe.research().ifPresent(research -> {
            int color = ClientResearch.isUnlocked(research) ? TEXT_COLOR : MISSING_RESEARCH_COLOR;
            List<FormattedCharSequence> lines = researchLines(font, research);
            for (int i = 0; i < lines.size(); i++) {
                drawCentered(guiGraphics, font, lines.get(i), RESEARCH_Y + i * LINE_HEIGHT, color);
            }
        });
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<LaboratoryRecipe> holder, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
        Optional<ResourceLocation> research = holder.value().research();
        if (research.isPresent() && mouseY >= RESEARCH_Y
                && mouseY < RESEARCH_Y + researchLines(Minecraft.getInstance().font, research.get()).size() * LINE_HEIGHT) {
            tooltip.add(researchText(research.get()));
            tooltip.add(QMLang.RESEARCH_REQUIRED_HINT.translate().withStyle(ChatFormatting.GRAY));
        }
    }

    private static Component researchText(ResourceLocation research) {
        return QMLang.RESEARCH_REQUIRED.translate(ResearchDefinition.name(research));
    }

    private static List<FormattedCharSequence> researchLines(Font font, ResourceLocation research) {
        List<FormattedCharSequence> lines = font.split(researchText(research), WIDTH);
        return lines.size() > MAX_RESEARCH_LINES ? lines.subList(0, MAX_RESEARCH_LINES) : lines;
    }

    private static void drawCentered(GuiGraphics guiGraphics, Font font, FormattedCharSequence text, int y, int color) {
        guiGraphics.drawString(font, text, (WIDTH - font.width(text)) / 2, y, color, false);
    }
}
