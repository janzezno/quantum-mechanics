package qmech.datagen;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMTags;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMScannerTargets;

public class QMBlockTagsProvider extends BlockTagsProvider {

    public QMBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, QuantumMechanics.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                QMBlocks.LAB_TILE.get(),
                QMBlocks.BASIC_GENERATOR.get(),
                QMBlocks.LABORATORY_WORKBENCH.get(),
                QMBlocks.RESEARCH_STATION.get(),
                QMBlocks.MINERAL_DIGESTER.get(),
                QMBlocks.LIGHT_SOURCE.get(),
                QMBlocks.PHOTOELECTRIC_CELL.get(),
                QMBlocks.LASER_EMITTER.get(),
                QMBlocks.ELECTRON_GUN.get(),
                QMBlocks.SLIT_PLATE.get(),
                QMBlocks.WHICH_PATH_DETECTOR.get(),
                QMBlocks.DETECTION_SCREEN.get(),
                QMBlocks.QUANTUM_ANALYZER.get(),
                QMBlocks.ATOM_OVEN.get(),
                QMBlocks.STERN_GERLACH_MAGNET.get(),
                QMBlocks.MIRROR.get(),
                QMBlocks.BEAM_SPLITTER.get(),
                QMBlocks.PHASE_SHIFTER.get(),
                QMBlocks.POLARIZER.get(),
                QMBlocks.WAVE_PLATE.get(),
                QMBlocks.SINGLE_PHOTON_DETECTOR.get(),
                QMBlocks.SPIN_DETECTOR.get(),
                QMBlocks.QUBIT_GENERATOR.get(),
                QMBlocks.GATE_STATION.get(),
                QMBlocks.MEASUREMENT_CHAMBER.get(),
                QMBlocks.BLOCH_VIEWER.get(),
                QMBlocks.QUBIT_STORAGE.get(),
                QMBlocks.SCANNER_DOCK.get(),
                QMBlocks.CRYOCOOLER.get(),
                QMBlocks.DECOHERENCE_SHIELD.get(),
                QMBlocks.CRYOSTAT_CASING.get(),
                QMBlocks.CRYOSTAT_PORT.get(),
                QMBlocks.MIXING_CHAMBER.get(),
                QMBlocks.DILUTION_REFRIGERATOR.get(),
                QMBlocks.ENTANGLEMENT_SOURCE.get(),
                QMBlocks.BELL_TEST_APPARATUS.get(),
                QMBlocks.PHOTONIC_GENERATOR.get(),
                QMBlocks.POWER_LASER.get(),
                QMBlocks.COPPER_CABLE.get(),
                QMBlocks.NIOBIUM_CABLE.get(),
                QMBlocks.NIOBIUM_ORE.get(),
                QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(),
                QMBlocks.MONAZITE_ORE.get(),
                QMBlocks.DEEPSLATE_MONAZITE_ORE.get(),
                QMBlocks.NIOBIUM_BLOCK.get(),
                QMBlocks.RAW_NIOBIUM_BLOCK.get(),
                QMBlocks.RAW_MONAZITE_BLOCK.get());
        tag(BlockTags.NEEDS_STONE_TOOL).add(QMBlocks.NIOBIUM_ORE.get(), QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), QMBlocks.MONAZITE_ORE.get(),
                QMBlocks.DEEPSLATE_MONAZITE_ORE.get(), QMBlocks.NIOBIUM_BLOCK.get(), QMBlocks.RAW_NIOBIUM_BLOCK.get(), QMBlocks.RAW_MONAZITE_BLOCK.get());

        tag(QMTags.Blocks.ORES_NIOBIUM).add(QMBlocks.NIOBIUM_ORE.get(), QMBlocks.DEEPSLATE_NIOBIUM_ORE.get());
        tag(QMTags.Blocks.ORES_MONAZITE).add(QMBlocks.MONAZITE_ORE.get(), QMBlocks.DEEPSLATE_MONAZITE_ORE.get());
        tag(Tags.Blocks.ORES).addTag(QMTags.Blocks.ORES_NIOBIUM).addTag(QMTags.Blocks.ORES_MONAZITE);
        tag(Tags.Blocks.ORES_IN_GROUND_STONE).add(QMBlocks.NIOBIUM_ORE.get(), QMBlocks.MONAZITE_ORE.get());
        tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE).add(QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), QMBlocks.DEEPSLATE_MONAZITE_ORE.get());
        tag(Tags.Blocks.ORE_RATES_SINGULAR).add(QMBlocks.NIOBIUM_ORE.get(), QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), QMBlocks.MONAZITE_ORE.get(),
                QMBlocks.DEEPSLATE_MONAZITE_ORE.get());

        tag(QMTags.Blocks.STORAGE_BLOCKS_NIOBIUM).add(QMBlocks.NIOBIUM_BLOCK.get());
        tag(QMTags.Blocks.STORAGE_BLOCKS_RAW_NIOBIUM).add(QMBlocks.RAW_NIOBIUM_BLOCK.get());
        tag(QMTags.Blocks.STORAGE_BLOCKS_RAW_MONAZITE).add(QMBlocks.RAW_MONAZITE_BLOCK.get());
        tag(Tags.Blocks.STORAGE_BLOCKS).addTag(QMTags.Blocks.STORAGE_BLOCKS_NIOBIUM).addTag(QMTags.Blocks.STORAGE_BLOCKS_RAW_NIOBIUM)
                .addTag(QMTags.Blocks.STORAGE_BLOCKS_RAW_MONAZITE);
        tag(BlockTags.BEACON_BASE_BLOCKS).add(QMBlocks.NIOBIUM_BLOCK.get());

        tag(QMTags.Blocks.BEAM_TRANSPARENT).addTag(Tags.Blocks.GLASS_BLOCKS_COLORLESS);
        tag(QMTags.Blocks.DECOHERENCE_SHIELDS).add(QMBlocks.DECOHERENCE_SHIELD.get());

        // Shipped empty, so each tag exists in every pack and the server doesn't warn about the ones no mod fills.
        QMScannerTargets.OTHER_MOD_ORES.forEach(material -> tag(QMScannerTargets.oreTag(material)));
    }
}
