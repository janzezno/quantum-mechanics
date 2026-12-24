package qmech.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import qmech.QuantumMechanics;
import qmech.common.QMTags;
import qmech.common.registries.QMItems;

/**
 * Mekanism ore processing for this mod's materials at Mekanism's standard yields, as plain JSON in the format of
 * Mekanism's generated recipes (1.21.x) behind a {@code neoforge:mod_loaded} condition, so nothing compiles against
 * Mekanism.
 */
public class QMMekanismRecipeProvider implements DataProvider {

    public static final String MEKANISM = "mekanism";

    private final PackOutput.PathProvider recipes;

    public QMMekanismRecipeProvider(PackOutput output) {
        this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        writes.add(save(output, "enriching", "niobium_dust_from_ore", QMTags.Items.ORES_NIOBIUM, 1, QMItems.NIOBIUM_DUST, 2));
        writes.add(save(output, "enriching", "niobium_dust_from_raw_niobium", QMTags.Items.RAW_MATERIALS_NIOBIUM, 3, QMItems.NIOBIUM_DUST, 4));
        writes.add(save(output, "enriching", "niobium_dust_from_raw_niobium_block", QMTags.Items.STORAGE_BLOCKS_RAW_NIOBIUM, 1, QMItems.NIOBIUM_DUST, 12));
        writes.add(save(output, "crushing", "niobium_dust_from_ingot", QMTags.Items.INGOTS_NIOBIUM, 1, QMItems.NIOBIUM_DUST, 1));
        writes.add(save(output, "enriching", "monazite_dust_from_ore", QMTags.Items.ORES_MONAZITE, 1, QMItems.MONAZITE_DUST, 2));
        writes.add(save(output, "enriching", "monazite_dust_from_raw_monazite", QMTags.Items.RAW_MATERIALS_MONAZITE, 3, QMItems.MONAZITE_DUST, 4));
        writes.add(save(output, "enriching", "monazite_dust_from_raw_monazite_block", QMTags.Items.STORAGE_BLOCKS_RAW_MONAZITE, 1, QMItems.MONAZITE_DUST, 12));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private CompletableFuture<?> save(CachedOutput output, String type, String name, TagKey<Item> input, int inputCount, DeferredItem<? extends Item> result,
            int outputCount) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", MEKANISM);
        JsonArray conditions = new JsonArray();
        conditions.add(condition);

        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("count", inputCount);
        ingredient.addProperty("tag", input.location().toString());

        JsonObject stack = new JsonObject();
        stack.addProperty("count", outputCount);
        stack.addProperty("id", result.getId().toString());

        JsonObject recipe = new JsonObject();
        recipe.add("neoforge:conditions", conditions);
        recipe.addProperty("type", ResourceLocation.fromNamespaceAndPath(MEKANISM, type).toString());
        recipe.add("input", ingredient);
        recipe.add("output", stack);
        return DataProvider.saveStable(output, recipe, recipes.json(QuantumMechanics.rl("compat/" + MEKANISM + "/" + name)));
    }

    @Override
    public String getName() {
        return "Mekanism recipes";
    }
}
