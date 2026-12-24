package qmech.compat.jei;

import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.registries.QMBlocks;

public class MineralDigestingRecipeCategory extends AbstractRecipeCategory<RecipeHolder<MineralDigestingRecipe>> {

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

    public MineralDigestingRecipeCategory(IGuiHelper guiHelper) {
        super(QMJeiPlugin.MINERAL_DIGESTING, QMBlocks.MINERAL_DIGESTER.get().getName(), guiHelper.createDrawableItemLike(QMBlocks.MINERAL_DIGESTER.get()),
                WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MineralDigestingRecipe> holder, IFocusGroup focuses) {
        MineralDigestingRecipe recipe = holder.value();
        builder.addInputSlot(LEFT + 1, 1).setStandardSlotBackground().addItemStacks(List.of(recipe.mineral().getItems()));
        builder.addInputSlot(LEFT + 1, BOTTOM_Y + 1).setStandardSlotBackground()
                .addItemStacks(recipe.canister().map(SizedIngredient::getItems).map(List::of).orElse(List.of()));
        builder.addOutputSlot(OUTPUT_X + 1, 1).setStandardSlotBackground().addItemStack(recipe.result());
        builder.addOutputSlot(OUTPUT_X + 1, BOTTOM_Y + 1).setStandardSlotBackground().addItemStacks(recipe.byproduct().map(List::of).orElse(List.of()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<MineralDigestingRecipe> holder, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrowWidget(holder.value().time()).setPosition(ARROW_X, ARROW_Y);
    }

    @Override
    public void draw(RecipeHolder<MineralDigestingRecipe> holder, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        FormattedCharSequence cost = holder.value().cost().getVisualOrderText();
        guiGraphics.drawString(font, cost, (WIDTH - font.width(cost)) / 2, COST_Y, TEXT_COLOR, false);
    }
}
