package qmech.common.registries;

import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.beamline.AtomOvenBlock;
import qmech.common.beamline.DetectionScreenBlock;
import qmech.common.beamline.ElectronGunBlock;
import qmech.common.beamline.LaserEmitterBlock;
import qmech.common.beamline.LightSourceBlock;
import qmech.common.beamline.PhaseShifterBlock;
import qmech.common.beamline.PhotoelectricCellBlock;
import qmech.common.beamline.PolarizerBlock;
import qmech.common.beamline.PowerLaserBlock;
import qmech.common.beamline.QuantumAnalyzerBlock;
import qmech.common.beamline.ReflectorBlock;
import qmech.common.beamline.SinglePhotonDetectorBlock;
import qmech.common.beamline.SlitPlateBlock;
import qmech.common.beamline.SpinDetectorBlock;
import qmech.common.beamline.SternGerlachMagnetBlock;
import qmech.common.beamline.WavePlateBlock;
import qmech.common.beamline.WhichPathDetectorBlock;
import qmech.common.energy.BasicGeneratorBlock;
import qmech.common.energy.PhotonicGeneratorBlock;
import qmech.common.energy.cable.CableBlock;
import qmech.common.energy.cable.SuperconductingCableBlock;
import qmech.common.environment.CryocoolerBlock;
import qmech.common.environment.CryostatPartBlock;
import qmech.common.environment.CryostatPortBlock;
import qmech.common.environment.DilutionRefrigeratorBlock;
import qmech.common.laboratory.LaboratoryWorkbenchBlock;
import qmech.common.machine.MachineBlock;
import qmech.common.materials.MineralDigesterBlock;
import qmech.common.qubit.BellTestApparatusBlock;
import qmech.common.qubit.BlochViewerBlock;
import qmech.common.qubit.EntanglementSourceBlock;
import qmech.common.qubit.GateStationBlock;
import qmech.common.qubit.MeasurementChamberBlock;
import qmech.common.qubit.QubitGeneratorBlock;
import qmech.common.qubit.QubitStorageBlock;
import qmech.common.research.ResearchStationBlock;
import qmech.common.scanner.ScannerDockBlock;
import qmech.physics.electric.SuperconductingLine;

