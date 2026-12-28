package qmech.datagen;

import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;

public class QMBlockLootTables extends BlockLootSubProvider {

    public QMBlockLootTables(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        dropSelf(QMBlocks.LAB_TILE.get());
        // MachineBlock drops the contents.
        dropSelf(QMBlocks.BASIC_GENERATOR.get());
        dropSelf(QMBlocks.LABORATORY_WORKBENCH.get());
        dropSelf(QMBlocks.RESEARCH_STATION.get());
        dropSelf(QMBlocks.MINERAL_DIGESTER.get());
        dropSelf(QMBlocks.LIGHT_SOURCE.get());
        dropSelf(QMBlocks.LASER_EMITTER.get());
        dropSelf(QMBlocks.ELECTRON_GUN.get());
        dropSelf(QMBlocks.ATOM_OVEN.get());
        dropSelf(QMBlocks.QUBIT_GENERATOR.get());
        dropSelf(QMBlocks.GATE_STATION.get());
        dropSelf(QMBlocks.MEASUREMENT_CHAMBER.get());
        dropSelf(QMBlocks.BLOCH_VIEWER.get());
        dropSelf(QMBlocks.QUBIT_STORAGE.get());
        dropSelf(QMBlocks.SCANNER_DOCK.get());
        dropSelf(QMBlocks.CRYOCOOLER.get());
        dropSelf(QMBlocks.PHOTONIC_GENERATOR.get());
        dropSelf(QMBlocks.POWER_LASER.get());
        dropSelf(QMBlocks.COPPER_CABLE.get());
        dropSelf(QMBlocks.NIOBIUM_CABLE.get());
        dropSelf(QMBlocks.DECOHERENCE_SHIELD.get());
        dropSelf(QMBlocks.CRYOSTAT_CASING.get());
        dropSelf(QMBlocks.CRYOSTAT_PORT.get());
        dropSelf(QMBlocks.MIXING_CHAMBER.get());
        dropSelf(QMBlocks.DILUTION_REFRIGERATOR.get());
        dropSelf(QMBlocks.ENTANGLEMENT_SOURCE.get());
        dropSelf(QMBlocks.BELL_TEST_APPARATUS.get());
        dropSelf(QMBlocks.PHOTOELECTRIC_CELL.get());
        dropSelf(QMBlocks.SLIT_PLATE.get());
        dropSelf(QMBlocks.WHICH_PATH_DETECTOR.get());
        dropSelf(QMBlocks.DETECTION_SCREEN.get());
        dropSelf(QMBlocks.QUANTUM_ANALYZER.get());
        dropSelf(QMBlocks.STERN_GERLACH_MAGNET.get());
        dropSelf(QMBlocks.MIRROR.get());
        dropSelf(QMBlocks.BEAM_SPLITTER.get());
        dropSelf(QMBlocks.PHASE_SHIFTER.get());
        dropSelf(QMBlocks.POLARIZER.get());
        dropSelf(QMBlocks.WAVE_PLATE.get());
        dropSelf(QMBlocks.SINGLE_PHOTON_DETECTOR.get());
        dropSelf(QMBlocks.SPIN_DETECTOR.get());
        dropSelf(QMBlocks.NIOBIUM_BLOCK.get());
        dropSelf(QMBlocks.RAW_NIOBIUM_BLOCK.get());
        dropSelf(QMBlocks.RAW_MONAZITE_BLOCK.get());
        add(QMBlocks.NIOBIUM_ORE.get(), block -> createOreDrop(block, QMItems.RAW_NIOBIUM.get()));
        add(QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), block -> createOreDrop(block, QMItems.RAW_NIOBIUM.get()));
        add(QMBlocks.MONAZITE_ORE.get(), block -> createOreDrop(block, QMItems.RAW_MONAZITE.get()));
        add(QMBlocks.DEEPSLATE_MONAZITE_ORE.get(), block -> createOreDrop(block, QMItems.RAW_MONAZITE.get()));
    }

    // Datagen fails if a block has no loot table, so none can be forgotten.
    @Override
    protected Iterable<Block> getKnownBlocks() {
        return QMBlocks.BLOCKS.getEntries().stream().<Block>map(holder -> holder.get())::iterator;
    }
}
