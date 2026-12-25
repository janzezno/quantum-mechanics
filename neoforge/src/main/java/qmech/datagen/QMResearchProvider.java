package qmech.datagen;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamParticle;
import qmech.common.qubit.QubitBasis;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRegistries;
import qmech.common.registries.QMResearch;
import qmech.common.research.DoubleSlitCriterion;
import qmech.common.research.InterferometerCriterion;
import qmech.common.research.PhotoelectricCriterion;
import qmech.common.research.QubitMeasurementCriterion;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.SternGerlachCriterion;

/** The shipped research. Each threshold's margin against chance is in {@code docs/physics/statistics.md}. */
public class QMResearchProvider extends DatapackBuiltinEntriesProvider {

    public static final int MIN_HITS = 500;
    public static final double FRINGES_VISIBLE = 0.8;
    public static final double FRINGES_GONE = 0.2;
    public static final int FULL_INTENSITY = 100;
    /** Photons enough that no electron among them means none were ejected. */
    public static final int MIN_DARK_PHOTONS = 50_000;
    public static final int DIM_INTENSITY = 10;
    /** Electrons enough to show emission beyond doubt, and fewer than the 480 that charge the cell to the blue line's stopping voltage. */
    public static final int MIN_ELECTRONS = 300;
    public static final int MIN_ATOMS = 500;
    public static final double SPIN_CERTAIN = 0.9;
    public static final double SPIN_RANDOM = 0.2;
    /** Counted measurements each Measurement Chamber result needs. */
    public static final int MIN_MEASUREMENTS = 300;
    public static final double SUPERPOSITION_RANDOM = SPIN_RANDOM;
    public static final double SUPERPOSITION_CERTAIN = SPIN_CERTAIN;
    public static final int MIN_INTERFERENCE_PHOTONS = 500;
    public static final double DARK_PORT = 0.05;
    public static final double MARKED = 0.99;
    public static final double HALF_LOW = 0.4;
    public static final double HALF_HIGH = 0.6;

    private static final RegistrySetBuilder ENTRIES = new RegistrySetBuilder().add(QMRegistries.RESEARCH, QMResearchProvider::research);

