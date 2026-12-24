package qmech.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.DoubleSlitResult;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.Research;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchProgress;
import qmech.common.research.ResearchSavedData;
import qmech.physics.optics.DeBroglie;
import qmech.physics.optics.ScreenGeometry;
import qmech.physics.optics.SlitAperture;
import qmech.physics.optics.SlitExperiment;

/** Research progress outlives each test, so every test works with players of its own. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ResearchGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final long SEED = 20261222L;
    private static final ScreenGeometry SCREEN = new ScreenGeometry(8, DetectionScreenBlockEntity.WIDTH_METRES, DetectionScreenBlockEntity.BINS);
    /** The Slit Plate's default and the guide's photon setup (double_slit.md), with the screen 8 m away. */
    private static final SlitAperture LIGHT_SLITS = SlitAperture.doubleSlit(20e-6, 70e-6);
    /** 50 eV electrons (λ = 0.17 nm): fringes 4.6 cm apart on a screen 8 m away, the guide's electron setup (matter_waves.md). */
    private static final SlitAperture ELECTRON_SLITS = SlitAperture.doubleSlit(10e-9, 30e-9);
    private static final double RED = 650 / 1e9;
    private static final double ELECTRON_ENERGY = 50;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theShippedResearchLoadsFromData(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ResearchDefinition photoelectric = definition(helper, QMResearch.PHOTOELECTRIC_EFFECT.location());
        ResearchDefinition duality = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location());
        ResearchDefinition matterWaves = definition(helper, QMResearch.MATTER_WAVES.location());
        helper.assertValueEqual(photoelectric.criteria().size(), 2, "criteria of Photoelectric Effect");
        helper.assertValueEqual(photoelectric.prerequisites(), List.of(), "prerequisites of Photoelectric Effect");
        helper.assertValueEqual(duality.criteria().size(), 2, "criteria of Wave–Particle Duality");
        helper.assertValueEqual(duality.prerequisites(), List.of(QMResearch.PHOTOELECTRIC_EFFECT.location()), "prerequisites of Wave–Particle Duality");
        helper.assertValueEqual(matterWaves.prerequisites(), List.of(QMResearch.WAVE_PARTICLE_DUALITY.location()), "prerequisites of Matter Waves");
        helper.assertValueEqual(Research.validate(server), List.of(), "problems with the shipped research");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void photonFringesMeetTheFirstCriterionOfWaveParticleDuality(GameTestHelper helper) {
        DoubleSlitResult result = DoubleSlitResult.of(screenWith(helper, photons(0), 500));
        List<ExperimentCriterion> duality = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria();
        helper.assertTrue(duality.get(0).test(result), "fringes without a detector don't count: " + result);
        helper.assertFalse(duality.get(1).test(result), "fringes count as fringes lost to a detector: " + result);
        helper.assertFalse(definition(helper, QMResearch.MATTER_WAVES.location()).criteria().get(0).test(result), "photons count as electrons");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void fringesLostToAFullWhichPathDetectorMeetTheSecondCriterion(GameTestHelper helper) {
        DoubleSlitResult result = DoubleSlitResult.of(screenWith(helper, photons(1), 500));
        List<ExperimentCriterion> duality = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria();
        helper.assertTrue(duality.get(1).test(result), "fringes lost to the detector don't count: " + result);
        helper.assertFalse(duality.get(0).test(result), "a washed-out pattern counts as fringes: " + result);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void electronFringesMeetMatterWaves(GameTestHelper helper) {
        DoubleSlitResult result = DoubleSlitResult.of(screenWith(helper, electrons(ELECTRON_SLITS, 0), 500));
        helper.assertTrue(definition(helper, QMResearch.MATTER_WAVES.location()).criteria().get(0).test(result), "electron fringes don't count: " + result);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void fringesTooFineToSeeProveNothing(GameTestHelper helper) {
        // Electrons through slits made for light: the fringes are far finer than a column of the screen, so whatever
        // visibility the hits fit, they can't show fringes lost to the detector.
        DoubleSlitResult result = DoubleSlitResult.of(screenWith(helper, electrons(LIGHT_SLITS, 1), 2_000));
        helper.assertFalse(result.resolved(), "the screen resolves fringes 0.002 bins apart");
        ExperimentCriterion lost = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().get(1);
        DoubleSlitResult asPhotons = copy(result, BeamParticle.PHOTON, result.visibility(), result.standardError(), false);
        helper.assertFalse(lost.test(asPhotons), "unresolved fringes count as fringes lost: " + asPhotons);
        // The same numbers from a screen that resolves its fringes would count, so it is the resolution that refuses.
        helper.assertTrue(lost.test(copy(result, BeamParticle.PHOTON, 0.05, 0.05, true)), "a resolved, washed-out pattern doesn't count");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aResultNeedsFiveHundredHits(GameTestHelper helper) {
        DetectionScreenBlockEntity screen = screenWith(helper, photons(0), 499);
        ExperimentCriterion fringes = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().get(0);
        helper.assertFalse(fringes.test(DoubleSlitResult.of(screen)), "499 hits count");
        screen.receive(helper.getLevel(), screen.setup(), 1);
        helper.assertTrue(fringes.test(DoubleSlitResult.of(screen)), "500 hits don't count: " + DoubleSlitResult.of(screen));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aCriterionChecksEveryCondition(GameTestHelper helper) {
        ExperimentCriterion fringes = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().get(0);
        DoubleSlitResult passing = measured(BeamParticle.PHOTON, 2, 0, 500, 0.8, 0.1, true);
        helper.assertTrue(fringes.test(passing), "V = 0.8 ± 0.1 over 500 hits doesn't count");
        helper.assertFalse(fringes.test(measured(BeamParticle.ELECTRON, 2, 0, 500, 0.9, 0.05, true)), "electrons count as photons");
        helper.assertFalse(fringes.test(measured(BeamParticle.PHOTON, 1, 0, 500, 0.9, 0.05, true)), "one slit counts");
        helper.assertFalse(fringes.test(measured(BeamParticle.PHOTON, 2, 0.05, 500, 0.9, 0.05, true)), "a run with a detector counts as one without");
        helper.assertFalse(fringes.test(measured(BeamParticle.PHOTON, 2, 0, 500, 0.79, 0.05, true)), "V = 0.79 counts");
        helper.assertFalse(fringes.test(measured(BeamParticle.PHOTON, 2, 0, 500, 0.9, 0.11, true)), "σ = 0.11 counts");
        helper.assertFalse(fringes.test(measured(BeamParticle.PHOTON, 2, 0, 500, 0.9, 0.05, false)), "unresolved fringes count");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void twoResultsCompleteWaveParticleDuality(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        ResourceLocation duality = QMResearch.WAVE_PARTICLE_DUALITY.location();
        DoubleSlitResult fringes = measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true);
        DoubleSlitResult lost = measured(BeamParticle.PHOTON, 2, 1, 600, 0.04, 0.06, true);
        helper.assertValueEqual(Research.submit(server, player, fringes), List.of(), "credits before Photoelectric Effect");
        Research.grant(server, player, QMResearch.PHOTOELECTRIC_EFFECT.location());

        helper.assertValueEqual(Research.submit(server, player, fringes), List.of(new Research.Credit(duality, 0, false)), "credits for the fringes");
        helper.assertValueEqual(Research.progress(server, player).metCriteria(duality), Set.of(0), "criteria met");
        helper.assertValueEqual(Research.submit(server, player, fringes), List.of(), "credits for the same fringes again");
        helper.assertFalse(Research.isAvailable(server, player, QMResearch.MATTER_WAVES.location()), "Matter Waves is open before its prerequisite");

        helper.assertValueEqual(Research.submit(server, player, lost), List.of(new Research.Credit(duality, 1, true)), "credits for the lost fringes");
        helper.assertTrue(Research.isComplete(helper.getLevel(), player, duality), "Wave–Particle Duality isn't complete");
        helper.assertValueEqual(Research.progress(server, player).metCriteria(duality), Set.of(), "criteria still listed for completed research");
        helper.assertTrue(Research.isAvailable(server, player, QMResearch.MATTER_WAVES.location()), "Matter Waves isn't open after its prerequisite");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void resultsCountOnlyOnceThePrerequisitesAreDone(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        DoubleSlitResult electrons = measured(BeamParticle.ELECTRON, 2, 0, 600, 0.95, 0.03, true);
        helper.assertValueEqual(Research.submit(server, player, electrons), List.of(), "credits before the prerequisite");
        helper.assertTrue(Research.grant(server, player, QMResearch.WAVE_PARTICLE_DUALITY.location()), "granting changed nothing");
        helper.assertValueEqual(Research.submit(server, player, electrons), List.of(new Research.Credit(QMResearch.MATTER_WAVES.location(), 0, true)),
                "credits after the prerequisite");
        helper.assertFalse(Research.isComplete(helper.getLevel(), null, QMResearch.MATTER_WAVES.location()), "nobody has completed research");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aResultCountsOnceInEachResearchAndNotTowardResearchItOpens(GameTestHelper helper) {
        // Definitions of the test's own, which the shipped research can't show: there, no result fits two criteria.
        ExperimentCriterion fringes = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().get(0);
        ResourceLocation first = QuantumMechanics.rl("test_first");
        ResourceLocation next = QuantumMechanics.rl("test_next");
        ResourceLocation twice = QuantumMechanics.rl("test_twice");
        Map<ResourceLocation, ResearchDefinition> definitions = new LinkedHashMap<>();
        definitions.put(first, new ResearchDefinition(Items.PAPER, List.of(), List.of(fringes)));
        definitions.put(next, new ResearchDefinition(Items.PAPER, List.of(first), List.of(fringes)));
        definitions.put(twice, new ResearchDefinition(Items.PAPER, List.of(), List.of(fringes, fringes)));
        DoubleSlitResult result = measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true);

        Research.Counted once = Research.count(definitions, ResearchProgress.NONE, result);
        helper.assertValueEqual(once.credits(), List.of(new Research.Credit(first, 0, true), new Research.Credit(twice, 0, false)),
                "credits for the first result");
        Research.Counted again = Research.count(definitions, once.progress(), result);
        helper.assertValueEqual(again.credits(), List.of(new Research.Credit(next, 0, true), new Research.Credit(twice, 1, true)),
                "credits for a second result");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void researchSurvivesSaveAndLoad(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID done = UUID.randomUUID();
        UUID halfway = UUID.randomUUID();
        Research.grant(server, done, QMResearch.WAVE_PARTICLE_DUALITY.location());
        Research.grant(server, halfway, QMResearch.PHOTOELECTRIC_EFFECT.location());
        Research.submit(server, halfway, measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true));

        ResearchSavedData data = ResearchSavedData.get(server);
        CompoundTag saved = data.save(new CompoundTag(), server.registryAccess());
        ResearchSavedData loaded = ResearchSavedData.FACTORY.deserializer().apply(saved, server.registryAccess());
        helper.assertValueEqual(loaded.get(done), data.get(done), "completed research after loading");
        helper.assertValueEqual(loaded.get(halfway), data.get(halfway), "partial research after loading");
        helper.assertValueEqual(loaded.get(halfway).metCriteria(QMResearch.WAVE_PARTICLE_DUALITY.location()), Set.of(0), "criteria met after loading");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void theWorkbenchCraftsAGatedRecipeOnlyOnceItsOwnerHasTheResearch(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbenchWithElectronGunIngredients(helper);
        UUID owner = UUID.randomUUID();
        workbench.setOwner(owner);
        ResourceLocation duality = QMResearch.WAVE_PARTICLE_DUALITY.location();
        Registry<ResearchDefinition> registry = Research.registry(helper.getLevel().registryAccess());
        int menuValue = registry.getId(registry.get(duality)) + 1;

        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(workbench.progress(), 0, "progress without the research");
                    helper.assertValueEqual(workbench.missingResearch(), duality, "the research the workbench waits for");
                    helper.assertValueEqual(workbench.menuData().get(LaboratoryWorkbenchBlockEntity.DATA_MISSING_RESEARCH), menuValue, "menu value");
                    Research.grant(helper.getLevel().getServer(), owner, duality);
                })
                .thenWaitUntil(() -> {
                    ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                    helper.assertTrue(output.is(QMItems.ELECTRON_GUN.get()), "output is " + output);
                })
                .thenExecute(() -> {
                    helper.assertTrue(workbench.missingResearch() == null, "still waits for " + workbench.missingResearch() + " after the grant");
                    helper.assertValueEqual(workbench.menuData().get(LaboratoryWorkbenchBlockEntity.DATA_MISSING_RESEARCH), 0, "menu value after the grant");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aWorkbenchNobodyPlacedRunsNoGatedRecipe(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbenchWithElectronGunIngredients(helper);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(workbench.progress(), 0, "progress without an owner");
            helper.assertValueEqual(workbench.missingResearch(), QMResearch.WAVE_PARTICLE_DUALITY.location(), "the research the workbench waits for");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theResearchCommandGrantsRevokesAndLists(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> dispatcher = server.getCommands().getDispatcher();
        ResourceLocation duality = QMResearch.WAVE_PARTICLE_DUALITY.location();
        ResourceLocation matterWaves = QMResearch.MATTER_WAVES.location();
        // Created and removed within this tick, so no Detection Screen of another test can send it hits it can't carry.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            UUID id = player.getUUID();
            CommandSourceStack operator = server.createCommandSourceStack().withEntity(player).withPermission(2).withSuppressedOutput();
            helper.assertValueEqual(dispatcher.execute("qmech research grant @s " + duality, operator), 1, "players changed by grant");
            helper.assertTrue(Research.progress(server, id).isComplete(duality), "grant didn't complete the research");
            helper.assertValueEqual(dispatcher.execute("qmech research grant @s all", operator), 1, "players changed by grant all");
            helper.assertTrue(Research.progress(server, id).isComplete(matterWaves), "grant all missed Matter Waves");
            Set<ResourceLocation> shipped = Research.registry(server.registryAccess()).keySet();
            helper.assertValueEqual(dispatcher.execute("qmech research list @s", operator), shipped.size(), "research listed");
            helper.assertValueEqual(dispatcher.execute("qmech research revoke @s " + matterWaves, operator), 1, "players changed by revoke");
            helper.assertValueEqual(Research.progress(server, id).completed(),
                    shipped.stream().filter(research -> !research.equals(matterWaves)).collect(Collectors.toSet()), "research left after revoke");
            helper.assertValueEqual(dispatcher.execute("qmech research revoke @s all", operator), 1, "players changed by revoke all");
            helper.assertValueEqual(Research.progress(server, id).completed(), Set.of(), "research left after revoke all");

            assertFails(helper, dispatcher, "qmech research revoke @s all", operator, "revoking from a player with no research");
            assertFails(helper, dispatcher, "qmech research grant @s qmech:no_such_research", operator, "granting unknown research");
            CommandSourceStack player0 = operator.withPermission(0);
            assertFails(helper, dispatcher, "qmech research grant @s all", player0, "a player without permission");
            helper.assertValueEqual(Research.progress(server, id).completed(), Set.of(), "research after the failed commands");
        } catch (CommandSyntaxException e) {
            helper.fail("command failed: " + e.getMessage());
        } finally {
            server.getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static ResearchDefinition definition(GameTestHelper helper, ResourceLocation id) {
        ResearchDefinition definition = Research.registry(helper.getLevel().registryAccess()).get(id);
        if (definition == null) {
            helper.fail("no research " + id);
        }
        return definition;
    }

    private static BeamSetup photons(double distinguishability) {
        return new BeamSetup(BeamParticle.PHOTON, DeBroglie.photonEnergyEv(RED), new SlitExperiment(RED, LIGHT_SLITS, SCREEN, distinguishability));
    }

    private static BeamSetup electrons(SlitAperture slits, double distinguishability) {
        return new BeamSetup(BeamParticle.ELECTRON, ELECTRON_ENERGY,
                new SlitExperiment(DeBroglie.electronWavelength(ELECTRON_ENERGY), slits, SCREEN, distinguishability));
    }

    private static DetectionScreenBlockEntity screenWith(GameTestHelper helper, BeamSetup setup, int hits) {
        helper.setBlock(CENTER, QMBlocks.DETECTION_SCREEN.get());
        DetectionScreenBlockEntity screen = helper.getBlockEntity(CENTER);
        screen.seedNextRun(SEED);
        screen.receive(helper.getLevel(), setup, hits);
        return screen;
    }

    static DoubleSlitResult measured(BeamParticle particle, int slits, double distinguishability, long hits, double visibility, double error,
            boolean resolved) {
        return new DoubleSlitResult(particle, DeBroglie.photonEnergyEv(RED), RED, slits, 20e-6, 70e-6, 8, distinguishability, hits, visibility, error,
                resolved);
    }

    private static DoubleSlitResult copy(DoubleSlitResult result, BeamParticle particle, double visibility, double error, boolean resolved) {
        return new DoubleSlitResult(particle, result.energyEv(), result.wavelength(), result.slits(), result.slitWidth(), result.slitSeparation(),
                result.distance(), result.distinguishability(), result.hits(), visibility, error, resolved);
    }

    /** Holding one Electron Gun's ingredients: a recipe gated by Wave–Particle Duality. */
    static LaboratoryWorkbenchBlockEntity workbenchWithElectronGunIngredients(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity workbench = helper.getBlockEntity(CENTER);
        workbench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        workbench.inventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 4));
        workbench.inventory().setStackInSlot(1, new ItemStack(QMItems.NIOBIUM_INGOT.get(), 2));
        workbench.inventory().setStackInSlot(2, new ItemStack(Items.COPPER_INGOT, 2));
        workbench.inventory().setStackInSlot(3, new ItemStack(Items.REDSTONE, 2));
        workbench.inventory().setStackInSlot(4, new ItemStack(QMItems.SILICON.get()));
        return workbench;
    }

    private static void assertFails(GameTestHelper helper, CommandDispatcher<CommandSourceStack> dispatcher, String command, CommandSourceStack source,
            String what) {
        try {
            dispatcher.execute(command, source);
            helper.fail("the command succeeded for " + what + ": " + command);
        } catch (CommandSyntaxException expected) {
            // The command refused, as it should.
        }
    }
}
