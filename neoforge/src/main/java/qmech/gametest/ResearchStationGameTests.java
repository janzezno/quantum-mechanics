package qmech.gametest;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamSetup;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.QuantumAnalyzerMenu;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.network.ResearchProgressPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.DoubleSlitResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchPaper;
import qmech.common.research.ResearchPaperItem;
import qmech.common.research.ResearchProgress;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.research.ResearchStationBlockEntity.Job;
import qmech.common.research.ResearchStationBlockEntity.Outcome;
import qmech.common.research.ResearchStationMenu;
import qmech.physics.optics.DeBroglie;
import qmech.physics.optics.ScreenGeometry;
import qmech.physics.optics.SlitAperture;
import qmech.physics.optics.SlitExperiment;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ResearchStationGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos BESIDE = new BlockPos(2, 1, 1);
    private static final ResourceLocation PHOTOELECTRIC = QMResearch.PHOTOELECTRIC_EFFECT.location();
    private static final ResourceLocation DUALITY = QMResearch.WAVE_PARTICLE_DUALITY.location();
    private static final ResourceLocation MATTER_WAVES = QMResearch.MATTER_WAVES.location();
    private static final ResourceLocation SPIN = QMResearch.SPIN.location();
    private static final ResourceLocation SUPERPOSITION = QMResearch.SUPERPOSITION.location();
    private static final ResourceLocation MACH_ZEHNDER = QMResearch.MACH_ZEHNDER.location();
    private static final ResourceLocation QUANTUM_ERASER = QMResearch.QUANTUM_ERASER.location();
    /** Long enough for the slowest job to finish, with room for the batch to start. */
    static final int TIMEOUT = 3 * ResearchStationBlockEntity.STUDY_TIME;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void recordingARunGivesTheRecorderResearchDataWithTheRun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, QMBlocks.DETECTION_SCREEN.get());
        helper.setBlock(BESIDE, QMBlocks.QUANTUM_ANALYZER.get());
        DetectionScreenBlockEntity screen = helper.getBlockEntity(CENTER);
        screen.seedNextRun(20261222L);
        screen.receive(level, redLaser(), 600);
        DoubleSlitResult expected = DoubleSlitResult.of(screen);

        // Created and removed within this tick, before the screen sends its hits, which a mock player can't receive.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos analyzer = helper.absolutePos(BESIDE);
            player.moveTo(analyzer.getX() + 0.5, analyzer.getY(), analyzer.getZ() + 1.5);
            int containerId = 7;
            player.containerMenu = new QuantumAnalyzerMenu(containerId, player.getInventory(), ContainerLevelAccess.create(level, analyzer), screen);
            MenuActionPayload.dispatch(new MenuButtonPayload(containerId, QuantumAnalyzerMenu.BUTTON_RECORD), player);

            ItemStack recorded = findItem(player, QMItems.RESEARCH_DATA.get());
            ResearchData data = recorded.get(QMDataComponents.RESEARCH_DATA);
            helper.assertTrue(data != null, "no Research Data in the inventory after Record");
            helper.assertValueEqual(data.result(), expected, "the recorded result");
            helper.assertValueEqual(data.recorder(), player.getUUID(), "the recorder");
            helper.assertValueEqual(data.recorderName(), player.getGameProfile().getName(), "the recorder's name");

            MenuActionPayload.dispatch(new MenuButtonPayload(containerId, QuantumAnalyzerMenu.BUTTON_CLEAR), player);
            MenuActionPayload.dispatch(new MenuButtonPayload(containerId, QuantumAnalyzerMenu.BUTTON_RECORD), player);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 1, "Research Data after recording a cleared run");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void researchItemsKeepTheirContentsThroughSavingAndSyncing(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ItemStack data = dataFor(UUID.randomUUID(), ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true));
        ItemStack paper = ResearchPaperItem.create(DUALITY, Optional.of("Ada"));
        for (ItemStack stack : List.of(data, paper)) {
            Tag saved = stack.save(server.registryAccess());
            ItemStack loaded = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) saved);
            helper.assertTrue(ItemStack.isSameItemSameComponents(loaded, stack), "after saving and loading: " + loaded + " for " + stack);

            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
            ItemStack.STREAM_CODEC.encode(buf, stack);
            ItemStack received = ItemStack.STREAM_CODEC.decode(buf);
            helper.assertTrue(ItemStack.isSameItemSameComponents(received, stack), "after the network: " + received + " for " + stack);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 2 * TIMEOUT)
    public static void theStationCountsItsOwnersDataTowardTheirResearch(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        MinecraftServer server = helper.getLevel().getServer();
        Research.grant(server, owner, PHOTOELECTRIC);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT,
                dataFor(owner, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)));

        helper.startSequence()
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.COUNTED, DUALITY))
                .thenExecute(() -> {
                    helper.assertTrue(station.inventory().getStackInSlot(ResearchStationBlockEntity.INPUT_SLOT).isEmpty(), "the data wasn't used up");
                    helper.assertTrue(station.inventory().getStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT).isEmpty(), "the data went to the output");
                    helper.assertValueEqual(Research.progress(server, owner).metCriteria(DUALITY), Set.of(0), "criteria met");
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT,
                            dataFor(owner, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 1, 600, 0.04, 0.06, true)));
                })
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.COMPLETED, DUALITY))
                .thenExecute(() -> helper.assertTrue(Research.progress(server, owner).isComplete(DUALITY), "Wave–Particle Duality isn't complete"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = TIMEOUT)
    public static void dataThatProvesNothingNewGoesToTheOutput(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        // A visibility of 0.5 is neither fringes nor fringes lost.
        ItemStack data = dataFor(owner, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.5, 0.05, true));
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, data.copy());
        helper.startSequence()
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.NOTHING_NEW, null))
                .thenExecute(() -> {
                    assertMovedToOutput(helper, station, data);
                    helper.assertValueEqual(Research.progress(helper.getLevel().getServer(), owner), ResearchProgress.NONE, "progress");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = TIMEOUT)
    public static void theStationRefusesDataAnotherPlayerRecorded(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        UUID recorder = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        ItemStack data = dataFor(recorder, ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true));
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, data.copy());
        helper.startSequence()
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.NOT_YOURS, null))
                .thenExecute(() -> {
                    assertMovedToOutput(helper, station, data);
                    MinecraftServer server = helper.getLevel().getServer();
                    helper.assertValueEqual(Research.progress(server, owner), ResearchProgress.NONE, "the owner's progress");
                    helper.assertValueEqual(Research.progress(server, recorder), ResearchProgress.NONE, "the recorder's progress");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = TIMEOUT)
    public static void aStationNobodyPlacedTeachesNobody(GameTestHelper helper) {
        ResearchStationBlockEntity station = station(helper, null);
        ItemStack paper = ResearchPaperItem.create(DUALITY, Optional.empty());
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, paper.copy());
        helper.startSequence()
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.NO_OWNER, null))
                .thenExecute(() -> assertMovedToOutput(helper, station, paper))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = TIMEOUT)
    public static void theStationStartsNoAnalysisWhileTheOutputIsFull(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        ItemStack theirs = dataFor(UUID.randomUUID(), ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true));
        ItemStack blocking = dataFor(UUID.randomUUID(), ResearchGameTests.measured(BeamParticle.PHOTON, 2, 1, 600, 0.04, 0.06, true));
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, theirs.copy());
        station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, blocking.copy());
        helper.startSequence()
                .thenExecuteAfter(ResearchStationBlockEntity.ANALYSE_TIME + 5, () -> {
                    assertOutcome(helper, station, Outcome.OUTPUT_FULL, null);
                    helper.assertValueEqual(station.job(), Job.ANALYSE, "the job waiting for room");
                    helper.assertValueEqual(station.progress(), 0, "progress while the output is full");
                    helper.assertValueEqual(station.energy().getEnergyStored(), ResearchStationBlockEntity.CAPACITY, "energy left while the output is full");
                    helper.assertTrue(ItemStack.matches(station.inventory().getStackInSlot(ResearchStationBlockEntity.INPUT_SLOT), theirs), "the input moved");
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
                })
                .thenExecuteAfter(5, () -> {
                    assertOutcome(helper, station, Outcome.NONE, null);
                    helper.assertTrue(station.progress() > 0, "no progress once the output has room");
                })
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.NOT_YOURS, null))
                .thenExecute(() -> assertMovedToOutput(helper, station, theirs))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = TIMEOUT)
    public static void theStationStartsNoPaperWhileTheOutputIsFull(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        Research.grant(helper.getLevel().getServer(), owner, DUALITY);
        station.setWriteResearch(DUALITY);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.PAPER_SLOT, new ItemStack(Items.PAPER));
        ItemStack blocking = dataFor(UUID.randomUUID(), ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true));
        station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, blocking.copy());
        helper.startSequence()
                .thenExecuteAfter(ResearchStationBlockEntity.WRITE_TIME + 5, () -> {
                    assertOutcome(helper, station, Outcome.OUTPUT_FULL, null);
                    helper.assertValueEqual(station.job(), Job.WRITE, "the job waiting for room");
                    helper.assertValueEqual(station.progress(), 0, "progress while the output is full");
                    helper.assertValueEqual(station.inventory().getStackInSlot(ResearchStationBlockEntity.PAPER_SLOT).getCount(), 1, "Paper left");
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.WROTE, DUALITY))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = TIMEOUT)
    public static void aJobPausesAndKeepsItsProgressWhileTheOutputLacksRoom(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        Research.grant(helper.getLevel().getServer(), owner, DUALITY);
        ItemStack paper = ResearchPaperItem.create(DUALITY, Optional.empty());
        int stack = paper.getMaxStackSize();
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, paper.copy());
        station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, paper.copyWithCount(stack - 1));
        int[] paused = new int[1];
        helper.startSequence()
                .thenExecuteAfter(ResearchStationBlockEntity.STUDY_TIME / 4, () -> {
                    helper.assertValueEqual(station.job(), Job.STUDY, "the job");
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, paper.copyWithCount(2));
                })
                .thenExecuteAfter(1, () -> {
                    assertOutcome(helper, station, Outcome.OUTPUT_FULL, null);
                    paused[0] = station.progress();
                    helper.assertTrue(paused[0] > 0, "the progress was lost");
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(station.progress(), paused[0], "progress while the output lacks room");
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, paper.copyWithCount(stack - 2));
                })
                .thenExecuteAfter(5, () -> helper.assertTrue(station.progress() > paused[0], "no progress once the output has room"))
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.ALREADY_KNOWN, DUALITY))
                .thenExecute(() -> assertMovedToOutput(helper, station, paper.copyWithCount(stack)))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 3 * TIMEOUT)
    public static void theStationWritesPapersOnlyOnResearchItsOwnerCompleted(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        ResearchStationBlockEntity station = station(helper, owner);
        station.setWriteResearch(DUALITY);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.PAPER_SLOT, new ItemStack(Items.PAPER, 2));

        helper.startSequence()
                .thenExecuteAfter(ResearchStationBlockEntity.WRITE_TIME + 5, () -> {
                    helper.assertValueEqual(station.job(), Job.NONE, "the job while the owner lacks the research");
                    helper.assertTrue(station.inventory().getStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT).isEmpty(), "a paper without the research");
                    Research.grant(helper.getLevel().getServer(), owner, DUALITY);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(station.inventory().getStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT).getCount(), 2,
                        "papers written"))
                .thenExecute(() -> {
                    ItemStack papers = station.inventory().getStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT);
                    ResearchPaper paper = papers.get(QMDataComponents.RESEARCH_PAPER);
                    helper.assertTrue(papers.is(QMItems.RESEARCH_PAPER.get()) && paper != null, "the output is " + papers);
                    helper.assertValueEqual(paper.research(), DUALITY, "the papers' research");
                    helper.assertTrue(station.inventory().getStackInSlot(ResearchStationBlockEntity.PAPER_SLOT).isEmpty(), "Paper left over");
                    assertOutcome(helper, station, Outcome.WROTE, DUALITY);
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 3 * TIMEOUT)
    public static void aPaperTeachesItsResearchOnlyOnceThePrerequisitesAreDone(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        MinecraftServer server = helper.getLevel().getServer();
        ResearchStationBlockEntity station = station(helper, owner);
        ItemStack paper = ResearchPaperItem.create(MATTER_WAVES, Optional.of("Ada"));
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, paper.copyWithCount(2));

        helper.startSequence()
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.NEEDS_PREREQUISITES, MATTER_WAVES))
                .thenExecute(() -> {
                    assertMovedToOutput(helper, station, paper.copyWithCount(2));
                    helper.assertFalse(Research.progress(server, owner).isComplete(MATTER_WAVES), "learned without the prerequisite");
                    Research.grant(server, owner, DUALITY);
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
                    station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, paper.copyWithCount(2));
                })
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.LEARNED, MATTER_WAVES))
                .thenExecute(() -> {
                    helper.assertTrue(Research.progress(server, owner).isComplete(MATTER_WAVES), "Matter Waves isn't complete");
                    helper.assertValueEqual(station.inventory().getStackInSlot(ResearchStationBlockEntity.INPUT_SLOT).getCount(), 1, "papers left");
                })
                .thenWaitUntil(() -> assertOutcome(helper, station, Outcome.ALREADY_KNOWN, MATTER_WAVES))
                .thenExecute(() -> assertMovedToOutput(helper, station, paper))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyTheOwnerPicksWhatTheStationWrites(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResearchStationBlockEntity station = station(helper, null);
        // Created and removed within this tick; it owns nothing that sends it mod payloads.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(CENTER);
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            int pick = Research.menuValue(level.registryAccess(), DUALITY);

            ResearchStationMenu strangers = (ResearchStationMenu) station.createMenu(3, player.getInventory(), player);
            player.containerMenu = strangers;
            helper.assertFalse(strangers.viewerIsOwner(), "a stranger counts as the owner");
            MenuActionPayload.dispatch(new MenuButtonPayload(3, pick), player);
            helper.assertTrue(station.writeResearch() == null, "a stranger picked " + station.writeResearch());

            station.setOwner(player.getUUID());
            ResearchStationMenu owners = (ResearchStationMenu) station.createMenu(4, player.getInventory(), player);
            player.containerMenu = owners;
            helper.assertTrue(owners.viewerIsOwner(), "the owner doesn't count as the owner");
            MenuActionPayload.dispatch(new MenuButtonPayload(4, pick), player);
            helper.assertValueEqual(station.writeResearch(), DUALITY, "the owner's pick");
            MenuActionPayload.dispatch(new MenuButtonPayload(4, 0), player);
            helper.assertTrue(station.writeResearch() == null, "still writing on " + station.writeResearch() + " after stopping");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theStationKeepsItsJobAndPickThroughSaving(GameTestHelper helper) {
        ResearchStationBlockEntity station = station(helper, UUID.randomUUID());
        station.setWriteResearch(DUALITY);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, ResearchPaperItem.create(DUALITY, Optional.empty()));
        helper.runAfterDelay(10, () -> {
            CompoundTag saved = station.saveWithoutMetadata(helper.getLevel().registryAccess());
            ResearchStationBlockEntity loaded = new ResearchStationBlockEntity(station.getBlockPos(), station.getBlockState());
            loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertValueEqual(loaded.job(), Job.STUDY, "job after loading");
            helper.assertValueEqual(loaded.progress(), station.progress(), "progress after loading");
            helper.assertValueEqual(loaded.writeResearch(), DUALITY, "pick after loading");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theProgressPayloadCarriesAllOfAPlayersProgressAndTheGates(GameTestHelper helper) {
        ResearchProgress progress = ResearchProgress.NONE.complete(DUALITY).meet(MATTER_WAVES, 0).meet(QuantumMechanics.rl("test_other"), 2);
        for (boolean gated : new boolean[] {true, false}) {
            ByteBuf buf = Unpooled.buffer();
            ResearchProgressPayload.STREAM_CODEC.encode(buf, new ResearchProgressPayload(progress, gated));
            helper.assertValueEqual(ResearchProgressPayload.STREAM_CODEC.decode(buf), new ResearchProgressPayload(progress, gated), "payload after the network");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void noProgressGoesToAConnectionThatCantCarryIt(GameTestHelper helper) {
        // A login or a change syncs a player's progress; to a connection without the mod's channels nothing may be sent.
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            MockPlayerChannels.withoutChannels(player, () -> {
                helper.assertFalse(Research.sync(player), "progress was sent to a connection without the channel");
                helper.assertTrue(Research.grant(helper.getLevel().getServer(), player.getUUID(), DUALITY), "granting changed nothing");
            });
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theTreeListsPrerequisitesFirstAndSurvivesACycle(GameTestHelper helper) {
        List<ResourceLocation> shipped = Research.inTreeOrder(Research.registry(helper.getLevel().registryAccess()).asLookup());
        helper.assertValueEqual(shipped, List.of(PHOTOELECTRIC, DUALITY, MATTER_WAVES, MACH_ZEHNDER, SPIN, QUANTUM_ERASER, SUPERPOSITION),
                "the shipped tree");

        ResearchDefinition duality = Research.registry(helper.getLevel().registryAccess()).get(DUALITY);
        ResourceLocation a = QuantumMechanics.rl("test_a");
        ResourceLocation b = QuantumMechanics.rl("test_b");
        ResourceLocation c = QuantumMechanics.rl("test_c");
        ResourceLocation loopX = QuantumMechanics.rl("test_loop_x");
        ResourceLocation loopY = QuantumMechanics.rl("test_loop_y");
        Map<ResourceLocation, ResearchDefinition> definitions = new LinkedHashMap<>();
        definitions.put(c, new ResearchDefinition(Items.PAPER, List.of(a, b), duality.criteria()));
        definitions.put(b, new ResearchDefinition(Items.PAPER, List.of(a), duality.criteria()));
        definitions.put(a, new ResearchDefinition(Items.PAPER, List.of(), duality.criteria()));
        definitions.put(loopX, new ResearchDefinition(Items.PAPER, List.of(loopY), duality.criteria()));
        definitions.put(loopY, new ResearchDefinition(Items.PAPER, List.of(loopX), duality.criteria()));
        List<ResourceLocation> order = Research.inTreeOrder(definitions);
        helper.assertValueEqual(order.size(), 5, "research listed");
        helper.assertTrue(order.indexOf(a) < order.indexOf(b) && order.indexOf(b) < order.indexOf(c), "prerequisites after what needs them: " + order);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theStationFindsWhatResearchUnlocksInTheRecipes(GameTestHelper helper) {
        helper.assertValueEqual(Research.unlocks(helper.getLevel().getRecipeManager(), DUALITY).stream().map(ItemStack::getItem).toList(),
                List.of(QMItems.ELECTRON_GUN.get(), QMItems.POWER_LASER.get()), "items Wave–Particle Duality unlocks");
        helper.assertValueEqual(Research.unlocks(helper.getLevel().getRecipeManager(), MATTER_WAVES).stream().map(ItemStack::getItem).toList(),
                List.of(QMItems.ATOM_OVEN.get(), QMItems.BEAM_SPLITTER.get(), QMItems.MIRROR.get(), QMItems.PHASE_SHIFTER.get(),
                        QMItems.SINGLE_PHOTON_DETECTOR.get(), QMItems.SPIN_DETECTOR.get(), QMItems.STERN_GERLACH_MAGNET.get()), "items Matter Waves unlocks");
        helper.assertValueEqual(Research.unlocks(helper.getLevel().getRecipeManager(), SPIN).stream().map(ItemStack::getItem).toList(),
                List.of(QMItems.BLOCH_VIEWER.get(), QMItems.GATE_STATION.get(), QMItems.MEASUREMENT_CHAMBER.get(),
                        QMItems.QUBIT_CELL.get(), QMItems.QUBIT_GENERATOR.get()),
                "items Spin unlocks");
        helper.assertValueEqual(Research.unlocks(helper.getLevel().getRecipeManager(), SUPERPOSITION).stream().map(ItemStack::getItem).toList(),
                List.of(QMItems.BELL_TEST_APPARATUS.get(), QMItems.CRYOCOOLER.get(), QMItems.CRYOSTAT_CASING.get(),
                        QMItems.CRYOSTAT_PORT.get(), QMItems.DECOHERENCE_SHIELD.get(),
                        QMItems.DILUTION_REFRIGERATOR.get(), QMItems.ENTANGLEMENT_SOURCE.get(), QMItems.MIXING_CHAMBER.get(), QMItems.NIOBIUM_CABLE.get(),
                        QMItems.QUANTUM_SCANNER.get(), QMItems.QUBIT_CARTRIDGE.get(), QMItems.QUBIT_STORAGE.get(), QMItems.SCANNER_DOCK.get()),
                "items Superposition unlocks");
        helper.assertValueEqual(Research.unlocks(helper.getLevel().getRecipeManager(), MACH_ZEHNDER).stream().map(ItemStack::getItem).toList(),
                List.of(QMItems.POLARIZER.get(), QMItems.WAVE_PLATE.get()), "items Mach–Zehnder unlocks");
        helper.assertValueEqual(Research.unlocks(helper.getLevel().getRecipeManager(), QUANTUM_ERASER), List.of(), "items Quantum Eraser unlocks");
        List<Item> beamline = Research.unlocks(helper.getLevel().getRecipeManager(), PHOTOELECTRIC).stream().map(ItemStack::getItem).toList();
        helper.assertValueEqual(beamline, List.of(QMItems.DETECTION_SCREEN.get(), QMItems.LASER_EMITTER.get(), QMItems.PHOTONIC_GENERATOR.get(),
                QMItems.QUANTUM_ANALYZER.get(), QMItems.SELENIUM_SOLAR_CELL.get(), QMItems.SILICON_SOLAR_CELL.get(), QMItems.SLIT_PLATE.get(),
                QMItems.WHICH_PATH_DETECTOR.get()), "items Photoelectric Effect unlocks");
        helper.succeed();
    }

    static ResearchStationBlockEntity station(GameTestHelper helper, @Nullable UUID owner) {
        helper.setBlock(CENTER, QMBlocks.RESEARCH_STATION.get());
        ResearchStationBlockEntity station = helper.getBlockEntity(CENTER);
        station.energy().setEnergy(ResearchStationBlockEntity.CAPACITY);
        station.setOwner(owner);
        return station;
    }

    static ItemStack dataFor(UUID recorder, DoubleSlitResult result) {
        return ResearchDataItem.create(new ResearchData(result, recorder, "test"));
    }

    static void assertOutcome(GameTestHelper helper, ResearchStationBlockEntity station, Outcome outcome, @Nullable ResourceLocation research) {
        helper.assertValueEqual(station.outcome(), outcome, "the station's outcome");
        if (research != null) {
            helper.assertValueEqual(station.outcomeResearch(), research, "the outcome's research");
        }
    }

    private static void assertMovedToOutput(GameTestHelper helper, ResearchStationBlockEntity station, ItemStack item) {
        helper.assertTrue(station.inventory().getStackInSlot(ResearchStationBlockEntity.INPUT_SLOT).isEmpty(), "the input still holds "
                + station.inventory().getStackInSlot(ResearchStationBlockEntity.INPUT_SLOT));
        ItemStack output = station.inventory().getStackInSlot(ResearchStationBlockEntity.OUTPUT_SLOT);
        helper.assertTrue(ItemStack.matches(output, item), "the output holds " + output + ", not " + item);
    }

    private static ItemStack findItem(ServerPlayer player, Item item) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    static BeamSetup redLaser() {
        double red = 650 / 1e9;
        ScreenGeometry screen = new ScreenGeometry(8, DetectionScreenBlockEntity.WIDTH_METRES, DetectionScreenBlockEntity.BINS);
        return new BeamSetup(BeamParticle.PHOTON, DeBroglie.photonEnergyEv(red), new SlitExperiment(red, SlitAperture.doubleSlit(20e-6, 70e-6), screen, 0));
    }
}
