package qmech.client.guide;

import guideme.color.SymbolicColor;
import guideme.compiler.tags.RecipeTypeMappingSupplier;
import guideme.document.block.LytBlock;
import guideme.document.block.LytParagraph;
import guideme.document.block.LytSlotGrid;
import guideme.document.block.recipes.LytStandardRecipeBox;
import guideme.document.flow.LytFlowSpan;
import guideme.style.TextStyle;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import qmech.common.QMLang;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRecipeTypes;
import qmech.common.research.ResearchDefinition;

public class LaboratoryRecipeMapping implements RecipeTypeMappingSupplier {

    private static final int COLUMNS = 3;

    @Override
    public void collect(RecipeTypeMappings mappings) {
        mappings.add(QMRecipeTypes.LABORATORY.get(), LaboratoryRecipeMapping::create);
    }

    private static LytBlock create(RecipeHolder<LaboratoryRecipe> holder) {
        LaboratoryRecipe recipe = holder.value();
        List<SizedIngredient> ingredients = recipe.ingredients();
        LytSlotGrid grid = new LytSlotGrid(Math.min(COLUMNS, ingredients.size()), (ingredients.size() + COLUMNS - 1) / COLUMNS);
        for (int i = 0; i < ingredients.size(); i++) {
            grid.setIngredient(i % COLUMNS, i / COLUMNS, Ingredient.of(ingredients.get(i).getItems()));
        }
        LytStandardRecipeBox.Builder box = LytStandardRecipeBox.builder()
                .title(QMBlocks.LABORATORY_WORKBENCH.get().getName().getString())
                .icon(QMBlocks.LABORATORY_WORKBENCH.get())
                .input(grid)
                .outputFromResultOf(holder)
                .addBottom(note(recipe.cost(), SymbolicColor.CRAFTING_RECIPE_TYPE));
        recipe.research().ifPresent(research -> box.addBottom(
                note(QMLang.RESEARCH_REQUIRED.translate(ResearchDefinition.name(research)), SymbolicColor.DARK_RED)));
        return box.build(holder);
    }

    private static LytParagraph note(Component text, SymbolicColor color) {
        LytFlowSpan span = new LytFlowSpan();
        span.setStyle(TextStyle.builder().color(color).build());
        span.appendText(text.getString());
        LytParagraph paragraph = new LytParagraph();
        paragraph.append(span);
        return paragraph;
    }
}