public final class QMBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(QuantumMechanics.MODID);

    public static final DeferredBlock<Block> LAB_TILE = BLOCKS.registerSimpleBlock("lab_tile", BlockBehaviour.Properties.of()
            .mapColor(MapColor.QUARTZ)
            .strength(1.5F, 6.0F)
            .sound(SoundType.STONE)
            .requiresCorrectToolForDrops());

    public static final DeferredBlock<BasicGeneratorBlock> BASIC_GENERATOR = BLOCKS.registerBlock("basic_generator", BasicGeneratorBlock::new,
            machineProperties().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 13 : 0));

    public static final DeferredBlock<LaboratoryWorkbenchBlock> LABORATORY_WORKBENCH = BLOCKS.registerBlock("laboratory_workbench",
            LaboratoryWorkbenchBlock::new, machineProperties());

    public static final DeferredBlock<MineralDigesterBlock> MINERAL_DIGESTER = BLOCKS.registerBlock("mineral_digester", MineralDigesterBlock::new,
            machineProperties());

    public static final DeferredBlock<ResearchStationBlock> RESEARCH_STATION = BLOCKS.registerBlock("research_station", ResearchStationBlock::new,
            machineProperties());

    public static final DeferredBlock<LightSourceBlock> LIGHT_SOURCE = BLOCKS.registerBlock("light_source", LightSourceBlock::new,
            machineProperties().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 12 : 0));

    public static final DeferredBlock<PhotoelectricCellBlock> PHOTOELECTRIC_CELL = BLOCKS.registerBlock("photoelectric_cell", PhotoelectricCellBlock::new,
            machineProperties());

    public static final DeferredBlock<LaserEmitterBlock> LASER_EMITTER = BLOCKS.registerBlock("laser_emitter", LaserEmitterBlock::new,
            machineProperties().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 7 : 0));

    public static final DeferredBlock<ElectronGunBlock> ELECTRON_GUN = BLOCKS.registerBlock("electron_gun", ElectronGunBlock::new,
            machineProperties().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 4 : 0));

    public static final DeferredBlock<SlitPlateBlock> SLIT_PLATE = BLOCKS.registerBlock("slit_plate", SlitPlateBlock::new,
            machineProperties().strength(2.0F, 6.0F).noOcclusion());

    public static final DeferredBlock<WhichPathDetectorBlock> WHICH_PATH_DETECTOR = BLOCKS.registerBlock("which_path_detector",
            WhichPathDetectorBlock::new, machineProperties());

    public static final DeferredBlock<DetectionScreenBlock> DETECTION_SCREEN = BLOCKS.registerBlock("detection_screen", DetectionScreenBlock::new,
            machineProperties());

    public static final DeferredBlock<QuantumAnalyzerBlock> QUANTUM_ANALYZER = BLOCKS.registerBlock("quantum_analyzer", QuantumAnalyzerBlock::new,
            machineProperties());

    public static final DeferredBlock<AtomOvenBlock> ATOM_OVEN = BLOCKS.registerBlock("atom_oven", AtomOvenBlock::new,
            machineProperties().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 6 : 0));

    public static final DeferredBlock<SternGerlachMagnetBlock> STERN_GERLACH_MAGNET = BLOCKS.registerBlock("stern_gerlach_magnet",
            SternGerlachMagnetBlock::new, machineProperties());

    public static final DeferredBlock<SpinDetectorBlock> SPIN_DETECTOR = BLOCKS.registerBlock("spin_detector", SpinDetectorBlock::new,
            machineProperties());

    public static final DeferredBlock<ReflectorBlock> MIRROR = BLOCKS.registerBlock("mirror",
            ReflectorBlock::new, machineProperties());

    public static final DeferredBlock<ReflectorBlock> BEAM_SPLITTER = BLOCKS.registerBlock("beam_splitter",
            ReflectorBlock::new, machineProperties());

    public static final DeferredBlock<PhaseShifterBlock> PHASE_SHIFTER = BLOCKS.registerBlock("phase_shifter",
            PhaseShifterBlock::new, machineProperties());

    public static final DeferredBlock<PolarizerBlock> POLARIZER = BLOCKS.registerBlock("polarizer",
            PolarizerBlock::new, machineProperties());

    public static final DeferredBlock<WavePlateBlock> WAVE_PLATE = BLOCKS.registerBlock("wave_plate",
            WavePlateBlock::new, machineProperties());

    public static final DeferredBlock<SinglePhotonDetectorBlock> SINGLE_PHOTON_DETECTOR = BLOCKS.registerBlock("single_photon_detector",
            SinglePhotonDetectorBlock::new, machineProperties());

    public static final DeferredBlock<QubitGeneratorBlock> QUBIT_GENERATOR = BLOCKS.registerBlock("qubit_generator", QubitGeneratorBlock::new,
            machineProperties());

    public static final DeferredBlock<GateStationBlock> GATE_STATION = BLOCKS.registerBlock("gate_station", GateStationBlock::new,
            machineProperties());

    public static final DeferredBlock<MeasurementChamberBlock> MEASUREMENT_CHAMBER = BLOCKS.registerBlock("measurement_chamber",
            MeasurementChamberBlock::new, machineProperties());

    public static final DeferredBlock<BlochViewerBlock> BLOCH_VIEWER = BLOCKS.registerBlock("bloch_viewer",
            BlochViewerBlock::new, machineProperties());

    public static final DeferredBlock<QubitStorageBlock> QUBIT_STORAGE = BLOCKS.registerBlock("qubit_storage",
            QubitStorageBlock::new, machineProperties());

    public static final DeferredBlock<ScannerDockBlock> SCANNER_DOCK = BLOCKS.registerBlock("scanner_dock",
            ScannerDockBlock::new, machineProperties());

    public static final DeferredBlock<CryocoolerBlock> CRYOCOOLER = BLOCKS.registerBlock("cryocooler", CryocoolerBlock::new, machineProperties());

    public static final DeferredBlock<Block> DECOHERENCE_SHIELD = BLOCKS.registerSimpleBlock("decoherence_shield", machineProperties());

    public static final DeferredBlock<CryostatPartBlock> CRYOSTAT_CASING = BLOCKS.registerBlock("cryostat_casing", CryostatPartBlock::new,
            machineProperties());

    public static final DeferredBlock<CryostatPortBlock> CRYOSTAT_PORT = BLOCKS.registerBlock("cryostat_port", CryostatPortBlock::new, machineProperties());

    public static final DeferredBlock<CryostatPartBlock> MIXING_CHAMBER = BLOCKS.registerBlock("mixing_chamber", CryostatPartBlock::new,
            machineProperties());

    public static final DeferredBlock<DilutionRefrigeratorBlock> DILUTION_REFRIGERATOR = BLOCKS.registerBlock("dilution_refrigerator",
            DilutionRefrigeratorBlock::new, machineProperties());

    public static final DeferredBlock<EntanglementSourceBlock> ENTANGLEMENT_SOURCE = BLOCKS.registerBlock("entanglement_source",
            EntanglementSourceBlock::new, machineProperties());
    public static final DeferredBlock<BellTestApparatusBlock> BELL_TEST_APPARATUS = BLOCKS.registerBlock("bell_test_apparatus",
            BellTestApparatusBlock::new, machineProperties());

    public static final DeferredBlock<PhotonicGeneratorBlock> PHOTONIC_GENERATOR = BLOCKS.registerBlock("photonic_generator", PhotonicGeneratorBlock::new,
            machineProperties());

    public static final DeferredBlock<PowerLaserBlock> POWER_LASER = BLOCKS.registerBlock("power_laser", PowerLaserBlock::new,
            machineProperties().lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 7 : 0));

    public static final DeferredBlock<CableBlock> COPPER_CABLE = BLOCKS.registerBlock("copper_cable",
            properties -> new CableBlock(CableBlock.COPPER_LOSS_PER_BLOCK, CableBlock.COPPER_RATING, properties),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(SoundType.COPPER).noOcclusion());

    public static final DeferredBlock<SuperconductingCableBlock> NIOBIUM_CABLE = BLOCKS.registerBlock("niobium_cable",
            properties -> new SuperconductingCableBlock(SuperconductingCableBlock.NIOBIUM_WARM_LOSS_PER_BLOCK, SuperconductingCableBlock.NIOBIUM_RATING,
                    SuperconductingLine.NIOBIUM_CRITICAL_TEMPERATURE, SuperconductingCableBlock.NIOBIUM_BLOCKS_PER_COLD_HEAD, properties),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5F).sound(SoundType.METAL).noOcclusion());

    public static final DeferredBlock<DropExperienceBlock> NIOBIUM_ORE = BLOCKS.registerBlock("niobium_ore",
            properties -> new DropExperienceBlock(ConstantInt.of(0), properties), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));

    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_NIOBIUM_ORE = BLOCKS.registerBlock("deepslate_niobium_ore",
            properties -> new DropExperienceBlock(ConstantInt.of(0), properties), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));

    public static final DeferredBlock<DropExperienceBlock> MONAZITE_ORE = BLOCKS.registerBlock("monazite_ore",
            properties -> new DropExperienceBlock(ConstantInt.of(0), properties), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));

    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_MONAZITE_ORE = BLOCKS.registerBlock("deepslate_monazite_ore",
            properties -> new DropExperienceBlock(ConstantInt.of(0), properties), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));

    public static final DeferredBlock<Block> NIOBIUM_BLOCK = BLOCKS.registerSimpleBlock("niobium_block", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));

    public static final DeferredBlock<Block> RAW_NIOBIUM_BLOCK = BLOCKS.registerSimpleBlock("raw_niobium_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK));

    public static final DeferredBlock<Block> RAW_MONAZITE_BLOCK = BLOCKS.registerSimpleBlock("raw_monazite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK));

    private QMBlocks() {
    }

    private static BlockBehaviour.Properties machineProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5F, 6.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }
}
