package qmech.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamParticle;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRecipeTypes;
import qmech.common.research.DoubleSlitCriterion;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.InterferometerCriterion;
import qmech.common.research.PhotoelectricCriterion;
import qmech.common.research.QubitMeasurementCriterion;
import qmech.common.research.Research;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.SternGerlachCriterion;

/**
 * Walks recipes rather than playing: from the vanilla items survival gives and what the mod's ores drop, it adds each
 * recipe's result once all its ingredients are obtainable, until nothing changes. Only crafting, cooking, stonecutting
 * and Laboratory recipes count, so an item that only another kind of recipe makes fails until this class learns it.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ProgressionGameTests {

    /** By path; spawn eggs and infested blocks are matched by name in {@link #survivalCanGet}. */
    private static final Set<String> CREATIVE_ONLY = Set.of("air", "barrier", "bedrock", "budding_amethyst", "chain_command_block", "chorus_plant",
            "command_block", "command_block_minecart", "debug_stick", "dirt_path", "end_portal_frame", "farmland", "frogspawn", "jigsaw", "knowledge_book",
            "light", "petrified_oak_slab", "player_head", "reinforced_deepslate", "repeating_command_block", "spawner", "structure_block", "structure_void",
            "suspicious_gravel", "suspicious_sand", "trial_spawner", "vault");

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void recipesUseCommonTagsForInterchangeableInputs(GameTestHelper helper) {
        Set<String> missing = new LinkedHashSet<>();
        for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals(QuantumMechanics.MODID)) {
                continue;
            }
            // Check the declared values. A tag might expand to just one stack until another mod adds its own.
            for (Ingredient ingredient : holder.value().getIngredients()) {
                List<ItemStack> declared = new ArrayList<>();
                if (ingredient.isCustom()) {
                    // A custom ingredient, such as one that checks components, has no values to read.
                    declared.addAll(List.of(ingredient.getItems()));
                } else {
                    for (Ingredient.Value value : ingredient.getValues()) {
                        if (!(value instanceof Ingredient.TagValue common && common.tag().location().getNamespace().equals("c"))) {
                            declared.addAll(value.getItems());
                        }
                    }
                }
                for (ItemStack stack : declared) {
                    // A cauldron is a job site and a compass is enchantable. Neither category supplies substitutes.
                    stack.getTags().filter(tag -> tag.location().getNamespace().equals("c"))
                            .filter(tag -> !tag.equals(Tags.Items.VILLAGER_JOB_SITES) && !tag.equals(Tags.Items.ENCHANTABLES))
                            .forEach(tag -> missing.add(holder.id() + " uses " + stack + " without a common tag despite #" + tag.location()));
                }
            }
        }
        helper.assertTrue(missing.isEmpty(), "Check common recipe inputs: " + missing);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void bothNiobiumOresShareCookingRecipesWithoutAcceptingOtherMetals(GameTestHelper helper) {
        for (String method : List.of("smelting", "blasting")) {
            ResourceLocation id = QuantumMechanics.rl("niobium_ingot_from_" + method + "_niobium_ore");
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id).orElseThrow().value();
            Ingredient ore = recipe.getIngredients().getFirst();
            helper.assertTrue(ore.test(new ItemStack(QMBlocks.NIOBIUM_ORE.get())), id + " refused stone ore");
            helper.assertTrue(ore.test(new ItemStack(QMBlocks.DEEPSLATE_NIOBIUM_ORE.get())), id + " refused deepslate ore");
            helper.assertTrue(!ore.test(new ItemStack(Items.IRON_ORE)), id + " accepted iron");
        }
        helper.succeed();
    }

    /** Made only by Mekanism's machines, from recipes {@code SharedMaterialsGameTests} checks. */
    private static final Set<Item> MADE_BY_OTHER_MODS = Set.of(QMItems.NIOBIUM_DUST.get(), QMItems.MONAZITE_DUST.get());

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyItemOfTheModCanBeObtainedInSurvival(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Set<Item> obtainable = obtainable(level, Research.definitions(level.registryAccess()).keySet());
        Collection<DeferredHolder<Item, ? extends Item>> items = QMItems.ITEMS.getEntries();
        List<String> missing = items.stream()
                .map(DeferredHolder::get)
                .filter(item -> !obtainable.contains(item) && !MADE_BY_OTHER_MODS.contains(item))
                .map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
                .sorted()
                .toList();
        helper.assertTrue(missing.isEmpty(), "no survival player can get " + missing);
        helper.assertTrue(items.size() >= 20, "only " + items.size() + " items of the mod were checked");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void eachResearchCanBeDoneWithWhatItsPrerequisitesUnlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(level.registryAccess());
        Set<ResourceLocation> done = new LinkedHashSet<>();
        boolean progressed = true;
        while (progressed) {
            progressed = false;
            Set<Item> obtainable = obtainable(level, done);
            for (Map.Entry<ResourceLocation, ResearchDefinition> entry : definitions.entrySet()) {
                ResearchDefinition definition = entry.getValue();
                if (!done.contains(entry.getKey()) && done.containsAll(definition.prerequisites()) && missingHardware(definition, obtainable).isEmpty()) {
                    done.add(entry.getKey());
                    progressed = true;
                }
            }
        }

        Set<Item> obtainable = obtainable(level, done);
        List<String> stuck = new ArrayList<>();
        definitions.forEach((id, definition) -> {
            if (!done.contains(id)) {
                List<ResourceLocation> prerequisites = definition.prerequisites().stream().filter(prerequisite -> !done.contains(prerequisite)).toList();
                stuck.add(id + " (prerequisites not done: " + prerequisites + ", apparatus out of reach: " + missingHardware(definition, obtainable) + ")");
            }
        });
        helper.assertTrue(stuck.isEmpty(), "no survival player can finish " + String.join("; ", stuck));
        helper.assertTrue(definitions.size() >= 3, "only " + definitions.size() + " research definitions were checked");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theFirstExperimentsApparatusGoesIntoTheMachinesThatFollow(GameTestHelper helper) {
        Map<Item, Item> successors = Map.of(
                QMItems.LIGHT_SOURCE.get(), QMItems.LASER_EMITTER.get(),
                QMItems.PHOTOELECTRIC_CELL.get(), QMItems.PHOTONIC_GENERATOR.get(),
                QMItems.SLIT_PLATE.get(), QMItems.STERN_GERLACH_MAGNET.get(),
                QMItems.WHICH_PATH_DETECTOR.get(), QMItems.SPIN_DETECTOR.get(),
                QMItems.DETECTION_SCREEN.get(), QMItems.SINGLE_PHOTON_DETECTOR.get(),
                QMItems.QUANTUM_ANALYZER.get(), QMItems.MEASUREMENT_CHAMBER.get(),
                QMItems.ELECTRON_GUN.get(), QMItems.ATOM_OVEN.get());
        List<LaboratoryRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(QMRecipeTypes.LABORATORY.get()).stream()
                .map(RecipeHolder::value)
                .toList();
        List<String> missing = new ArrayList<>();
        successors.forEach((apparatus, successor) -> {
            ItemStack stack = new ItemStack(apparatus);
            boolean taken = recipes.stream()
                    .filter(recipe -> recipe.result().is(successor))
                    .anyMatch(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> ingredient.ingredient().test(stack)));
            if (!taken) {
                missing.add(BuiltInRegistries.ITEM.getKey(apparatus) + " -> " + BuiltInRegistries.ITEM.getKey(successor));
            }
        });
        helper.assertTrue(missing.isEmpty(), "no Laboratory recipe for the successor takes the apparatus: " + missing);
        helper.succeed();
    }

    private static Set<Item> obtainable(ServerLevel level, Set<ResourceLocation> research) {
        Set<Item> items = survivalStart(level);
        Collection<RecipeHolder<?>> recipes = level.getRecipeManager().getRecipes();
        Map<Item, List<List<Item>>> products = machineProducts();
        boolean grew = true;
        while (grew) {
            grew = false;
            for (RecipeHolder<?> holder : recipes) {
                Recipe<?> recipe = holder.value();
                List<ItemStack> results = results(level, recipe);
                if (results.stream().anyMatch(result -> !result.isEmpty() && !items.contains(result.getItem())) && canMake(recipe, items, research)) {
                    results.stream().filter(result -> !result.isEmpty()).forEach(result -> items.add(result.getItem()));
                    grew = true;
                }
            }
            for (Map.Entry<Item, List<List<Item>>> product : products.entrySet()) {
                if (!items.contains(product.getKey()) && product.getValue().stream().anyMatch(items::containsAll)) {
                    items.add(product.getKey());
                    grew = true;
                }
            }
        }
        return items;
    }

    /** The result, and a Mineral Digester recipe's byproduct. */
    private static List<ItemStack> results(ServerLevel level, Recipe<?> recipe) {
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (recipe instanceof MineralDigestingRecipe digesting && digesting.byproduct().isPresent()) {
            return List.of(result, digesting.byproduct().get());
        }
        return List.of(result);
    }

    private static boolean canMake(Recipe<?> recipe, Set<Item> items, Set<ResourceLocation> research) {
        if (recipe instanceof LaboratoryRecipe laboratory) {
            if (!items.contains(QMItems.LABORATORY_WORKBENCH.get()) || !items.contains(QMItems.BASIC_GENERATOR.get())) {
                return false;
            }
            if (laboratory.research().isPresent() && !research.contains(laboratory.research().get())) {
                return false;
            }
        } else if (recipe instanceof MineralDigestingRecipe) {
            if (!items.contains(QMItems.MINERAL_DIGESTER.get()) || !items.contains(QMItems.BASIC_GENERATOR.get())) {
                return false;
            }
        } else if (!(recipe instanceof CraftingRecipe || recipe instanceof AbstractCookingRecipe || recipe instanceof SingleItemRecipe)) {
            return false;
        }
        // A shaped recipe's blank cells are empty ingredients. An empty tag isn't: it lists only a barrier, which survival can't get.
        return recipe.getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .allMatch(ingredient -> anyObtainable(ingredient, items));
    }

    private static boolean anyObtainable(Ingredient ingredient, Set<Item> items) {
        return Arrays.stream(ingredient.getItems()).anyMatch(stack -> items.contains(stack.getItem()));
    }

    private static Set<Item> survivalStart(ServerLevel level) {
        Set<Item> items = new HashSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && item.isEnabled(level.enabledFeatures()) && survivalCanGet(id.getPath())) {
                items.add(item);
            }
        }
        items.addAll(oreDrops(level));
        return items;
    }

    private static boolean survivalCanGet(String path) {
        return !CREATIVE_ONLY.contains(path) && !path.endsWith("_spawn_egg") && !path.startsWith("infested_");
    }

    /** Mined with a plain and a silk-touch pickaxe. Only features that some biome generates count. */
    private static Set<Item> oreDrops(ServerLevel level) {
        Set<BlockState> ores = new HashSet<>();
        for (Biome biome : level.registryAccess().registryOrThrow(Registries.BIOME)) {
            for (HolderSet<PlacedFeature> step : biome.getGenerationSettings().features()) {
                for (Holder<PlacedFeature> placed : step) {
                    boolean ours = placed.unwrapKey().map(key -> key.location().getNamespace().equals(QuantumMechanics.MODID)).orElse(false);
                    if (ours && placed.value().feature().value().config() instanceof OreConfiguration ore) {
                        ore.targetStates.forEach(target -> ores.add(target.state));
                    }
                }
            }
        }
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        ItemStack silkTouch = pickaxe.copy();
        silkTouch.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        Set<Item> drops = new HashSet<>();
        for (BlockState ore : ores) {
            for (ItemStack tool : List.of(pickaxe, silkTouch)) {
                Block.getDrops(ore, level, BlockPos.ZERO, null, null, tool).forEach(stack -> drops.add(stack.getItem()));
            }
        }
        return drops;
    }

    private static Map<Item, List<List<Item>>> machineProducts() {
        return Map.of(
                QMItems.RESEARCH_DATA.get(), List.of(List.of(QMItems.QUANTUM_ANALYZER.get()), List.of(QMItems.PHOTOELECTRIC_CELL.get()),
                        List.of(QMItems.SPIN_DETECTOR.get()), List.of(QMItems.MEASUREMENT_CHAMBER.get()), List.of(QMItems.SINGLE_PHOTON_DETECTOR.get())),
                QMItems.RESEARCH_PAPER.get(), List.of(List.of(QMItems.RESEARCH_STATION.get(), Items.PAPER)));
    }

    /** Each entry is a group of which any one item will do. */
    private static List<String> missingHardware(ResearchDefinition definition, Set<Item> obtainable) {
        return hardware(definition).stream()
                .filter(group -> group.stream().noneMatch(obtainable::contains))
                .map(group -> group.stream().map(item -> BuiltInRegistries.ITEM.getKey(item).toString()).sorted().collect(Collectors.joining(" or ")))
                .toList();
    }

    private static List<Set<Item>> hardware(ResearchDefinition definition) {
        List<Set<Item>> needs = new ArrayList<>();
        needs.add(Set.of(QMItems.RESEARCH_STATION.get()));
        needs.add(Set.of(QMItems.BASIC_GENERATOR.get()));
        for (ExperimentCriterion criterion : definition.criteria()) {
            switch (criterion) {
                case DoubleSlitCriterion doubleSlit -> {
                    needs.add(doubleSlit.particle()
                            .map(particle -> Set.of(source(particle)))
                            .orElseGet(() -> Set.of(QMItems.LASER_EMITTER.get(), QMItems.ELECTRON_GUN.get())));
                    needs.add(Set.of(QMItems.SLIT_PLATE.get()));
                    needs.add(Set.of(QMItems.DETECTION_SCREEN.get()));
                    needs.add(Set.of(QMItems.QUANTUM_ANALYZER.get()));
                    if (doubleSlit.whichPath().orElse(false)) {
                        needs.add(Set.of(QMItems.WHICH_PATH_DETECTOR.get()));
                    }
                }
                case PhotoelectricCriterion photoelectric -> {
                    needs.add(Set.of(QMItems.LIGHT_SOURCE.get()));
                    needs.add(Set.of(QMItems.PHOTOELECTRIC_CELL.get()));
                }
                case SternGerlachCriterion sternGerlach -> {
                    needs.add(Set.of(QMItems.ATOM_OVEN.get()));
                    needs.add(Set.of(QMItems.STERN_GERLACH_MAGNET.get()));
                    needs.add(Set.of(QMItems.SPIN_DETECTOR.get()));
                }
                case QubitMeasurementCriterion qubitMeasurement -> {
                    needs.add(Set.of(QMItems.QUBIT_CELL.get()));
                    needs.add(Set.of(QMItems.QUBIT_GENERATOR.get()));
                    needs.add(Set.of(QMItems.GATE_STATION.get()));
                    needs.add(Set.of(QMItems.MEASUREMENT_CHAMBER.get()));
                }
                case InterferometerCriterion interferometer -> {
                    needs.add(Set.of(QMItems.LASER_EMITTER.get()));
                    needs.add(Set.of(QMItems.BEAM_SPLITTER.get()));
                    needs.add(Set.of(QMItems.MIRROR.get()));
                    needs.add(Set.of(QMItems.SINGLE_PHOTON_DETECTOR.get()));
                    // A which-path mark is a Wave Plate in one arm; an eraser is a Polarizer on every output.
                    if (interferometer.distinguishability().min().filter(min -> min > 0).isPresent()) {
                        needs.add(Set.of(QMItems.WAVE_PLATE.get()));
                    }
                    if (interferometer.eraser().orElse(false)) {
                        needs.add(Set.of(QMItems.POLARIZER.get()));
                    }
                }
            }
        }
        return needs;
    }

    private static Item source(BeamParticle particle) {
        return switch (particle) {
            case PHOTON -> QMItems.LASER_EMITTER.get();
            case ELECTRON -> QMItems.ELECTRON_GUN.get();
        };
    }
}
