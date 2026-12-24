package qmech.compat.emi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.world.item.crafting.RecipeHolder;
import qmech.common.materials.MineralDigestingRecipe;

public class MineralDigestingEmiRecipe extends BasicEmiRecipe {

    private static final int WIDTH = 150;
    private static final int SLOT_SIZE = 18;
    private static final int ROW_GAP = 4;
    private static final int LEFT = (WIDTH - 82) / 2;
    private static final int ARROW_X = LEFT + 29;
    private static final int ARROW_Y = (2 * SLOT_SIZE + ROW_GAP - 17) / 2;
    private static final int OUTPUT_X = LEFT + 64;
    private static final int BOTTOM_Y = SLOT_SIZE + ROW_GAP;
    private static final int COST_Y = 2 * SLOT_SIZE + ROW_GAP + 4;
    private static final int HEIGHT = COST_Y + 10;

    private static final int TEXT_COLOR = 0xFF808080;

    private final MineralDigestingRecipe recipe;

    public MineralDigestingEmiRecipe(RecipeHolder<MineralDigestingRecipe> holder) {
        super(QMEmiPlugin.MINERAL_DIGESTING, holder.id(), WIDTH, HEIGHT);
        this.recipe = holder.value();
        inputs.add(QMEmiPlugin.ingredient(recipe.mineral()));
        inputs.add(recipe.canister().map(QMEmiPlugin::ingredient).orElse(EmiStack.EMPTY));
        outputs.add(EmiStack.of(recipe.result()));
        recipe.byproduct().ifPresent(byproduct -> outputs.add(EmiStack.of(byproduct)));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.get(0), LEFT, 0);
        widgets.addSlot(inputs.get(1), LEFT, BOTTOM_Y);
        widgets.addFillingArrow(ARROW_X, ARROW_Y, recipe.time() * 50);
        widgets.addSlot(outputs.get(0), OUTPUT_X, 0).recipeContext(this);
        widgets.addSlot(outputs.size() > 1 ? outputs.get(1) : EmiStack.EMPTY, OUTPUT_X, BOTTOM_Y).recipeContext(this);
        widgets.addText(recipe.cost().getVisualOrderText(), WIDTH / 2, COST_Y, TEXT_COLOR, false).horizontalAlign(TextWidget.Alignment.CENTER);
    }
}
