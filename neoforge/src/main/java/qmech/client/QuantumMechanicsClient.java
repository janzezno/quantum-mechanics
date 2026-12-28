package qmech.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import qmech.QuantumMechanics;
import qmech.client.guide.QMGuide;
import qmech.client.render.BeamRenderer;
import qmech.client.render.BlochViewerRenderer;
import qmech.client.render.DetectionScreenRenderer;
import qmech.client.render.DetectionScreenTextures;
import qmech.client.screen.BellTestApparatusScreen;
import qmech.client.screen.AtomOvenScreen;
import qmech.client.screen.BasicGeneratorScreen;
import qmech.client.screen.BeamSourceScreen;
import qmech.client.screen.BlochViewerScreen;
import qmech.client.screen.CryocoolerScreen;
import qmech.client.screen.DilutionRefrigeratorScreen;
import qmech.client.screen.EntanglementSourceScreen;
import qmech.client.screen.GateStationScreen;
import qmech.client.screen.LaboratoryWorkbenchScreen;
import qmech.client.screen.LightSourceScreen;
import qmech.client.screen.MeasurementChamberScreen;
import qmech.client.screen.MineralDigesterScreen;
import qmech.client.screen.PhaseShifterScreen;
import qmech.client.screen.PhotoelectricCellScreen;
import qmech.client.screen.PhotonicGeneratorScreen;
import qmech.client.screen.PolarizerScreen;
import qmech.client.screen.PowerLaserScreen;
import qmech.client.screen.QuantumAnalyzerScreen;
import qmech.client.screen.QuantumScannerScreen;
import qmech.client.screen.QubitGeneratorScreen;
import qmech.client.screen.QubitStorageScreen;
import qmech.client.screen.ResearchStationScreen;
import qmech.client.screen.ScannerDockScreen;
import qmech.client.screen.SinglePhotonDetectorScreen;
import qmech.client.screen.SlitPlateScreen;
import qmech.client.screen.SpinDetectorScreen;
import qmech.client.screen.SternGerlachMagnetScreen;
import qmech.client.screen.WavePlateScreen;
import qmech.client.screen.WhichPathDetectorScreen;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMMenuTypes;
import qmech.common.research.ClientResearch;

@Mod(value = QuantumMechanics.MODID, dist = Dist.CLIENT)
public class QuantumMechanicsClient {

    public QuantumMechanicsClient(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(QuantumMechanicsClient::registerScreens);
        modEventBus.addListener(QuantumMechanicsClient::registerRenderers);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(
                () -> ItemProperties.register(QMItems.QUANTUM_SCANNER.get(), ScannerNeedle.PROPERTY, new ScannerNeedle())));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DetectionScreenTextures.sweep());
        NeoForge.EVENT_BUS.addListener(QuantumMechanicsClient::onLevelUnload);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientResearch.clear());
        NeoForge.EVENT_BUS.addListener(CellGathering::onMouseReleased);
        NeoForge.EVENT_BUS.addListener(SolarCellTooltip::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(MachineHum::onMachineRunning);
        NeoForge.EVENT_BUS.addListener(MachineHum::onLevelUnload);
        modContainer.registerConfig(ModConfig.Type.CLIENT, QMClientConfig.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        QMGuide.create();
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(QMMenuTypes.BASIC_GENERATOR.get(), BasicGeneratorScreen::new);
        event.register(QMMenuTypes.LABORATORY_WORKBENCH.get(), LaboratoryWorkbenchScreen::new);
        event.register(QMMenuTypes.MINERAL_DIGESTER.get(), MineralDigesterScreen::new);
        event.register(QMMenuTypes.RESEARCH_STATION.get(), ResearchStationScreen::new);
        event.register(QMMenuTypes.LIGHT_SOURCE.get(), LightSourceScreen::new);
        event.register(QMMenuTypes.PHOTOELECTRIC_CELL.get(), PhotoelectricCellScreen::new);
        event.register(QMMenuTypes.LASER_EMITTER.get(), BeamSourceScreen::new);
        event.register(QMMenuTypes.ELECTRON_GUN.get(), BeamSourceScreen::new);
        event.register(QMMenuTypes.SLIT_PLATE.get(), SlitPlateScreen::new);
        event.register(QMMenuTypes.WHICH_PATH_DETECTOR.get(), WhichPathDetectorScreen::new);
        event.register(QMMenuTypes.QUANTUM_ANALYZER.get(), QuantumAnalyzerScreen::new);
        event.register(QMMenuTypes.ATOM_OVEN.get(), AtomOvenScreen::new);
        event.register(QMMenuTypes.STERN_GERLACH_MAGNET.get(), SternGerlachMagnetScreen::new);
        event.register(QMMenuTypes.PHASE_SHIFTER.get(), PhaseShifterScreen::new);
        event.register(QMMenuTypes.POLARIZER.get(), PolarizerScreen::new);
        event.register(QMMenuTypes.WAVE_PLATE.get(), WavePlateScreen::new);
        event.register(QMMenuTypes.SINGLE_PHOTON_DETECTOR.get(), SinglePhotonDetectorScreen::new);
        event.register(QMMenuTypes.SPIN_DETECTOR.get(), SpinDetectorScreen::new);
        event.register(QMMenuTypes.QUBIT_GENERATOR.get(), QubitGeneratorScreen::new);
        event.register(QMMenuTypes.GATE_STATION.get(), GateStationScreen::new);
        event.register(QMMenuTypes.MEASUREMENT_CHAMBER.get(), MeasurementChamberScreen::new);
        event.register(QMMenuTypes.BLOCH_VIEWER.get(), BlochViewerScreen::new);
        event.register(QMMenuTypes.QUBIT_STORAGE.get(), QubitStorageScreen::new);
        event.register(QMMenuTypes.SCANNER_DOCK.get(), ScannerDockScreen::new);
        event.register(QMMenuTypes.CRYOCOOLER.get(), CryocoolerScreen::new);
        event.register(QMMenuTypes.DILUTION_REFRIGERATOR.get(), DilutionRefrigeratorScreen::new);
        event.register(QMMenuTypes.ENTANGLEMENT_SOURCE.get(), EntanglementSourceScreen::new);
        event.register(QMMenuTypes.BELL_TEST_APPARATUS.get(), BellTestApparatusScreen::new);
        event.register(QMMenuTypes.PHOTONIC_GENERATOR.get(), PhotonicGeneratorScreen::new);
        event.register(QMMenuTypes.POWER_LASER.get(), PowerLaserScreen::new);
        event.register(QMMenuTypes.QUANTUM_SCANNER.get(), QuantumScannerScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(QMBlockEntityTypes.LIGHT_SOURCE.get(), BeamRenderer::new);
        event.registerBlockEntityRenderer(QMBlockEntityTypes.LASER_EMITTER.get(), BeamRenderer::new);
        event.registerBlockEntityRenderer(QMBlockEntityTypes.ELECTRON_GUN.get(), BeamRenderer::new);
        event.registerBlockEntityRenderer(QMBlockEntityTypes.ATOM_OVEN.get(), BeamRenderer::new);
        event.registerBlockEntityRenderer(QMBlockEntityTypes.POWER_LASER.get(), BeamRenderer::new);
        event.registerBlockEntityRenderer(QMBlockEntityTypes.DETECTION_SCREEN.get(), DetectionScreenRenderer::new);
        event.registerBlockEntityRenderer(QMBlockEntityTypes.BLOCH_VIEWER.get(), BlochViewerRenderer::new);
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            DetectionScreenTextures.clear();
        }
    }
}
