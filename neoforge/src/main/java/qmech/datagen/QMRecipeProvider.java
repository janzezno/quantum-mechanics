package qmech.datagen;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.registries.DeferredItem;
import qmech.QuantumMechanics;
import qmech.common.QMTags;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.qubit.QubitCartridgeItem;
import qmech.common.qubit.QubitCellItem;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;

public class QMRecipeProvider extends RecipeProvider {

    public QMRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, QMBlocks.BASIC_GENERATOR)
                .pattern("III")
                .pattern("CFC")
                .pattern("IRI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('F', Tags.Items.PLAYER_WORKSTATIONS_FURNACES)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_furnace", has(Tags.Items.PLAYER_WORKSTATIONS_FURNACES))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, QMBlocks.COPPER_CABLE, 6)
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, QMBlocks.LABORATORY_WORKBENCH)
                .pattern("GGG")
                .pattern("ITI")
                .pattern("IRI")
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('T', Tags.Items.PLAYER_WORKSTATIONS_CRAFTING_TABLES)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_redstone", has(Tags.Items.DUSTS_REDSTONE))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, QMItems.LABORATORY_MANUAL)
                .requires(Items.BOOK)
                .requires(Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_book", has(Items.BOOK))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, QMBlocks.LAB_TILE, 4)
                .pattern("SS")
                .pattern("SS")
                .define('S', Items.SMOOTH_STONE)
                .unlockedBy("has_smooth_stone", has(Items.SMOOTH_STONE))
                .save(output);

        cookNiobium(output, "raw_niobium", QMTags.Items.RAW_MATERIALS_NIOBIUM);
        cookNiobium(output, "niobium_ore", QMTags.Items.ORES_NIOBIUM);
        cookNiobium(output, "niobium_dust", QMTags.Items.DUSTS_NIOBIUM);
        storageBlock(output, QMItems.NIOBIUM_INGOT, QMTags.Items.INGOTS_NIOBIUM, QMItems.NIOBIUM_BLOCK, QMTags.Items.STORAGE_BLOCKS_NIOBIUM);
        storageBlock(output, QMItems.RAW_NIOBIUM, QMTags.Items.RAW_MATERIALS_NIOBIUM, QMItems.RAW_NIOBIUM_BLOCK, QMTags.Items.STORAGE_BLOCKS_RAW_NIOBIUM);
        storageBlock(output, QMItems.RAW_MONAZITE, QMTags.Items.RAW_MATERIALS_MONAZITE, QMItems.RAW_MONAZITE_BLOCK, QMTags.Items.STORAGE_BLOCKS_RAW_MONAZITE);

        laboratory(output, "silicon_from_sand", new ItemStack(QMItems.SILICON.get()),
                SizedIngredient.of(Tags.Items.SANDS, 2), SizedIngredient.of(ItemTags.COALS, 1));
        laboratory(output, "silicon_from_quartz", new ItemStack(QMItems.SILICON.get(), 2),
                SizedIngredient.of(Tags.Items.GEMS_QUARTZ, 1), SizedIngredient.of(ItemTags.COALS, 1));

        laboratory(output, "mineral_digester", new ItemStack(QMBlocks.MINERAL_DIGESTER.get()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(Items.CAULDRON, 1),
                SizedIngredient.of(Tags.Items.PLAYER_WORKSTATIONS_FURNACES, 1),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 2), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 1));
        laboratory(output, "gas_canister", new ItemStack(QMItems.GAS_CANISTER.get(), 2),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 3), SizedIngredient.of(Tags.Items.INGOTS_COPPER, 1));
        output.accept(QuantumMechanics.rl("mineral_digesting/monazite"), new MineralDigestingRecipe(
                SizedIngredient.of(QMTags.Items.RAW_MATERIALS_MONAZITE, 4), Optional.of(SizedIngredient.of(QMTags.Items.GAS_CANISTERS, 1)),
                new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2), Optional.of(new ItemStack(QMItems.HELIUM_CANISTER.get())),
                MineralDigestingRecipe.DEFAULT_TIME, MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK), null);
        output.accept(QuantumMechanics.rl("mineral_digesting/monazite_dust"), new MineralDigestingRecipe(
                SizedIngredient.of(QMTags.Items.DUSTS_MONAZITE, 4), Optional.of(SizedIngredient.of(QMTags.Items.GAS_CANISTERS, 1)),
                new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2), Optional.of(new ItemStack(QMItems.HELIUM_CANISTER.get())),
                MineralDigestingRecipe.DEFAULT_TIME, MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK), null);

        output.accept(QuantumMechanics.rl("mineral_digesting/copper"), new MineralDigestingRecipe(
                SizedIngredient.of(Tags.Items.RAW_MATERIALS_COPPER, 4), Optional.empty(), new ItemStack(Items.COPPER_INGOT, 4),
                Optional.of(new ItemStack(QMItems.SELENIUM.get())), MineralDigestingRecipe.DEFAULT_TIME, MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK),
                null);

        laboratory(output, "research_station", new ItemStack(QMBlocks.RESEARCH_STATION.get()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(Items.BOOK, 1), SizedIngredient.of(QMTags.Items.SILICON, 2),
                SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1));

        laboratory(output, "light_source", new ItemStack(QMBlocks.LIGHT_SOURCE.get()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 1),
                SizedIngredient.of(Items.LANTERN, 1), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 1));
        laboratory(output, "photoelectric_cell", new ItemStack(QMBlocks.PHOTOELECTRIC_CELL.get()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 2),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 2), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 1),
                SizedIngredient.of(QMTags.Items.SILICON, 1));

        Optional<ResourceLocation> photoelectric = Optional.of(QMResearch.PHOTOELECTRIC_EFFECT.location());
        laboratory(output, "laser_emitter", new ItemStack(QMBlocks.LASER_EMITTER.get()), photoelectric,
                SizedIngredient.of(QMBlocks.LIGHT_SOURCE.get(), 1), SizedIngredient.of(Tags.Items.GEMS_LAPIS, 2), SizedIngredient.of(QMTags.Items.SILICON, 1));
        laboratory(output, "photonic_generator", new ItemStack(QMBlocks.PHOTONIC_GENERATOR.get()), photoelectric,
                SizedIngredient.of(QMBlocks.PHOTOELECTRIC_CELL.get(), 1), SizedIngredient.of(Tags.Items.INGOTS_IRON, 2));
        laboratory(output, "silicon_solar_cell", new ItemStack(QMItems.SILICON_SOLAR_CELL.get()), photoelectric,
                SizedIngredient.of(QMTags.Items.SILICON, 2), SizedIngredient.of(Tags.Items.INGOTS_COPPER, 1),
                SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1));
        laboratory(output, "selenium_solar_cell", new ItemStack(QMItems.SELENIUM_SOLAR_CELL.get()), photoelectric,
                SizedIngredient.of(QMItems.SELENIUM.get(), 2), SizedIngredient.of(Tags.Items.INGOTS_IRON, 1),
                SizedIngredient.of(Tags.Items.NUGGETS_GOLD, 1), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1));
        laboratory(output, "power_laser", new ItemStack(QMBlocks.POWER_LASER.get()), Optional.of(QMResearch.WAVE_PARTICLE_DUALITY.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(Tags.Items.INGOTS_COPPER, 2),
                SizedIngredient.of(QMTags.Items.SILICON, 2), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2),
                SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 1));
        laboratory(output, "electron_gun", new ItemStack(QMBlocks.ELECTRON_GUN.get()), Optional.of(QMResearch.WAVE_PARTICLE_DUALITY.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 2), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2),
                SizedIngredient.of(QMTags.Items.SILICON, 1));
        laboratory(output, "slit_plate", new ItemStack(QMBlocks.SLIT_PLATE.get()), photoelectric,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 1));
        laboratory(output, "which_path_detector", new ItemStack(QMBlocks.WHICH_PATH_DETECTOR.get()), photoelectric,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 3), SizedIngredient.of(QMTags.Items.SILICON, 2),
                SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 1), SizedIngredient.of(Items.COMPARATOR, 1));
        laboratory(output, "detection_screen", new ItemStack(QMBlocks.DETECTION_SCREEN.get()), photoelectric,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 2),
                SizedIngredient.of(Tags.Items.DUSTS_GLOWSTONE, 2), SizedIngredient.of(QMTags.Items.SILICON, 1));
        laboratory(output, "quantum_analyzer", new ItemStack(QMBlocks.QUANTUM_ANALYZER.get()), photoelectric,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.SILICON, 2),
                SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2), SizedIngredient.of(Items.COMPARATOR, 1),
                SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1));

        sternGerlach(output);
        interferometers(output);
        polarization(output);
        qubits(output);
        refrigerator(output);
    }

    /** Like vanilla's {@code nineBlockStorageRecipes}, but by tag, so another mod's niobium packs too. */
    private static void storageBlock(RecipeOutput output, DeferredItem<Item> item, TagKey<Item> itemTag, DeferredItem<BlockItem> block,
            TagKey<Item> blockTag) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, block)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', itemTag)
                .unlockedBy("has_" + item.getId().getPath(), has(itemTag))
                .save(output, block.getId());
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, item, 9)
                .requires(blockTag)
                .unlockedBy("has_" + block.getId().getPath(), has(blockTag))
                .save(output, QuantumMechanics.rl(item.getId().getPath() + "_from_" + block.getId().getPath()));
    }

    private static void cookNiobium(RecipeOutput output, String sourceName, TagKey<Item> source) {
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(source), RecipeCategory.MISC, QMItems.NIOBIUM_INGOT, 0.7F, 200)
                .group("niobium_ingot")
                .unlockedBy("has_" + sourceName, has(source))
                .save(output, QuantumMechanics.rl("niobium_ingot_from_smelting_" + sourceName));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(source), RecipeCategory.MISC, QMItems.NIOBIUM_INGOT, 0.7F, 100)
                .group("niobium_ingot")
                .unlockedBy("has_" + sourceName, has(source))
                .save(output, QuantumMechanics.rl("niobium_ingot_from_blasting_" + sourceName));
    }

    private static void interferometers(RecipeOutput output) {
        Optional<ResourceLocation> matterWaves = Optional.of(QMResearch.MATTER_WAVES.location());
        laboratory(output, "mirror", new ItemStack(QMBlocks.MIRROR.get()), matterWaves,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1));
        laboratory(output, "beam_splitter", new ItemStack(QMBlocks.BEAM_SPLITTER.get()), matterWaves,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 2),
                SizedIngredient.of(Tags.Items.GEMS_AMETHYST, 1));
        laboratory(output, "phase_shifter", new ItemStack(QMBlocks.PHASE_SHIFTER.get()), matterWaves,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 1),
                SizedIngredient.of(QMTags.Items.SILICON, 1), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2));
        laboratory(output, "single_photon_detector", new ItemStack(QMBlocks.SINGLE_PHOTON_DETECTOR.get(), 2), matterWaves,
                SizedIngredient.of(QMBlocks.DETECTION_SCREEN.get(), 1), SizedIngredient.of(QMTags.Items.SILICON, 2), SizedIngredient.of(Items.COMPARATOR, 2));
    }

    private static void polarization(RecipeOutput output) {
        Optional<ResourceLocation> machZehnder = Optional.of(QMResearch.MACH_ZEHNDER.location());
        laboratory(output, "polarizer", new ItemStack(QMBlocks.POLARIZER.get()), machZehnder,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1),
                SizedIngredient.of(Items.IRON_BARS, 1));
        laboratory(output, "wave_plate", new ItemStack(QMBlocks.WAVE_PLATE.get()), machZehnder,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1),
                SizedIngredient.of(Tags.Items.GEMS_QUARTZ, 2));
    }

    private static void qubits(RecipeOutput output) {
        Optional<ResourceLocation> spin = Optional.of(QMResearch.SPIN.location());
        laboratory(output, "qubit_cell", new ItemStack(QMItems.QUBIT_CELL.get(), 4), spin,
                SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 1), SizedIngredient.of(QMTags.Items.SILICON, 1),
                SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1));
        laboratory(output, "qubit_generator", new ItemStack(QMBlocks.QUBIT_GENERATOR.get()), spin,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 2), SizedIngredient.of(QMTags.Items.SILICON, 2), SizedIngredient.of(Items.REPEATER, 1));
        laboratory(output, "gate_station", new ItemStack(QMBlocks.GATE_STATION.get()), spin,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Tags.Items.GEMS_AMETHYST, 2), SizedIngredient.of(QMTags.Items.SILICON, 2), SizedIngredient.of(Items.COMPARATOR, 1));
        laboratory(output, "measurement_chamber", new ItemStack(QMBlocks.MEASUREMENT_CHAMBER.get()), spin,
                SizedIngredient.of(QMBlocks.QUANTUM_ANALYZER.get(), 1), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 1), SizedIngredient.of(Items.OBSERVER, 1));
        laboratory(output, "bloch_viewer", new ItemStack(QMBlocks.BLOCH_VIEWER.get()), spin,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Tags.Items.GLASS_BLOCKS_COLORLESS, 2), SizedIngredient.of(QMTags.Items.SILICON, 2),
                SizedIngredient.of(Tags.Items.GEMS_AMETHYST, 1));
        laboratory(output, "qubit_storage", new ItemStack(QMBlocks.QUBIT_STORAGE.get()), Optional.of(QMResearch.SUPERPOSITION.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Tags.Items.CHESTS_WOODEN, 1), SizedIngredient.of(QMTags.Items.SILICON, 1));
        laboratory(output, "cryocooler", new ItemStack(QMBlocks.CRYOCOOLER.get()), Optional.of(QMResearch.SUPERPOSITION.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(QMItems.HELIUM_CANISTER.get(), 2), SizedIngredient.of(Tags.Items.INGOTS_COPPER, 2),
                SizedIngredient.of(Items.PISTON, 1));
        laboratory(output, "decoherence_shield", new ItemStack(QMBlocks.DECOHERENCE_SHIELD.get()), Optional.of(QMResearch.SUPERPOSITION.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(Tags.Items.INGOTS_COPPER, 4),
                SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 1));
        laboratory(output, "niobium_cable", new ItemStack(QMBlocks.NIOBIUM_CABLE.get(), 6), Optional.of(QMResearch.SUPERPOSITION.location()),
                SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 3));
        // Empty cells only: a plain ingredient ignores components and would use up prepared cells. Split by stack, so
        // that each ingredient fits the one slot a recipe viewer's transfer gives it.
        Ingredient emptyCells = DataComponentIngredient.of(true, QMItems.QUBIT_CELL.toStack());
        laboratory(output, "qubit_cartridge", new ItemStack(QMItems.QUBIT_CARTRIDGE.get()), Optional.of(QMResearch.SUPERPOSITION.location()),
                new SizedIngredient(emptyCells, QubitCellItem.EMPTY_STACK), new SizedIngredient(emptyCells, QubitCellItem.EMPTY_STACK),
                new SizedIngredient(emptyCells, QubitCartridgeItem.CELLS - 2 * QubitCellItem.EMPTY_STACK),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2));
        laboratory(output, "quantum_scanner", new ItemStack(QMItems.QUANTUM_SCANNER.get()), Optional.of(QMResearch.SUPERPOSITION.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 3), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Items.COMPASS, 1), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 4));
        laboratory(output, "scanner_dock", new ItemStack(QMBlocks.SCANNER_DOCK.get()), Optional.of(QMResearch.SUPERPOSITION.location()),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(Items.HOPPER, 1), SizedIngredient.of(QMTags.Items.SILICON, 1));
    }

    private static void refrigerator(RecipeOutput output) {
        Optional<ResourceLocation> sensing = Optional.of(QMResearch.SUPERPOSITION.location());
        laboratory(output, "cryostat_casing", new ItemStack(QMBlocks.CRYOSTAT_CASING.get(), 4), sensing,
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 1),
                SizedIngredient.of(QMBlocks.COPPER_CABLE.get(), 1));
        laboratory(output, "cryostat_port", new ItemStack(QMBlocks.CRYOSTAT_PORT.get(), 2), sensing,
                SizedIngredient.of(QMBlocks.CRYOSTAT_CASING.get(), 2), SizedIngredient.of(Items.HOPPER, 1), SizedIngredient.of(QMBlocks.COPPER_CABLE.get(), 1));
        laboratory(output, "mixing_chamber", new ItemStack(QMBlocks.MIXING_CHAMBER.get()), sensing,
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 4), SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2),
                SizedIngredient.of(QMItems.HELIUM_CANISTER.get(), 2));
        laboratory(output, "dilution_refrigerator", new ItemStack(QMBlocks.DILUTION_REFRIGERATOR.get()), sensing,
                SizedIngredient.of(QMBlocks.CRYOCOOLER.get(), 1), SizedIngredient.of(QMTags.Items.SILICON, 2), SizedIngredient.of(Items.COMPARATOR, 1));
        laboratory(output, "entanglement_source", new ItemStack(QMBlocks.ENTANGLEMENT_SOURCE.get()), sensing,
                SizedIngredient.of(QMBlocks.CRYOSTAT_CASING.get(), 1), SizedIngredient.of(QMBlocks.GATE_STATION.get(), 1),
                SizedIngredient.of(QMTags.Items.INGOTS_NIOBIUM, 2), SizedIngredient.of(QMTags.Items.SILICON, 2));
        laboratory(output, "bell_test_apparatus", new ItemStack(QMBlocks.BELL_TEST_APPARATUS.get()), sensing,
                SizedIngredient.of(QMBlocks.MEASUREMENT_CHAMBER.get(), 2), SizedIngredient.of(QMTags.Items.SILICON, 2),
                SizedIngredient.of(Items.COMPARATOR, 1));
    }

    private static void sternGerlach(RecipeOutput output) {
        Optional<ResourceLocation> matterWaves = Optional.of(QMResearch.MATTER_WAVES.location());
        laboratory(output, "atom_oven", new ItemStack(QMBlocks.ATOM_OVEN.get()), matterWaves,
                SizedIngredient.of(QMBlocks.ELECTRON_GUN.get(), 1), SizedIngredient.of(Tags.Items.PLAYER_WORKSTATIONS_FURNACES, 1));
        laboratory(output, "stern_gerlach_magnet", new ItemStack(QMBlocks.STERN_GERLACH_MAGNET.get()), matterWaves,
                SizedIngredient.of(QMBlocks.SLIT_PLATE.get(), 1), SizedIngredient.of(Tags.Items.INGOTS_IRON, 1),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 4), SizedIngredient.of(Tags.Items.DUSTS_REDSTONE, 2));
        laboratory(output, "spin_detector", new ItemStack(QMBlocks.SPIN_DETECTOR.get()), matterWaves,
                SizedIngredient.of(QMBlocks.WHICH_PATH_DETECTOR.get(), 1), SizedIngredient.of(Tags.Items.GLASS_PANES_COLORLESS, 1),
                SizedIngredient.of(Tags.Items.INGOTS_COPPER, 1));
    }

    private static void laboratory(RecipeOutput output, String name, ItemStack result, SizedIngredient... ingredients) {
        laboratory(output, name, result, Optional.empty(), ingredients);
    }

    /**
     * @param research the research the workbench's owner must have completed
     */
    private static void laboratory(RecipeOutput output, String name, ItemStack result, Optional<ResourceLocation> research,
            SizedIngredient... ingredients) {
        LaboratoryRecipe recipe = new LaboratoryRecipe(List.of(ingredients), result, LaboratoryRecipe.DEFAULT_TIME, LaboratoryRecipe.DEFAULT_ENERGY_PER_TICK,
                research);
        output.accept(QuantumMechanics.rl("laboratory/" + name), recipe, null);
    }
}
