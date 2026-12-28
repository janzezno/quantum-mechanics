package qmech.common.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.beamline.AtomOvenBlockEntity;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.ElectronGunBlockEntity;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.LightSourceBlockEntity;
import qmech.common.beamline.PhaseShifterBlockEntity;
import qmech.common.beamline.PhotoelectricCellBlockEntity;
import qmech.common.beamline.PolarizerBlockEntity;
import qmech.common.beamline.PowerLaserBlockEntity;
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;
import qmech.common.beamline.SlitPlateBlockEntity;
import qmech.common.beamline.SpinDetectorBlockEntity;
import qmech.common.beamline.SternGerlachMagnetBlockEntity;
import qmech.common.beamline.WavePlateBlockEntity;
import qmech.common.beamline.WhichPathDetectorBlockEntity;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.energy.PhotonicGeneratorBlockEntity;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.environment.CryostatPortBlockEntity;
import qmech.common.environment.DilutionRefrigeratorBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.materials.MineralDigesterBlockEntity;
import qmech.common.qubit.BellTestApparatusBlockEntity;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.common.qubit.EntanglementSourceBlockEntity;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.scanner.ScannerDockBlockEntity;

public final class QMBlockEntityTypes {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, QuantumMechanics.MODID);

    // BlockEntityType.Builder.build takes a datafixer type; mods have none and pass null.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicGeneratorBlockEntity>> BASIC_GENERATOR = BLOCK_ENTITY_TYPES.register(
            "basic_generator", () -> BlockEntityType.Builder.of(BasicGeneratorBlockEntity::new, QMBlocks.BASIC_GENERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LaboratoryWorkbenchBlockEntity>> LABORATORY_WORKBENCH = BLOCK_ENTITY_TYPES.register(
            "laboratory_workbench", () -> BlockEntityType.Builder.of(LaboratoryWorkbenchBlockEntity::new, QMBlocks.LABORATORY_WORKBENCH.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MineralDigesterBlockEntity>> MINERAL_DIGESTER = BLOCK_ENTITY_TYPES.register(
            "mineral_digester", () -> BlockEntityType.Builder.of(MineralDigesterBlockEntity::new, QMBlocks.MINERAL_DIGESTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResearchStationBlockEntity>> RESEARCH_STATION = BLOCK_ENTITY_TYPES.register(
            "research_station", () -> BlockEntityType.Builder.of(ResearchStationBlockEntity::new, QMBlocks.RESEARCH_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LightSourceBlockEntity>> LIGHT_SOURCE = BLOCK_ENTITY_TYPES.register(
            "light_source", () -> BlockEntityType.Builder.of(LightSourceBlockEntity::new, QMBlocks.LIGHT_SOURCE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhotoelectricCellBlockEntity>> PHOTOELECTRIC_CELL = BLOCK_ENTITY_TYPES.register(
            "photoelectric_cell", () -> BlockEntityType.Builder.of(PhotoelectricCellBlockEntity::new, QMBlocks.PHOTOELECTRIC_CELL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LaserEmitterBlockEntity>> LASER_EMITTER = BLOCK_ENTITY_TYPES.register(
            "laser_emitter", () -> BlockEntityType.Builder.of(LaserEmitterBlockEntity::new, QMBlocks.LASER_EMITTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectronGunBlockEntity>> ELECTRON_GUN = BLOCK_ENTITY_TYPES.register(
            "electron_gun", () -> BlockEntityType.Builder.of(ElectronGunBlockEntity::new, QMBlocks.ELECTRON_GUN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SlitPlateBlockEntity>> SLIT_PLATE = BLOCK_ENTITY_TYPES.register(
            "slit_plate", () -> BlockEntityType.Builder.of(SlitPlateBlockEntity::new, QMBlocks.SLIT_PLATE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WhichPathDetectorBlockEntity>> WHICH_PATH_DETECTOR = BLOCK_ENTITY_TYPES.register(
            "which_path_detector", () -> BlockEntityType.Builder.of(WhichPathDetectorBlockEntity::new, QMBlocks.WHICH_PATH_DETECTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DetectionScreenBlockEntity>> DETECTION_SCREEN = BLOCK_ENTITY_TYPES.register(
            "detection_screen", () -> BlockEntityType.Builder.of(DetectionScreenBlockEntity::new, QMBlocks.DETECTION_SCREEN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AtomOvenBlockEntity>> ATOM_OVEN = BLOCK_ENTITY_TYPES.register(
            "atom_oven", () -> BlockEntityType.Builder.of(AtomOvenBlockEntity::new, QMBlocks.ATOM_OVEN.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SternGerlachMagnetBlockEntity>> STERN_GERLACH_MAGNET = BLOCK_ENTITY_TYPES.register(
            "stern_gerlach_magnet", () -> BlockEntityType.Builder.of(SternGerlachMagnetBlockEntity::new, QMBlocks.STERN_GERLACH_MAGNET.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpinDetectorBlockEntity>> SPIN_DETECTOR = BLOCK_ENTITY_TYPES.register(
            "spin_detector", () -> BlockEntityType.Builder.of(SpinDetectorBlockEntity::new, QMBlocks.SPIN_DETECTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhaseShifterBlockEntity>> PHASE_SHIFTER =
            BLOCK_ENTITY_TYPES.register("phase_shifter", () -> BlockEntityType.Builder.of(PhaseShifterBlockEntity::new,
                    QMBlocks.PHASE_SHIFTER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PolarizerBlockEntity>> POLARIZER =
            BLOCK_ENTITY_TYPES.register("polarizer", () -> BlockEntityType.Builder.of(PolarizerBlockEntity::new,
                    QMBlocks.POLARIZER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WavePlateBlockEntity>> WAVE_PLATE =
            BLOCK_ENTITY_TYPES.register("wave_plate", () -> BlockEntityType.Builder.of(WavePlateBlockEntity::new,
                    QMBlocks.WAVE_PLATE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SinglePhotonDetectorBlockEntity>> SINGLE_PHOTON_DETECTOR =
            BLOCK_ENTITY_TYPES.register("single_photon_detector", () -> BlockEntityType.Builder.of(SinglePhotonDetectorBlockEntity::new,
                    QMBlocks.SINGLE_PHOTON_DETECTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QubitGeneratorBlockEntity>> QUBIT_GENERATOR = BLOCK_ENTITY_TYPES.register(
            "qubit_generator", () -> BlockEntityType.Builder.of(QubitGeneratorBlockEntity::new, QMBlocks.QUBIT_GENERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GateStationBlockEntity>> GATE_STATION = BLOCK_ENTITY_TYPES.register(
            "gate_station", () -> BlockEntityType.Builder.of(GateStationBlockEntity::new, QMBlocks.GATE_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MeasurementChamberBlockEntity>> MEASUREMENT_CHAMBER = BLOCK_ENTITY_TYPES.register(
            "measurement_chamber", () -> BlockEntityType.Builder.of(MeasurementChamberBlockEntity::new, QMBlocks.MEASUREMENT_CHAMBER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlochViewerBlockEntity>> BLOCH_VIEWER = BLOCK_ENTITY_TYPES.register(
            "bloch_viewer", () -> BlockEntityType.Builder.of(BlochViewerBlockEntity::new, QMBlocks.BLOCH_VIEWER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QubitStorageBlockEntity>> QUBIT_STORAGE = BLOCK_ENTITY_TYPES.register(
            "qubit_storage", () -> BlockEntityType.Builder.of(QubitStorageBlockEntity::new, QMBlocks.QUBIT_STORAGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ScannerDockBlockEntity>> SCANNER_DOCK = BLOCK_ENTITY_TYPES.register(
            "scanner_dock", () -> BlockEntityType.Builder.of(ScannerDockBlockEntity::new, QMBlocks.SCANNER_DOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CryocoolerBlockEntity>> CRYOCOOLER = BLOCK_ENTITY_TYPES.register(
            "cryocooler", () -> BlockEntityType.Builder.of(CryocoolerBlockEntity::new, QMBlocks.CRYOCOOLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CryostatPortBlockEntity>> CRYOSTAT_PORT = BLOCK_ENTITY_TYPES.register(
            "cryostat_port", () -> BlockEntityType.Builder.of(CryostatPortBlockEntity::new, QMBlocks.CRYOSTAT_PORT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DilutionRefrigeratorBlockEntity>> DILUTION_REFRIGERATOR = BLOCK_ENTITY_TYPES.register(
            "dilution_refrigerator", () -> BlockEntityType.Builder.of(DilutionRefrigeratorBlockEntity::new, QMBlocks.DILUTION_REFRIGERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EntanglementSourceBlockEntity>> ENTANGLEMENT_SOURCE = BLOCK_ENTITY_TYPES.register(
            "entanglement_source", () -> BlockEntityType.Builder.of(EntanglementSourceBlockEntity::new, QMBlocks.ENTANGLEMENT_SOURCE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BellTestApparatusBlockEntity>> BELL_TEST_APPARATUS = BLOCK_ENTITY_TYPES.register(
            "bell_test_apparatus", () -> BlockEntityType.Builder.of(BellTestApparatusBlockEntity::new, QMBlocks.BELL_TEST_APPARATUS.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhotonicGeneratorBlockEntity>> PHOTONIC_GENERATOR = BLOCK_ENTITY_TYPES.register(
            "photonic_generator", () -> BlockEntityType.Builder.of(PhotonicGeneratorBlockEntity::new, QMBlocks.PHOTONIC_GENERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerLaserBlockEntity>> POWER_LASER = BLOCK_ENTITY_TYPES.register(
            "power_laser", () -> BlockEntityType.Builder.of(PowerLaserBlockEntity::new, QMBlocks.POWER_LASER.get()).build(null));

    private QMBlockEntityTypes() {
    }
}
