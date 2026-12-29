package qmech.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;

public class QMLangProvider extends LanguageProvider {

    public QMLangProvider(PackOutput output) {
        super(output, QuantumMechanics.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        addBlock(QMBlocks.LAB_TILE, "Laboratory Tile");
        addBlock(QMBlocks.BASIC_GENERATOR, "Basic Generator");
        addBlock(QMBlocks.LABORATORY_WORKBENCH, "Laboratory Workbench");
        addBlock(QMBlocks.RESEARCH_STATION, "Research Station");
        addBlock(QMBlocks.MINERAL_DIGESTER, "Mineral Digester");
        addBlock(QMBlocks.LIGHT_SOURCE, "Light Source");
        addBlock(QMBlocks.PHOTOELECTRIC_CELL, "Photoelectric Cell");
        addBlock(QMBlocks.LASER_EMITTER, "Laser Emitter");
        addBlock(QMBlocks.ELECTRON_GUN, "Electron Gun");
        addBlock(QMBlocks.SLIT_PLATE, "Slit Plate");
        addBlock(QMBlocks.WHICH_PATH_DETECTOR, "Which-Path Detector");
        addBlock(QMBlocks.DETECTION_SCREEN, "Detection Screen");
        addBlock(QMBlocks.QUANTUM_ANALYZER, "Quantum Analyzer");
        addBlock(QMBlocks.ATOM_OVEN, "Atom Oven");
        addBlock(QMBlocks.STERN_GERLACH_MAGNET, "Stern–Gerlach Magnet");
        addBlock(QMBlocks.MIRROR, "Mirror");
        addBlock(QMBlocks.BEAM_SPLITTER, "Beam Splitter");
        addBlock(QMBlocks.PHASE_SHIFTER, "Phase Shifter");
        addBlock(QMBlocks.POLARIZER, "Polarizer");
        addBlock(QMBlocks.WAVE_PLATE, "Wave Plate");
        addBlock(QMBlocks.SINGLE_PHOTON_DETECTOR, "Single-Photon Detector");
        addBlock(QMBlocks.SPIN_DETECTOR, "Spin Detector");
        addBlock(QMBlocks.QUBIT_GENERATOR, "Qubit Generator");
        addBlock(QMBlocks.GATE_STATION, "Gate Station");
        addBlock(QMBlocks.MEASUREMENT_CHAMBER, "Measurement Chamber");
        addBlock(QMBlocks.BLOCH_VIEWER, "Bloch Viewer");
        addBlock(QMBlocks.QUBIT_STORAGE, "Qubit Storage");
        addBlock(QMBlocks.SCANNER_DOCK, "Scanner Dock");
        addBlock(QMBlocks.CRYOCOOLER, "Cryocooler");
        addBlock(QMBlocks.DECOHERENCE_SHIELD, "Decoherence Shield");
        addBlock(QMBlocks.CRYOSTAT_CASING, "Cryostat Casing");
        addBlock(QMBlocks.CRYOSTAT_PORT, "Cryostat Port");
        addBlock(QMBlocks.MIXING_CHAMBER, "Mixing Chamber");
        addBlock(QMBlocks.DILUTION_REFRIGERATOR, "Dilution Refrigerator");
        addBlock(QMBlocks.ENTANGLEMENT_SOURCE, "Entanglement Source");
        addBlock(QMBlocks.BELL_TEST_APPARATUS, "Bell Test Apparatus");
        addBlock(QMBlocks.PHOTONIC_GENERATOR, "Photonic Generator");
        addBlock(QMBlocks.POWER_LASER, "Power Laser");
        addBlock(QMBlocks.COPPER_CABLE, "Copper Cable");
        addBlock(QMBlocks.NIOBIUM_CABLE, "Niobium Cable");
        addBlock(QMBlocks.NIOBIUM_ORE, "Niobium Ore");
        addBlock(QMBlocks.DEEPSLATE_NIOBIUM_ORE, "Deepslate Niobium Ore");
        addBlock(QMBlocks.MONAZITE_ORE, "Monazite Ore");
        addBlock(QMBlocks.DEEPSLATE_MONAZITE_ORE, "Deepslate Monazite Ore");
        addBlock(QMBlocks.NIOBIUM_BLOCK, "Block of Niobium");
        addBlock(QMBlocks.RAW_NIOBIUM_BLOCK, "Block of Raw Niobium");
        addBlock(QMBlocks.RAW_MONAZITE_BLOCK, "Block of Raw Monazite");

        addItem(QMItems.LABORATORY_MANUAL, "Laboratory Manual");
        addItem(QMItems.RAW_NIOBIUM, "Raw Niobium");
        addItem(QMItems.NIOBIUM_INGOT, "Niobium Ingot");
        addItem(QMItems.NIOBIUM_DUST, "Niobium Dust");
        addItem(QMItems.SILICON, "Silicon");
        addItem(QMItems.RAW_MONAZITE, "Raw Monazite");
        addItem(QMItems.MONAZITE_DUST, "Monazite Dust");
        addItem(QMItems.RARE_EARTH_OXIDE, "Rare Earth Oxide");
        addItem(QMItems.GAS_CANISTER, "Gas Canister");
        addItem(QMItems.HELIUM_CANISTER, "Helium Canister");
        addItem(QMItems.SELENIUM, "Selenium");
        addItem(QMItems.SILICON_SOLAR_CELL, "Silicon Solar Cell");
        addItem(QMItems.SELENIUM_SOLAR_CELL, "Selenium Solar Cell");
        addItem(QMItems.RESEARCH_DATA, "Research Data");
        addItem(QMItems.QUBIT_CELL, "Qubit Cell");
        addItem(QMItems.QUBIT_CARTRIDGE, "Qubit Cartridge");
        addItem(QMItems.QUANTUM_SCANNER, "Quantum Scanner");
        addItem(QMItems.RESEARCH_PAPER, "Research Paper");

        QMResearchProvider.addTranslations(this);

        for (QMLang lang : QMLang.values()) {
            add(lang.key(), lang.englishText());
        }
    }
}
