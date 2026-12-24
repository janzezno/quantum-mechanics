package qmech.compat.emi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.crafting.RecipeHolder;
import qmech.common.QMLang;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.research.ClientResearch;
import qmech.common.research.ResearchDefinition;

/**
 * A Laboratory Workbench recipe in EMI, laid out as in JEI. Every recipe shows, gated or not; the research line is red
 * while the viewer lacks the research and grey once they have it, drawn each frame from {@link ClientResearch}.
 */
public class LaboratoryEmiRecipe extends BasicEmiRecipe {

    private static final int COLUMNS = 3;
    private static final int SLOT_SIZE = 18;
    private static final int WIDTH = 150;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_RESEARCH_LINES = 2;

    private static final int LEFT = (WIDTH - 114) / 2;
    private static final int ARROW_X = LEFT + 60;
    private static final int ARROW_Y = 18;
    /** EMI's large output slot is 26 pixels, with the item 5 in, so the item sits where JEI draws it. */
    private static final int OUTPUT_X = LEFT + 88;
    private static final int OUTPUT_Y = 14;
    private static final int COST_Y = COLUMNS * SLOT_SIZE + 4;
    private static final int RESEARCH_Y = COST_Y + LINE_HEIGHT;

    private static final int TEXT_COLOR = 0xFF808080;
    private static final int MISSING_RESEARCH_COLOR = 0xFFAA0000;

    private final LaboratoryRecipe recipe;

    public LaboratoryEmiRecipe(RecipeHolder<LaboratoryRecipe> holder) {
        super(QMEmiPlugin.LABORATORY, holder.id(), WIDTH, RESEARCH_Y + (holder.value().research().isPresent() ? MAX_RESEARCH_LINES * LINE_HEIGHT : 0));
        this.recipe = holder.value();
        recipe.ingredients().forEach(sized -> inputs.add(QMEmiPlugin.ingredient(sized)));
        outputs.add(EmiStack.of(recipe.result()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int slot = 0; slot < LaboratoryWorkbenchBlockEntity.INPUT_SLOTS; slot++) {
            int x = LEFT + (slot % COLUMNS) * SLOT_SIZE;
            int y = (slot / COLUMNS) * SLOT_SIZE;
            if (slot < inputs.size()) {
                widgets.addSlot(inputs.get(slot), x, y);
            } else {
                widgets.addSlot(x, y);
            }
        }
        widgets.addFillingArrow(ARROW_X, ARROW_Y, recipe.time() * 50);
        widgets.addSlot(outputs.getFirst(), OUTPUT_X, OUTPUT_Y).large(true).recipeContext(this);
        widgets.addText(recipe.cost().getVisualOrderText(), WIDTH / 2, COST_Y, TEXT_COLOR, false).horizontalAlign(TextWidget.Alignment.CENTER);
        recipe.research().ifPresent(research -> addResearch(widgets, research));
    }

    private static void addResearch(WidgetHolder widgets, ResourceLocation research) {
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = researchLines(font, research);
        int height = lines.size() * LINE_HEIGHT;
        widgets.addDrawable(0, RESEARCH_Y, WIDTH, height, (graphics, mouseX, mouseY, delta) -> {
            int color = ClientResearch.isUnlocked(research) ? TEXT_COLOR : MISSING_RESEARCH_COLOR;
            for (int i = 0; i < lines.size(); i++) {
                graphics.drawString(font, lines.get(i), (WIDTH - font.width(lines.get(i))) / 2, i * LINE_HEIGHT, color, false);
            }
        });
        widgets.addTooltipText(List.of(researchText(research), QMLang.RESEARCH_REQUIRED_HINT.translate().withStyle(ChatFormatting.GRAY)),
                0, RESEARCH_Y, WIDTH, height);
    }

    private static Component researchText(ResourceLocation research) {
        return QMLang.RESEARCH_REQUIRED.translate(ResearchDefinition.name(research));
    }

    private static List<FormattedCharSequence> researchLines(Font font, ResourceLocation research) {
        List<FormattedCharSequence> lines = font.split(researchText(research), WIDTH);
        return lines.size() > MAX_RESEARCH_LINES ? lines.subList(0, MAX_RESEARCH_LINES) : lines;
    }
}
