package qmech.common.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.beamline.AtomOvenMenu;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSourceMenu;
import qmech.common.beamline.LightSourceMenu;
import qmech.common.beamline.PhaseShifterMenu;
import qmech.common.beamline.PhotoelectricCellMenu;
import qmech.common.beamline.PolarizerMenu;
import qmech.common.beamline.PowerLaserMenu;
import qmech.common.beamline.QuantumAnalyzerMenu;
import qmech.common.beamline.SinglePhotonDetectorMenu;
import qmech.common.beamline.SlitPlateMenu;
import qmech.common.beamline.SpinDetectorMenu;
import qmech.common.beamline.SternGerlachMagnetMenu;
import qmech.common.beamline.WavePlateMenu;
import qmech.common.beamline.WhichPathDetectorMenu;
import qmech.common.energy.BasicGeneratorMenu;
import qmech.common.energy.PhotonicGeneratorMenu;
import qmech.common.environment.CryocoolerMenu;
import qmech.common.environment.DilutionRefrigeratorMenu;
import qmech.common.laboratory.LaboratoryWorkbenchMenu;
import qmech.common.materials.MineralDigesterMenu;
import qmech.common.qubit.BellTestApparatusMenu;
import qmech.common.qubit.BlochViewerMenu;
import qmech.common.qubit.EntanglementSourceMenu;
import qmech.common.qubit.GateStationMenu;
import qmech.common.qubit.MeasurementChamberMenu;
import qmech.common.qubit.QubitGeneratorMenu;
import qmech.common.qubit.QubitStorageMenu;
import qmech.common.research.ResearchStationMenu;
import qmech.common.scanner.QuantumScannerMenu;
import qmech.common.scanner.ScannerDockMenu;