    public QMResearchProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ENTRIES, Set.of(QuantumMechanics.MODID));
    }

    private static void research(BootstrapContext<ResearchDefinition> context) {
        context.register(QMResearch.PHOTOELECTRIC_EFFECT, new ResearchDefinition(QMBlocks.PHOTOELECTRIC_CELL.asItem(), List.of(), List.of(
                new PhotoelectricCriterion(MinMaxBounds.Ints.atLeast(FULL_INTENSITY), MIN_DARK_PHOTONS, MinMaxBounds.Ints.exactly(0)),
                new PhotoelectricCriterion(MinMaxBounds.Ints.atMost(DIM_INTENSITY), 0, MinMaxBounds.Ints.atLeast(MIN_ELECTRONS)))));
        context.register(QMResearch.WAVE_PARTICLE_DUALITY, new ResearchDefinition(QMBlocks.DETECTION_SCREEN.asItem(),
                List.of(QMResearch.PHOTOELECTRIC_EFFECT.location()), List.of(
                twoSlits(BeamParticle.PHOTON, false, MinMaxBounds.Doubles.atLeast(FRINGES_VISIBLE)),
                twoSlits(BeamParticle.PHOTON, true, MinMaxBounds.Doubles.atMost(FRINGES_GONE)))));
        context.register(QMResearch.MATTER_WAVES, new ResearchDefinition(QMBlocks.ELECTRON_GUN.asItem(),
                List.of(QMResearch.WAVE_PARTICLE_DUALITY.location()), List.of(
                twoSlits(BeamParticle.ELECTRON, false, MinMaxBounds.Doubles.atLeast(FRINGES_VISIBLE)))));
        context.register(QMResearch.SPIN, new ResearchDefinition(QMBlocks.STERN_GERLACH_MAGNET.asItem(),
                List.of(QMResearch.MATTER_WAVES.location()), List.of(
                new SternGerlachCriterion(List.of(0), 0, MIN_ATOMS, MinMaxBounds.Doubles.atLeast(SPIN_CERTAIN)),
                new SternGerlachCriterion(List.of(0, 90), 0, MIN_ATOMS, MinMaxBounds.Doubles.atMost(SPIN_RANDOM)))));
        context.register(QMResearch.SUPERPOSITION, new ResearchDefinition(QMBlocks.MEASUREMENT_CHAMBER.asItem(),
                List.of(QMResearch.SPIN.location()), List.of(
                new QubitMeasurementCriterion(Optional.of(QubitBasis.Z), MIN_MEASUREMENTS, MinMaxBounds.Doubles.atMost(SUPERPOSITION_RANDOM)),
                new QubitMeasurementCriterion(Optional.of(QubitBasis.X), MIN_MEASUREMENTS, MinMaxBounds.Doubles.atLeast(SUPERPOSITION_CERTAIN)))));
        context.register(QMResearch.MACH_ZEHNDER, new ResearchDefinition(QMBlocks.BEAM_SPLITTER.asItem(),
                List.of(QMResearch.MATTER_WAVES.location()), List.of(
                new InterferometerCriterion(Optional.of(2), MIN_INTERFERENCE_PHOTONS, MinMaxBounds.Doubles.atMost(DARK_PORT), true))));
        context.register(QMResearch.QUANTUM_ERASER, new ResearchDefinition(QMBlocks.POLARIZER.asItem(),
                List.of(QMResearch.MACH_ZEHNDER.location()), List.of(
                new InterferometerCriterion(Optional.of(2), MIN_INTERFERENCE_PHOTONS, MinMaxBounds.Doubles.between(HALF_LOW, HALF_HIGH), true,
                        MinMaxBounds.Doubles.atLeast(MARKED), Optional.of(false), 0, MinMaxBounds.Doubles.ANY),
                new InterferometerCriterion(Optional.of(2), 0, MinMaxBounds.Doubles.ANY, false,
                        MinMaxBounds.Doubles.atLeast(MARKED), Optional.of(true), MIN_INTERFERENCE_PHOTONS, MinMaxBounds.Doubles.atMost(DARK_PORT)))));
    }

    private static DoubleSlitCriterion twoSlits(BeamParticle particle, boolean whichPath, MinMaxBounds.Doubles visibility) {
        return new DoubleSlitCriterion(Optional.of(particle), Optional.of(2), Optional.of(whichPath), MIN_HITS, visibility,
                DoubleSlitCriterion.DEFAULT_MAX_ERROR);
    }

    @Override
    public String getName() {
        return "Research";
    }

    static void addTranslations(QMLangProvider lang) {
        add(lang, QMResearch.PHOTOELECTRIC_EFFECT.location(), "Photonic Power",
                "Generate FE from sunlight and build a laser beamline. Compare bright and dim light in the photoelectric experiment.");
        add(lang, QMResearch.WAVE_PARTICLE_DUALITY.location(), "Beamed Power",
                "Send FE across a gap with a Power Laser. Record the photon double-slit pattern with and without path detection.");
        add(lang, QMResearch.MATTER_WAVES.location(), "Beam Control",
                "Split and steer beams of atoms or light. Use the Electron Gun to produce double-slit fringes.");
        add(lang, QMResearch.SPIN.location(), "Qubit Control",
                "Prepare, change and measure Qubit Cells. Compare two magnet sequences in the Stern–Gerlach experiment.");
        add(lang, QMResearch.SUPERPOSITION.location(), "Quantum Sensing",
                "Track ore with the Quantum Scanner and keep cells cold between trips. Measure the same preparation along Z and X.");
        add(lang, QMResearch.MACH_ZEHNDER.location(), "Polarization Control",
                "Filter and rotate light with Polarizers and Wave Plates. Record a dark output on a Mach–Zehnder interferometer.");
        add(lang, QMResearch.QUANTUM_ERASER.location(), "Path Erasure",
                "Complete the optics branch; it unlocks no recipes yet. Mark one arm with a Wave Plate, then filter both outputs in the quantum eraser "
                        + "experiment to restore a dark output.");
    }

    private static void add(QMLangProvider lang, ResourceLocation research, String name, String description) {
        lang.add(ResearchDefinition.nameKey(research), name);
        lang.add(ResearchDefinition.descriptionKey(research), description);
    }
}
