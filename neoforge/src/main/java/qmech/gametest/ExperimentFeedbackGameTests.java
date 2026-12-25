package qmech.gametest;

import io.netty.buffer.Unpooled;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.beamline.AnalyzerSnapshot;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;
import qmech.common.beamline.BeamlineComponentBlock;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.LightSetup;
import qmech.common.beamline.PhotoelectricCellBlockEntity;
import qmech.common.beamline.PhotoelectricCellMenu;
import qmech.common.machine.WideContainerData;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMResearch;
import qmech.common.research.Check;
import qmech.common.research.DoubleSlitResult;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.ExperimentResult;
import qmech.common.research.PhotoelectricResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchChecklist;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchProgress;
import qmech.physics.optics.DeBroglie;
import qmech.physics.optics.ScreenGeometry;
import qmech.physics.optics.SlitAperture;
import qmech.physics.optics.SlitExperiment;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ExperimentFeedbackGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final long SEED = 20261222L;
    private static final ResourceLocation PHOTOELECTRIC = QMResearch.PHOTOELECTRIC_EFFECT.location();
    private static final ResourceLocation DUALITY = QMResearch.WAVE_PARTICLE_DUALITY.location();
    private static final ResourceLocation MATTER_WAVES = QMResearch.MATTER_WAVES.location();
    private static final double RED = 650 / 1e9;
    private static final ScreenGeometry SCREEN = new ScreenGeometry(8, DetectionScreenBlockEntity.WIDTH_METRES, DetectionScreenBlockEntity.BINS);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aWhichPathRunShowsWhatEachResultLacks(GameTestHelper helper) {
        List<ExperimentCriterion> duality = criteria(helper, DUALITY);
        // A Which-Path Detector at 95 % leaves V = √(1 − 0.95²) ≈ 0.31: too much interference for "fringes lost".
        DoubleSlitResult run = ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0.95, 600, 0.31, 0.04, true);
        List<Check> lost = duality.get(1).checks(run);
        assertLabels(helper, lost, QMLang.CHECK_PARTICLES, QMLang.CHECK_SLITS, QMLang.CHECK_WHICH_PATH, QMLang.CHECK_HITS, QMLang.CHECK_FRINGES,
                QMLang.CHECK_ERROR, QMLang.CHECK_VISIBILITY);
        assertFailed(helper, lost, QMLang.CHECK_VISIBILITY);
        helper.assertValueEqual(lost.getLast().text(), QMLang.CHECK_NEEDS.translate(QMLang.CHECK_VISIBILITY.translate(), Component.literal("0.31"),
                QMLang.CHECK_AT_MOST.translate("0.2")), "the visibility line");
        assertFailed(helper, duality.get(0).checks(run), QMLang.CHECK_WHICH_PATH, QMLang.CHECK_VISIBILITY);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void eachConditionHasACheckThatFailsAlone(GameTestHelper helper) {
        ExperimentCriterion fringes = criteria(helper, DUALITY).get(0);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 500, 0.8, 0.1, true)));
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.ELECTRON, 2, 0, 600, 0.9, 0.05, true)), QMLang.CHECK_PARTICLES);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 1, 0, 600, 0.9, 0.05, true)), QMLang.CHECK_SLITS);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0.05, 600, 0.9, 0.05, true)), QMLang.CHECK_WHICH_PATH);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 499, 0.9, 0.05, true)), QMLang.CHECK_HITS);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.9, 0.05, false)), QMLang.CHECK_FRINGES);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.9, 0.11, true)), QMLang.CHECK_ERROR);
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.79, 0.05, true)), QMLang.CHECK_VISIBILITY);
        // A run without hits has no visibility, however its range reads NaN.
        assertFailed(helper, fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 0, Double.NaN, Double.POSITIVE_INFINITY, true)),
                QMLang.CHECK_HITS, QMLang.CHECK_ERROR, QMLang.CHECK_VISIBILITY);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void unresolvedFringesLeaveNoFitToShow(GameTestHelper helper) {
        ExperimentCriterion matter = criteria(helper, MATTER_WAVES).getFirst();
        DoubleSlitResult run = ResearchGameTests.measured(BeamParticle.ELECTRON, 2, 0, 173, 8.88e-14, 933_000, false);
        List<Check> checks = matter.checks(run);
        assertLabels(helper, checks, QMLang.CHECK_PARTICLES, QMLang.CHECK_SLITS, QMLang.CHECK_WHICH_PATH, QMLang.CHECK_HITS, QMLang.CHECK_FRINGES);
        assertFailed(helper, checks, QMLang.CHECK_HITS, QMLang.CHECK_FRINGES);
        helper.assertValueEqual(checks.getLast().value(), QMLang.CHECK_TOO_FINE.translate(), "why there is no visibility to show");
        helper.assertFalse(matter.test(ResearchGameTests.measured(BeamParticle.ELECTRON, 2, 0, 600, 0.95, 0.03, false)),
                "an apparently good fit counts despite unresolved fringes");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void roundingCannotHideAMissedLimit(GameTestHelper helper) {
        List<ExperimentCriterion> duality = criteria(helper, DUALITY);
        List<Check> clear = duality.getFirst().checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 500, 0.7999, 0.1001, true));
        assertFailed(helper, clear, QMLang.CHECK_ERROR, QMLang.CHECK_VISIBILITY);
        helper.assertValueEqual(clear.get(5).value(), QMLang.CHECK_PLUS_MINUS.translate("0.1001"), "error just above the limit");
        helper.assertValueEqual(clear.getLast().value(), Component.literal("0.7999"), "visibility just below the minimum");
        List<Check> lost = duality.getLast().checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 1, 500, 0.2001, 0.1, true));
        assertFailed(helper, lost, QMLang.CHECK_VISIBILITY);
        helper.assertValueEqual(lost.getLast().value(), Component.literal("0.2001"), "visibility just above the maximum");
        List<Check> tiny = duality.getLast().checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 1, 500, 8.88e-14, 0.06, true));
        assertFailed(helper, tiny);
        helper.assertValueEqual(tiny.getLast().value(), Component.literal("8.88E-14"), "a resolved visibility near zero");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aSetupCheckShowsItsRequirementOnlyWhileItFails(GameTestHelper helper) {
        ExperimentCriterion fringes = criteria(helper, DUALITY).get(0);
        List<Check> photons = fringes.checks(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.9, 0.05, true));
        List<Check> electrons = fringes.checks(ResearchGameTests.measured(BeamParticle.ELECTRON, 2, 0, 600, 0.9, 0.05, true));
        helper.assertValueEqual(photons.getFirst().text(), QMLang.CHECK.translate(QMLang.CHECK_PARTICLES.translate(), QMLang.CRITERION_PHOTONS.translate()),
                "a passing particle check");
        helper.assertValueEqual(electrons.getFirst().text(), QMLang.CHECK_NEEDS.translate(QMLang.CHECK_PARTICLES.translate(),
                QMLang.CRITERION_ELECTRONS.translate(), QMLang.CRITERION_PHOTONS.translate()), "a failing particle check");
        String minimum = NumberFormat.getIntegerInstance().format(500);
        helper.assertValueEqual(photons.get(3).needs(), QMLang.CHECK_AT_LEAST.translate(minimum), "the hits a passing run needed");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void photoelectricChecksNameTheIntensityAndTheCounts(GameTestHelper helper) {
        List<ExperimentCriterion> photoelectric = criteria(helper, PHOTOELECTRIC);
        ExperimentCriterion bright = photoelectric.get(0);
        ExperimentCriterion dim = photoelectric.get(1);
        PhotoelectricResult green = new PhotoelectricResult(LightFilter.GREEN, 100, 4_210, 0, 0);
        assertLabels(helper, bright.checks(green), QMLang.CHECK_INTENSITY, QMLang.CHECK_PHOTONS, QMLang.CHECK_ELECTRONS);
        assertFailed(helper, bright.checks(green), QMLang.CHECK_PHOTONS);
        helper.assertValueEqual(bright.checks(green).get(2).needs(), QMLang.CHECK_NONE.translate(), "the electrons a dark run may have");
        assertFailed(helper, bright.checks(new PhotoelectricResult(LightFilter.BLUE, 100, 60_000, 37, 0.2)), QMLang.CHECK_ELECTRONS);
        assertLabels(helper, dim.checks(green), QMLang.CHECK_INTENSITY, QMLang.CHECK_ELECTRONS);
        assertFailed(helper, dim.checks(green), QMLang.CHECK_INTENSITY, QMLang.CHECK_ELECTRONS);
        assertFailed(helper, dim.checks(new PhotoelectricResult(LightFilter.BLUE, 10, 6_000, 320, 0.4)));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aCriterionRefusesAResultOfAnotherKind(GameTestHelper helper) {
        ExperimentCriterion fringes = criteria(helper, DUALITY).get(0);
        PhotoelectricResult light = new PhotoelectricResult(LightFilter.GREEN, 100, 60_000, 0, 0);
        helper.assertFalse(fringes.test(light), "a photoelectric run counts as fringes");
        try {
            fringes.checks(light);
            helper.fail("a double-slit criterion checked a photoelectric run");
        } catch (IllegalArgumentException expected) {
            helper.succeed();
        }
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theChecklistShowsEachResultTheOpenResearchNeeds(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(helper.getLevel().registryAccess());
        ResearchProgress progress = ResearchProgress.NONE.complete(PHOTOELECTRIC).meet(DUALITY, 0);
        DoubleSlitResult run = ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0.95, 600, 0.31, 0.04, true);
        ResearchChecklist checklist = ResearchChecklist.of(definitions, progress, run);

        helper.assertValueEqual(checklist.open().size(), 1, "open research");
        ResearchChecklist.Entry entry = checklist.open().getFirst();
        helper.assertValueEqual(entry.research(), DUALITY, "open research");
        helper.assertValueEqual(entry.met(), 1, "results counted");
        helper.assertValueEqual(entry.needed(), 2, "results needed");
        helper.assertValueEqual(entry.rows().stream().map(ResearchChecklist.Row::state).toList(),
                List.of(ResearchChecklist.State.COUNTED, ResearchChecklist.State.OPEN), "rows");
        helper.assertValueEqual(entry.rows().get(1).firstFailed().label(), QMLang.CHECK_VISIBILITY.translate(), "what the second result lacks");
        helper.assertValueEqual(checklist.locked(), List.of(new ResearchChecklist.Locked(MATTER_WAVES, List.of(DUALITY))), "locked research");
        helper.assertValueEqual(checklist.completed(), 0, "completed research with double-slit results");

        ResearchChecklist fringes = ResearchChecklist.of(definitions, ResearchProgress.NONE.complete(PHOTOELECTRIC),
                ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true));
        helper.assertValueEqual(fringes.open().getFirst().rows().stream().map(ResearchChecklist.Row::state).toList(),
                List.of(ResearchChecklist.State.PASSES, ResearchChecklist.State.OPEN), "rows for clear fringes");
        helper.assertValueEqual(fringes.open().getFirst().rows().get(1).firstFailed().label(), QMLang.CHECK_WHICH_PATH.translate(),
                "what clear fringes lack for the second result");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theChecklistAgreesWithWhatTheStationCounts(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(helper.getLevel().registryAccess());
        ResearchProgress photoelectric = ResearchProgress.NONE.complete(PHOTOELECTRIC);
        List<ResearchProgress> players = List.of(ResearchProgress.NONE, photoelectric, photoelectric.meet(DUALITY, 0), photoelectric.meet(DUALITY, 1),
                photoelectric.complete(DUALITY), photoelectric.complete(DUALITY).complete(MATTER_WAVES), ResearchProgress.NONE.meet(PHOTOELECTRIC, 1));
        List<ExperimentResult> runs = List.of(
                ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true),
                ResearchGameTests.measured(BeamParticle.PHOTON, 2, 1, 600, 0.04, 0.06, true),
                ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0.95, 600, 0.31, 0.04, true),
                ResearchGameTests.measured(BeamParticle.ELECTRON, 2, 0, 600, 0.95, 0.03, true),
                ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 499, 0.97, 0.03, true),
                ResearchGameTests.measured(BeamParticle.PHOTON, 2, 1, 600, 0.05, 0.05, false),
                new PhotoelectricResult(LightFilter.GREEN, 100, 60_000, 0, 0),
                new PhotoelectricResult(LightFilter.BLUE, 10, 6_000, 320, 0.32),
                new PhotoelectricResult(LightFilter.BLUE, 100, 12_000, 800, 0.3));
        int passes = 0;
        for (ResearchProgress player : players) {
            for (ExperimentResult run : runs) {
                Map<ResourceLocation, Integer> credited = Research.count(definitions, player, run).credits().stream()
                        .collect(Collectors.toMap(Research.Credit::research, Research.Credit::criterion));
                ResearchChecklist checklist = ResearchChecklist.of(definitions, player, run);
                for (ResearchChecklist.Entry entry : checklist.open()) {
                    Optional<Integer> firstPassing = entry.rows().stream().filter(row -> row.state() == ResearchChecklist.State.PASSES)
                            .map(ResearchChecklist.Row::index).findFirst();
                    helper.assertValueEqual(firstPassing, Optional.ofNullable(credited.remove(entry.research())),
                            "the result the checklist passes in " + entry.research() + " for " + player + " and " + run);
                    passes += firstPassing.isPresent() ? 1 : 0;
                }
                helper.assertValueEqual(credited, Map.of(), "credits the checklist doesn't show for " + player + " and " + run);
            }
        }
        helper.assertTrue(passes >= 6, "too few passing runs to tell anything: " + passes);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void withNothingOpenTheChecklistSaysWhatIsLockedOrDone(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> definitions = Research.definitions(helper.getLevel().registryAccess());
        DoubleSlitResult fringes = ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true);
        ResearchChecklist beginner = ResearchChecklist.of(definitions, ResearchProgress.NONE, fringes);
        helper.assertValueEqual(beginner, new ResearchChecklist(List.of(), List.of(new ResearchChecklist.Locked(DUALITY, List.of(PHOTOELECTRIC)),
                new ResearchChecklist.Locked(MATTER_WAVES, List.of(DUALITY))), 0), "a beginner's checklist");
        ResearchProgress everything = ResearchProgress.NONE.complete(PHOTOELECTRIC).complete(DUALITY).complete(MATTER_WAVES);
        helper.assertValueEqual(ResearchChecklist.of(definitions, everything, fringes), new ResearchChecklist(List.of(), List.of(), 2),
                "a finished player's checklist");
        helper.assertValueEqual(ResearchChecklist.of(definitions, everything, new PhotoelectricResult(LightFilter.GREEN, 100, 60_000, 0, 0)),
                new ResearchChecklist(List.of(), List.of(), 1), "a finished player's photoelectric checklist");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theChecklistShowsOnlyResultsOfTheRunsKind(GameTestHelper helper) {
        Map<ResourceLocation, ResearchDefinition> shipped = Research.definitions(helper.getLevel().registryAccess());
        PhotoelectricResult dark = new PhotoelectricResult(LightFilter.GREEN, 100, 60_000, 0, 0);
        ResearchChecklist light = ResearchChecklist.of(shipped, ResearchProgress.NONE, dark);
        helper.assertValueEqual(light.open().stream().map(ResearchChecklist.Entry::research).toList(), List.of(PHOTOELECTRIC), "open research");
        helper.assertValueEqual(light.locked(), List.of(), "locked research with no photoelectric result");

        // A research of the test's own that asks for both kinds: the rows are this run's kind, the count is of all.
        ResourceLocation mixed = QuantumMechanics.rl("test_mixed");
        Map<ResourceLocation, ResearchDefinition> definitions = new LinkedHashMap<>();
        definitions.put(mixed, new ResearchDefinition(Items.PAPER, List.of(),
                List.of(criteria(helper, DUALITY).getFirst(), criteria(helper, PHOTOELECTRIC).getFirst())));
        ResearchChecklist.Entry entry = ResearchChecklist.of(definitions, ResearchProgress.NONE.meet(mixed, 0), dark).open().getFirst();
        helper.assertValueEqual(entry.rows().stream().map(ResearchChecklist.Row::index).toList(), List.of(1), "rows of a mixed research");
        helper.assertValueEqual(entry.rows().getFirst().state(), ResearchChecklist.State.PASSES, "the dark run");
        helper.assertValueEqual(List.of(entry.met(), entry.needed()), List.of(1, 2), "results counted and needed");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theAnalyzerJudgesTheRunRecordWouldGive(GameTestHelper helper) {
        DetectionScreenBlockEntity screen = screen(helper);
        screen.receive(helper.getLevel(), photons(0.6), 700);
        helper.assertValueEqual(AnalyzerSnapshot.of(screen).result(), DoubleSlitResult.of(screen), "the run the Analyzer judges");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theCellJudgesTheRunRecordWouldGive(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.PHOTOELECTRIC_CELL.get().defaultBlockState().setValue(BeamlineComponentBlock.FACING, Direction.NORTH));
        PhotoelectricCellBlockEntity cell = helper.getBlockEntity(CENTER);
        CompoundTag tag = cell.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.put("setup", new LightSetup(LightFilter.ULTRAVIOLET, 70).save());
        tag.putLong("photons", 5_000_000_000L);
        tag.putLong("electrons", 300_000_000L);
        tag.putDouble("voltage", 1.0371);
        cell.loadWithComponents(tag, helper.getLevel().registryAccess());

        // What the menu-data packets carry: each 16-bit half, as a short.
        ContainerData server = new WideContainerData(cell.menuData());
        PhotoelectricCellMenu client = new PhotoelectricCellMenu(1, null, null);
        for (int slot = 0; slot < server.getCount(); slot++) {
            client.setData(slot, (short) server.get(slot));
        }
        helper.assertValueEqual(client.result(), PhotoelectricResult.of(cell), "the run the cell's screen judges");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aNewRunKeepsTheLastRunsHistogram(GameTestHelper helper) {
        DetectionScreenBlockEntity screen = screen(helper);
        screen.receive(helper.getLevel(), photons(0), 300);
        int[] fringes = screen.histogram();
        helper.assertTrue(Arrays.stream(screen.previousHistogram()).allMatch(count -> count == 0), "a first run has a previous run");
        screen.receive(helper.getLevel(), photons(1), 10);
        helper.assertTrue(Arrays.equals(screen.previousHistogram(), fringes), "the previous run isn't the run before");
        helper.assertValueEqual(screen.hits(), 10L, "hits of the new run");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyARunWithHitsBecomesThePreviousRun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DetectionScreenBlockEntity screen = screen(helper);
        screen.receive(level, photons(0), 300);
        int[] fringes = screen.histogram();
        screen.clear(level);
        helper.assertTrue(Arrays.equals(screen.previousHistogram(), fringes), "Clear doesn't keep the run as the previous one");
        screen.clear(level);
        helper.assertTrue(Arrays.equals(screen.previousHistogram(), fringes), "an empty run replaced the previous run");
        screen.receive(level, photons(0), 5);
        int[] few = screen.histogram();
        screen.receive(level, photons(1), 1);
        helper.assertTrue(Arrays.equals(screen.previousHistogram(), few), "a short run didn't become the previous one");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void thePreviousRunSurvivesSaveAndLoad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DetectionScreenBlockEntity screen = screen(helper);
        screen.receive(level, photons(0), 300);
        screen.receive(level, photons(1), 10);
        CompoundTag saved = screen.saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CENTER), screen.getBlockState(), saved, level.registryAccess());
        if (!(loaded instanceof DetectionScreenBlockEntity reloaded)) {
            helper.fail("loading the saved data gave " + loaded);
            return;
        }
        helper.assertTrue(Arrays.equals(reloaded.previousHistogram(), screen.previousHistogram()), "the previous run differs after loading");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theAnalyzerReceivesThePreviousRun(GameTestHelper helper) {
        DetectionScreenBlockEntity screen = screen(helper);
        screen.receive(helper.getLevel(), photons(0), 300);
        screen.receive(helper.getLevel(), photons(1), 10);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        AnalyzerSnapshot.STREAM_CODEC.encode(buf, AnalyzerSnapshot.of(screen));
        AnalyzerSnapshot received = AnalyzerSnapshot.STREAM_CODEC.decode(buf);
        helper.assertTrue(Arrays.equals(received.previousBins(), screen.previousHistogram()), "the previous run's bins");
        helper.assertValueEqual(received.previousHits(), 300L, "the previous run's hits");
        helper.assertTrue(Arrays.equals(received.bins(), screen.histogram()), "the run's bins");
        helper.assertValueEqual(received.hits(), 10L, "the run's hits");
        helper.succeed();
    }

    private static List<ExperimentCriterion> criteria(GameTestHelper helper, ResourceLocation research) {
        ResearchDefinition definition = Research.registry(helper.getLevel().registryAccess()).get(research);
        if (definition == null) {
            helper.fail("no research " + research);
        }
        return definition.criteria();
    }

    private static void assertLabels(GameTestHelper helper, List<Check> checks, QMLang... labels) {
        helper.assertValueEqual(checks.stream().map(Check::label).toList(), Arrays.stream(labels).map(label -> (Component) label.translate()).toList(),
                "what the checks look at");
    }

    private static void assertFailed(GameTestHelper helper, List<Check> checks, QMLang... failing) {
        Set<Component> failed = checks.stream().filter(check -> !check.passed()).map(Check::label).collect(Collectors.toSet());
        helper.assertValueEqual(failed, Arrays.stream(failing).map(label -> (Component) label.translate()).collect(Collectors.toSet()), "failed checks");
    }

    private static DetectionScreenBlockEntity screen(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.DETECTION_SCREEN.get());
        DetectionScreenBlockEntity screen = helper.getBlockEntity(CENTER);
        screen.seedNextRun(SEED);
        return screen;
    }

    private static BeamSetup photons(double distinguishability) {
        return new BeamSetup(BeamParticle.PHOTON, DeBroglie.photonEnergyEv(RED),
                new SlitExperiment(RED, SlitAperture.doubleSlit(20e-6, 70e-6), SCREEN, distinguishability));
    }
}
