package qmech.common.registries;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.guide.LaboratoryManualItem;
import qmech.common.qubit.QubitCartridgeItem;
import qmech.common.qubit.QubitCellItem;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchPaperItem;
import qmech.common.scanner.QuantumScannerItem;

public final class QMItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(QuantumMechanics.MODID);

    public static final DeferredItem<LaboratoryManualItem> LABORATORY_MANUAL = ITEMS.registerItem("laboratory_manual", LaboratoryManualItem::new,
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<BlockItem> LABORATORY_WORKBENCH = ITEMS.registerSimpleBlockItem(QMBlocks.LABORATORY_WORKBENCH);
    public static final DeferredItem<BlockItem> RESEARCH_STATION = ITEMS.registerSimpleBlockItem(QMBlocks.RESEARCH_STATION);
    public static final DeferredItem<BlockItem> MINERAL_DIGESTER = ITEMS.registerSimpleBlockItem(QMBlocks.MINERAL_DIGESTER);
    public static final DeferredItem<BlockItem> BASIC_GENERATOR = ITEMS.registerSimpleBlockItem(QMBlocks.BASIC_GENERATOR);
    public static final DeferredItem<BlockItem> LIGHT_SOURCE = ITEMS.registerSimpleBlockItem(QMBlocks.LIGHT_SOURCE);
    public static final DeferredItem<BlockItem> PHOTOELECTRIC_CELL = ITEMS.registerSimpleBlockItem(QMBlocks.PHOTOELECTRIC_CELL);
    public static final DeferredItem<BlockItem> LASER_EMITTER = ITEMS.registerSimpleBlockItem(QMBlocks.LASER_EMITTER);
    public static final DeferredItem<BlockItem> ELECTRON_GUN = ITEMS.registerSimpleBlockItem(QMBlocks.ELECTRON_GUN);
    public static final DeferredItem<BlockItem> SLIT_PLATE = ITEMS.registerSimpleBlockItem(QMBlocks.SLIT_PLATE);
    public static final DeferredItem<BlockItem> WHICH_PATH_DETECTOR = ITEMS.registerSimpleBlockItem(QMBlocks.WHICH_PATH_DETECTOR);
    public static final DeferredItem<BlockItem> DETECTION_SCREEN = ITEMS.registerSimpleBlockItem(QMBlocks.DETECTION_SCREEN);
    public static final DeferredItem<BlockItem> QUANTUM_ANALYZER = ITEMS.registerSimpleBlockItem(QMBlocks.QUANTUM_ANALYZER);
    public static final DeferredItem<BlockItem> ATOM_OVEN = ITEMS.registerSimpleBlockItem(QMBlocks.ATOM_OVEN);
    public static final DeferredItem<BlockItem> STERN_GERLACH_MAGNET = ITEMS.registerSimpleBlockItem(QMBlocks.STERN_GERLACH_MAGNET);
    public static final DeferredItem<BlockItem> SPIN_DETECTOR = ITEMS.registerSimpleBlockItem(QMBlocks.SPIN_DETECTOR);
    public static final DeferredItem<BlockItem> MIRROR = ITEMS.registerSimpleBlockItem(QMBlocks.MIRROR);
    public static final DeferredItem<BlockItem> BEAM_SPLITTER = ITEMS.registerSimpleBlockItem(QMBlocks.BEAM_SPLITTER);
    public static final DeferredItem<BlockItem> PHASE_SHIFTER = ITEMS.registerSimpleBlockItem(QMBlocks.PHASE_SHIFTER);
    public static final DeferredItem<BlockItem> POLARIZER = ITEMS.registerSimpleBlockItem(QMBlocks.POLARIZER);
    public static final DeferredItem<BlockItem> WAVE_PLATE = ITEMS.registerSimpleBlockItem(QMBlocks.WAVE_PLATE);
    public static final DeferredItem<BlockItem> SINGLE_PHOTON_DETECTOR = ITEMS.registerSimpleBlockItem(QMBlocks.SINGLE_PHOTON_DETECTOR);
    public static final DeferredItem<BlockItem> QUBIT_GENERATOR = ITEMS.registerSimpleBlockItem(QMBlocks.QUBIT_GENERATOR);
    public static final DeferredItem<BlockItem> GATE_STATION = ITEMS.registerSimpleBlockItem(QMBlocks.GATE_STATION);
    public static final DeferredItem<BlockItem> MEASUREMENT_CHAMBER = ITEMS.registerSimpleBlockItem(QMBlocks.MEASUREMENT_CHAMBER);
    public static final DeferredItem<BlockItem> BLOCH_VIEWER = ITEMS.registerSimpleBlockItem(QMBlocks.BLOCH_VIEWER);
    public static final DeferredItem<BlockItem> QUBIT_STORAGE = ITEMS.registerSimpleBlockItem(QMBlocks.QUBIT_STORAGE);
    public static final DeferredItem<BlockItem> SCANNER_DOCK = ITEMS.registerSimpleBlockItem(QMBlocks.SCANNER_DOCK);
    public static final DeferredItem<BlockItem> CRYOCOOLER = ITEMS.registerSimpleBlockItem(QMBlocks.CRYOCOOLER);
    public static final DeferredItem<BlockItem> DECOHERENCE_SHIELD = ITEMS.registerSimpleBlockItem(QMBlocks.DECOHERENCE_SHIELD);
    public static final DeferredItem<BlockItem> CRYOSTAT_CASING = ITEMS.registerSimpleBlockItem(QMBlocks.CRYOSTAT_CASING);
    public static final DeferredItem<BlockItem> CRYOSTAT_PORT = ITEMS.registerSimpleBlockItem(QMBlocks.CRYOSTAT_PORT);
    public static final DeferredItem<BlockItem> MIXING_CHAMBER = ITEMS.registerSimpleBlockItem(QMBlocks.MIXING_CHAMBER);
    public static final DeferredItem<BlockItem> DILUTION_REFRIGERATOR = ITEMS.registerSimpleBlockItem(QMBlocks.DILUTION_REFRIGERATOR);
    public static final DeferredItem<BlockItem> ENTANGLEMENT_SOURCE = ITEMS.registerSimpleBlockItem(QMBlocks.ENTANGLEMENT_SOURCE);
    public static final DeferredItem<BlockItem> BELL_TEST_APPARATUS = ITEMS.registerSimpleBlockItem(QMBlocks.BELL_TEST_APPARATUS);
    public static final DeferredItem<BlockItem> PHOTONIC_GENERATOR = ITEMS.registerSimpleBlockItem(QMBlocks.PHOTONIC_GENERATOR);
    public static final DeferredItem<BlockItem> POWER_LASER = ITEMS.registerSimpleBlockItem(QMBlocks.POWER_LASER);
    public static final DeferredItem<BlockItem> COPPER_CABLE = ITEMS.registerSimpleBlockItem(QMBlocks.COPPER_CABLE);
    public static final DeferredItem<BlockItem> NIOBIUM_CABLE = ITEMS.registerSimpleBlockItem(QMBlocks.NIOBIUM_CABLE);
    public static final DeferredItem<BlockItem> LAB_TILE = ITEMS.registerSimpleBlockItem(QMBlocks.LAB_TILE);
    public static final DeferredItem<BlockItem> NIOBIUM_ORE = ITEMS.registerSimpleBlockItem(QMBlocks.NIOBIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_NIOBIUM_ORE = ITEMS.registerSimpleBlockItem(QMBlocks.DEEPSLATE_NIOBIUM_ORE);
    public static final DeferredItem<BlockItem> MONAZITE_ORE = ITEMS.registerSimpleBlockItem(QMBlocks.MONAZITE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_MONAZITE_ORE = ITEMS.registerSimpleBlockItem(QMBlocks.DEEPSLATE_MONAZITE_ORE);
    public static final DeferredItem<BlockItem> NIOBIUM_BLOCK = ITEMS.registerSimpleBlockItem(QMBlocks.NIOBIUM_BLOCK);
    public static final DeferredItem<BlockItem> RAW_NIOBIUM_BLOCK = ITEMS.registerSimpleBlockItem(QMBlocks.RAW_NIOBIUM_BLOCK);
    public static final DeferredItem<BlockItem> RAW_MONAZITE_BLOCK = ITEMS.registerSimpleBlockItem(QMBlocks.RAW_MONAZITE_BLOCK);

    public static final DeferredItem<Item> RAW_NIOBIUM = ITEMS.registerSimpleItem("raw_niobium");
    public static final DeferredItem<Item> NIOBIUM_INGOT = ITEMS.registerSimpleItem("niobium_ingot");
    public static final DeferredItem<Item> NIOBIUM_DUST = ITEMS.registerSimpleItem("niobium_dust");
    public static final DeferredItem<Item> SILICON = ITEMS.registerSimpleItem("silicon");
    public static final DeferredItem<Item> RAW_MONAZITE = ITEMS.registerSimpleItem("raw_monazite");
    public static final DeferredItem<Item> MONAZITE_DUST = ITEMS.registerSimpleItem("monazite_dust");
    public static final DeferredItem<Item> RARE_EARTH_OXIDE = ITEMS.registerSimpleItem("rare_earth_oxide");
    public static final DeferredItem<Item> GAS_CANISTER = ITEMS.registerSimpleItem("gas_canister", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> HELIUM_CANISTER = ITEMS.registerSimpleItem("helium_canister", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SELENIUM = ITEMS.registerSimpleItem("selenium");
    public static final DeferredItem<Item> SILICON_SOLAR_CELL = ITEMS.registerSimpleItem("silicon_solar_cell");
    public static final DeferredItem<Item> SELENIUM_SOLAR_CELL = ITEMS.registerSimpleItem("selenium_solar_cell");

    public static final DeferredItem<QubitCellItem> QUBIT_CELL = ITEMS.registerItem("qubit_cell", QubitCellItem::new, new Item.Properties().stacksTo(QubitCellItem.EMPTY_STACK));
    public static final DeferredItem<QubitCartridgeItem> QUBIT_CARTRIDGE = ITEMS.registerItem("qubit_cartridge", QubitCartridgeItem::new,
            new Item.Properties().stacksTo(QubitCellItem.EMPTY_STACK));
    public static final DeferredItem<QuantumScannerItem> QUANTUM_SCANNER = ITEMS.registerItem("quantum_scanner", QuantumScannerItem::new,
            new Item.Properties().stacksTo(1));

    /** Each one is a record of its own, so they don't stack. */
    public static final DeferredItem<ResearchDataItem> RESEARCH_DATA = ITEMS.registerItem("research_data", ResearchDataItem::new,
            new Item.Properties().stacksTo(1));
    public static final DeferredItem<ResearchPaperItem> RESEARCH_PAPER = ITEMS.registerItem("research_paper", ResearchPaperItem::new,
            new Item.Properties().stacksTo(16));

    private QMItems() {
    }
}
