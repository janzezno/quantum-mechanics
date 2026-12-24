package qmech.client.guide;

import guideme.color.SymbolicColor;
import guideme.compiler.tags.RecipeTypeMappingSupplier;
import guideme.document.block.LytBlock;
import guideme.document.block.LytParagraph;
import guideme.document.block.LytSlotGrid;
import guideme.document.block.recipes.LytStandardRecipeBox;
import guideme.document.flow.LytFlowSpan;
import guideme.style.TextStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRecipeTypes;

public class MineralDigestingRecipeMapping implements RecipeTypeMappingSupplier {

    @Override
    public void collect(RecipeTypeMappings mappings) {
        mappings.add(QMRecipeTypes.MINERAL_DIGESTING.get(), MineralDigestingRecipeMapping::create);
    }

    private static LytBlock create(RecipeHolder<MineralDigestingRecipe> holder) {
        MineralDigestingRecipe recipe = holder.value();
        List<Ingredient> inputs = new ArrayList<>();
        inputs.add(Ingredient.of(recipe.mineral().getItems()));
        recipe.canister().ifPresent(canister -> inputs.add(Ingredient.of(canister.getItems())));
        List<ItemStack> outputs = new ArrayList<>();
        outputs.add(recipe.result());
        recipe.byproduct().ifPresent(outputs::add);
        return LytStandardRecipeBox.builder()
                .title(QMBlocks.MINERAL_DIGESTER.get().getName().getString())
                .icon(QMBlocks.MINERAL_DIGESTER.get())
                .input(LytSlotGrid.column(inputs, true))
                .output(LytSlotGrid.columnFromStack(outputs, true))
                .addBottom(note(recipe))
                .build(holder);
    }

    private static LytParagraph note(MineralDigestingRecipe recipe) {
        LytFlowSpan span = new LytFlowSpan();
        span.setStyle(TextStyle.builder().color(SymbolicColor.CRAFTING_RECIPE_TYPE).build());
        span.appendText(recipe.cost().getString());
        LytParagraph paragraph = new LytParagraph();
        paragraph.append(span);
        return paragraph;
    }
}