public final class QMMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, QuantumMechanics.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<BasicGeneratorMenu>> BASIC_GENERATOR = MENU_TYPES.register("basic_generator",
            () -> IMenuTypeExtension.create(BasicGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<LaboratoryWorkbenchMenu>> LABORATORY_WORKBENCH = MENU_TYPES.register("laboratory_workbench",
            () -> IMenuTypeExtension.create(LaboratoryWorkbenchMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MineralDigesterMenu>> MINERAL_DIGESTER = MENU_TYPES.register("mineral_digester",
            () -> IMenuTypeExtension.create(MineralDigesterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ResearchStationMenu>> RESEARCH_STATION = MENU_TYPES.register("research_station",
            () -> IMenuTypeExtension.create(ResearchStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<LightSourceMenu>> LIGHT_SOURCE = MENU_TYPES.register("light_source",
            () -> IMenuTypeExtension.create(LightSourceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PhotoelectricCellMenu>> PHOTOELECTRIC_CELL = MENU_TYPES.register("photoelectric_cell",
            () -> IMenuTypeExtension.create(PhotoelectricCellMenu::new));

    // The two beam sources share a menu class; each type tells the client which particle it shows.
    public static final DeferredHolder<MenuType<?>, MenuType<BeamSourceMenu>> LASER_EMITTER = MENU_TYPES.register("laser_emitter",
            () -> IMenuTypeExtension.create((containerId, inventory, extraData) -> new BeamSourceMenu(QMMenuTypes.LASER_EMITTER.get(), containerId,
                    BeamParticle.PHOTON)));

    public static final DeferredHolder<MenuType<?>, MenuType<BeamSourceMenu>> ELECTRON_GUN = MENU_TYPES.register("electron_gun",
            () -> IMenuTypeExtension.create((containerId, inventory, extraData) -> new BeamSourceMenu(QMMenuTypes.ELECTRON_GUN.get(), containerId,
                    BeamParticle.ELECTRON)));

    public static final DeferredHolder<MenuType<?>, MenuType<SlitPlateMenu>> SLIT_PLATE = MENU_TYPES.register("slit_plate",
            () -> IMenuTypeExtension.create(SlitPlateMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<WhichPathDetectorMenu>> WHICH_PATH_DETECTOR = MENU_TYPES.register("which_path_detector",
            () -> IMenuTypeExtension.create(WhichPathDetectorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<QuantumAnalyzerMenu>> QUANTUM_ANALYZER = MENU_TYPES.register("quantum_analyzer",
            () -> IMenuTypeExtension.create(QuantumAnalyzerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AtomOvenMenu>> ATOM_OVEN = MENU_TYPES.register("atom_oven",
            () -> IMenuTypeExtension.create(AtomOvenMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SternGerlachMagnetMenu>> STERN_GERLACH_MAGNET = MENU_TYPES.register("stern_gerlach_magnet",
            () -> IMenuTypeExtension.create(SternGerlachMagnetMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PhaseShifterMenu>> PHASE_SHIFTER = MENU_TYPES.register("phase_shifter",
            () -> IMenuTypeExtension.create(PhaseShifterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PolarizerMenu>> POLARIZER = MENU_TYPES.register("polarizer",
            () -> IMenuTypeExtension.create(PolarizerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<WavePlateMenu>> WAVE_PLATE = MENU_TYPES.register("wave_plate",
            () -> IMenuTypeExtension.create(WavePlateMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SinglePhotonDetectorMenu>> SINGLE_PHOTON_DETECTOR = MENU_TYPES.register("single_photon_detector",
            () -> IMenuTypeExtension.create(SinglePhotonDetectorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SpinDetectorMenu>> SPIN_DETECTOR = MENU_TYPES.register("spin_detector",
            () -> IMenuTypeExtension.create(SpinDetectorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<QubitGeneratorMenu>> QUBIT_GENERATOR = MENU_TYPES.register("qubit_generator",
            () -> IMenuTypeExtension.create(QubitGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<GateStationMenu>> GATE_STATION = MENU_TYPES.register("gate_station",
            () -> IMenuTypeExtension.create(GateStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MeasurementChamberMenu>> MEASUREMENT_CHAMBER = MENU_TYPES.register("measurement_chamber",
            () -> IMenuTypeExtension.create(MeasurementChamberMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<BlochViewerMenu>> BLOCH_VIEWER = MENU_TYPES.register("bloch_viewer",
            () -> IMenuTypeExtension.create(BlochViewerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<QubitStorageMenu>> QUBIT_STORAGE = MENU_TYPES.register("qubit_storage",
            () -> IMenuTypeExtension.create(QubitStorageMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ScannerDockMenu>> SCANNER_DOCK = MENU_TYPES.register("scanner_dock",
            () -> IMenuTypeExtension.create(ScannerDockMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<CryocoolerMenu>> CRYOCOOLER = MENU_TYPES.register("cryocooler",
            () -> IMenuTypeExtension.create(CryocoolerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<DilutionRefrigeratorMenu>> DILUTION_REFRIGERATOR = MENU_TYPES.register("dilution_refrigerator",
            () -> IMenuTypeExtension.create(DilutionRefrigeratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EntanglementSourceMenu>> ENTANGLEMENT_SOURCE = MENU_TYPES.register("entanglement_source",
            () -> IMenuTypeExtension.create(EntanglementSourceMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BellTestApparatusMenu>> BELL_TEST_APPARATUS = MENU_TYPES.register("bell_test_apparatus",
            () -> IMenuTypeExtension.create(BellTestApparatusMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PhotonicGeneratorMenu>> PHOTONIC_GENERATOR = MENU_TYPES.register("photonic_generator",
            () -> IMenuTypeExtension.create(PhotonicGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PowerLaserMenu>> POWER_LASER = MENU_TYPES.register("power_laser",
            () -> IMenuTypeExtension.create(PowerLaserMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<QuantumScannerMenu>> QUANTUM_SCANNER = MENU_TYPES.register("quantum_scanner",
            () -> IMenuTypeExtension.create(QuantumScannerMenu::new));

    private QMMenuTypes() {
    }
}
