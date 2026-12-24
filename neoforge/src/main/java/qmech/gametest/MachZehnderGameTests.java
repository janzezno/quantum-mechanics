package qmech.gametest;

import static qmech.gametest.InterferometerGameTests.EAST;
import static qmech.gametest.InterferometerGameTests.PLATE;
import static qmech.gametest.InterferometerGameTests.SOURCE;
import static qmech.gametest.InterferometerGameTests.SOUTH;
import static qmech.gametest.InterferometerGameTests.detector;
import static qmech.gametest.InterferometerGameTests.laser;
import static qmech.gametest.InterferometerGameTests.seed;
import static qmech.gametest.InterferometerGameTests.send;
import static qmech.gametest.InterferometerGameTests.square;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.PhaseShifterBlockEntity;
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;
import qmech.common.beamline.SinglePhotonDetectorMenu;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Check;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.InterferometerCriterion;
import qmech.common.research.InterferometerResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.datagen.QMResearchProvider;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class MachZehnderGameTests {

    private static final ResourceLocation MATTER_WAVES = QMResearch.MATTER_WAVES.location();
    private static final ResourceLocation MACH_ZEHNDER = QMResearch.MACH_ZEHNDER.location();
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    /** The manual's square at 0°, recorded at its dark port. */
    static final InterferometerResult DARK = new InterferometerResult(650, 2, 2, 600, 0, 0);

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theManualsSquareRecordsADarkPortThatCompletesMachZehnder(GameTestHelper helper) {
        ExperimentCriterion darkPort = definition(helper, MACH_ZEHNDER).criteria().getFirst();
        LaserEmitterBlockEntity laser = square(helper);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        SinglePhotonDetectorBlockEntity east = helper.getBlockEntity(EAST);
        send(laser, QMResearchProvider.MIN_INTERFERENCE_PHOTONS - 1);
        InterferometerResult early = InterferometerResult.of(south);
        assertFailed(helper, darkPort.checks(early), QMLang.CHECK_PHOTONS);

        send(laser, 1);
        InterferometerResult dark = InterferometerResult.of(south);
        helper.assertValueEqual(dark, new InterferometerResult(650, 2, 2, QMResearchProvider.MIN_INTERFERENCE_PHOTONS, 0, 0), "the dark port");
        helper.assertTrue(darkPort.test(dark), "the manual's dark port doesn't pass Mach–Zehnder: " + darkPort.checks(dark));
        InterferometerResult bright = InterferometerResult.of(east);
        helper.assertValueEqual(bright.hits(), bright.emitted(), "the bright port");
        assertFailed(helper, darkPort.checks(bright), QMLang.CHECK_SHARE);

        // Half a turn swaps the ports, and either dark port counts.
        PhaseShifterBlockEntity plate = helper.getBlockEntity(PLATE);
        plate.stepPhase(12);
        send(laser, QMResearchProvider.MIN_INTERFERENCE_PHOTONS);
        helper.assertTrue(darkPort.test(InterferometerResult.of(east)), "the east port at 180° doesn't pass");
        assertFailed(helper, darkPort.checks(InterferometerResult.of(south)), QMLang.CHECK_SHARE);

        // A quarter turn lights both ports equally.
        plate.stepPhase(-6);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 2_000);
        InterferometerResult half = InterferometerResult.of(south);
        helper.assertTrue(Math.abs(half.share() - 0.5) < 5 * half.standardError(), "share at 90°: " + half.share());
        assertFailed(helper, darkPort.checks(half), QMLang.CHECK_SHARE);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aCascadeOfSplittersCannotPassForADarkPort(GameTestHelper helper) {
        // Five splitters in a row, each turning half of what reaches it south: 1/2, 1/4 … 1/32 and 1/32 straight on.
        LaserEmitterBlockEntity laser = laser(helper, SOURCE, Direction.EAST);
        for (int x = 1; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), QMBlocks.BEAM_SPLITTER.get());
            detector(helper, new BlockPos(x, 1, 2), Direction.NORTH);
        }
        detector(helper, new BlockPos(6, 1, 1), Direction.WEST);
        send(laser, 1);
        seed(helper, laser);
        send(laser, 2_000);
        InterferometerResult faint = InterferometerResult.of(helper.getBlockEntity(new BlockPos(5, 1, 2)));
        helper.assertValueEqual(faint.outputs(), 6, "outputs");
        helper.assertValueEqual(faint.splitters(), 5, "splitters");
        helper.assertTrue(faint.share() <= QMResearchProvider.DARK_PORT, "the faintest port isn't faint: " + faint.share());
        assertFailed(helper, definition(helper, MACH_ZEHNDER).criteria().getFirst().checks(faint), QMLang.CHECK_OUTPUTS);
        // Unlike the square, this apparatus has more outputs than splitters, so the menu can't mix them up unnoticed.
        assertMenuCarries(helper, new SinglePhotonDetectorMenu(1, null, null), helper.getBlockEntity(new BlockPos(5, 1, 2)));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aDetectorWithoutARunHasNothingToRecord(GameTestHelper helper) {
        SinglePhotonDetectorBlockEntity lonely = detector(helper, new BlockPos(6, 1, 6), Direction.WEST);
        helper.assertTrue(InterferometerResult.of(lonely) == null, "a detector no laser reaches has a result");
        LaserEmitterBlockEntity laser = square(helper);
        helper.assertTrue(InterferometerResult.of(helper.getBlockEntity(SOUTH)) == null, "a result before the laser traced");
        send(laser, 3);
        helper.assertTrue(InterferometerResult.of(lonely) == null, "a detector outside the run has a result");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void recordGivesTheRecorderThePortAsResearchData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LaserEmitterBlockEntity laser = square(helper);
        SinglePhotonDetectorBlockEntity south = helper.getBlockEntity(SOUTH);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(SOUTH);
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            int containerId = 7;
            player.containerMenu = new SinglePhotonDetectorMenu(containerId, south);
            press(player, containerId, SinglePhotonDetectorMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 0, "Research Data before the first photon");

            send(laser, 40);
            InterferometerResult expected = InterferometerResult.of(south);
            press(player, containerId, SinglePhotonDetectorMenu.BUTTON_RECORD);
            ResearchData data = findData(player);
            helper.assertTrue(data != null, "no Research Data in the inventory after Record");
            helper.assertValueEqual(data.result(), expected, "the recorded result");
            helper.assertValueEqual(data.recorder(), player.getUUID(), "the recorder");

            press(player, containerId, SinglePhotonDetectorMenu.BUTTON_CLEAR);
            helper.assertValueEqual(south.emitted(), 0L, "photons after Clear");
            press(player, containerId, SinglePhotonDetectorMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 1, "Research Data after recording a cleared run");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theDetectorMenuCarriesTheResultTheServerWouldRecord(GameTestHelper helper) {
        LaserEmitterBlockEntity laser = square(helper);
        send(laser, 1);
        CompoundTag saved = laser.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.getCompound("photonRun").putLongArray("counts", new long[] {6_000_000_000L, 5_000_000_000L, 3_000_000_000L});
        laser.loadWithComponents(saved, helper.getLevel().registryAccess());
        SinglePhotonDetectorMenu client = new SinglePhotonDetectorMenu(1, null, null);
        helper.assertTrue(client.result() == null, "a result before any data");
        for (BlockPos pos : List.of(SOUTH, EAST)) {
            assertMenuCarries(helper, client, helper.getBlockEntity(pos));
        }
        helper.assertValueEqual(client.result().absorbed(), 3_000_000_000L, "absorbed across the wire");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void interferometerDataKeepsItsResultThroughSavingAndSyncing(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        InterferometerResult result = new InterferometerResult(650, 2, 2, 5_000_000_000L, 12, 0);
        ItemStack data = ResearchDataItem.create(new ResearchData(result, UUID.randomUUID(), "test"));
        ItemStack loaded = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) data.save(server.registryAccess()));
        helper.assertValueEqual(loaded.get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA), "after saving and loading");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(buf, data);
        helper.assertValueEqual(ItemStack.STREAM_CODEC.decode(buf).get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA),
                "after the network");

        List<Component> lines = new ArrayList<>();
        result.describe(lines);
        helper.assertValueEqual(lines.size(), 5, "tooltip lines: setup, marking, photons, hits, share");
        lines.clear();
        new InterferometerResult(650, 2, 2, 1_000, 200, 300).describe(lines);
        helper.assertValueEqual(lines.size(), 7, "tooltip lines with absorbed photons and the share of detected ones");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void machZehnderWantsADarkPortOfTwoLosslessOutputs(GameTestHelper helper) {
        ResearchDefinition definition = definition(helper, MACH_ZEHNDER);
        helper.assertValueEqual(definition.prerequisites(), List.of(MATTER_WAVES), "Mach–Zehnder's prerequisites");
        helper.assertValueEqual(definition.criteria().size(), 1, "results Mach–Zehnder needs");
        ExperimentCriterion darkPort = definition.criteria().getFirst();
        helper.assertTrue(darkPort.test(DARK), "a dark port doesn't pass");
        helper.assertTrue(darkPort.test(new InterferometerResult(500, 4, 2, 500, 25, 0)), "5% of 500 photons doesn't pass");

        assertFailed(helper, darkPort.checks(new InterferometerResult(650, 2, 3, 600, 0, 0)), QMLang.CHECK_OUTPUTS);
        assertFailed(helper, darkPort.checks(new InterferometerResult(650, 2, 2, 499, 0, 0)), QMLang.CHECK_PHOTONS);
        assertFailed(helper, darkPort.checks(new InterferometerResult(650, 2, 2, 500, 26, 0)), QMLang.CHECK_SHARE);
        assertFailed(helper, darkPort.checks(new InterferometerResult(650, 2, 2, 600, 0, 1)), QMLang.CHECK_ABSORBED);
        assertFailed(helper, darkPort.checks(new InterferometerResult(650, 2, 2, 0, 0, 0)), QMLang.CHECK_PHOTONS, QMLang.CHECK_SHARE);

        helper.assertFalse(darkPort.test(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)),
                "a double-slit run counts");
        ExperimentCriterion fringes = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().getFirst();
        helper.assertFalse(fringes.test(DARK), "an interferometer run counts as fringes");

        helper.assertValueEqual(darkPort.describe().getString(), "Interferometer: 2 outputs, port share ≤ 5%, nothing absorbed, at least 500 photons",
                "the station's line");
        // Readings add digits rather than round across the limit.
        Check share = darkPort.checks(new InterferometerResult(650, 2, 2, 100_000, 5_001, 0)).get(2);
        helper.assertValueEqual(share.value().getString(), "5.001%", "a share just over the limit");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aShareRangeNeedsEnoughPhotonsToSettleIt(GameTestHelper helper) {
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"share\": {\"max\": 0.05}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_photons\": 99, \"share\": {\"max\": 0.05}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_photons\": 100, \"share\": {\"max\": 0.05}}", true);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_photons\": 100, \"share\": {\"min\": 1.5}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"min_photons\": 100, \"share\": {\"max\": -0.1}}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"outputs\": 0}", false);
        assertParses(helper, "{\"type\": \"qmech:interferometer\", \"outputs\": 2, \"lossless\": true}", true);
        helper.assertValueEqual(new InterferometerCriterion(Optional.empty(), 0, MinMaxBounds.Doubles.ANY, false).describe().getString(),
                "Interferometer: any run", "a criterion that accepts anything");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aDarkPortCompletesMachZehnderOnceMatterWavesIsDone(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        helper.assertFalse(Research.isAvailable(server, player, MACH_ZEHNDER), "Mach–Zehnder is open before Matter Waves");
        helper.assertValueEqual(Research.submit(server, player, DARK), List.of(), "credits before Matter Waves");
        Research.grant(server, player, MATTER_WAVES);
        helper.assertTrue(Research.isAvailable(server, player, MACH_ZEHNDER), "Mach–Zehnder isn't open after Matter Waves");
        helper.assertValueEqual(Research.submit(server, player, DARK), List.of(new Research.Credit(MACH_ZEHNDER, 0, true)), "credits for a dark port");
        helper.assertTrue(Research.isComplete(helper.getLevel(), player, MACH_ZEHNDER), "Mach–Zehnder isn't complete");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 400)
    public static void theStationCountsInterferometerData(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Research.grant(helper.getLevel().getServer(), owner, MATTER_WAVES);
        helper.setBlock(CENTER, QMBlocks.RESEARCH_STATION.get());
        ResearchStationBlockEntity station = helper.getBlockEntity(CENTER);
        station.energy().setEnergy(ResearchStationBlockEntity.CAPACITY);
        station.setOwner(owner);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, ResearchDataItem.create(new ResearchData(DARK, owner, "test")));

        helper.succeedWhen(() -> {
            helper.assertValueEqual(station.outcome(), ResearchStationBlockEntity.Outcome.COMPLETED, "the station's outcome");
            helper.assertValueEqual(station.outcomeResearch(), MACH_ZEHNDER, "the outcome's research");
            helper.assertTrue(Research.isComplete(helper.getLevel(), owner, MACH_ZEHNDER), "Mach–Zehnder isn't complete");
        });
    }

    /** Copies the detector's menu data into a client menu, as the network would, and compares the results. */
    static void assertMenuCarries(GameTestHelper helper, SinglePhotonDetectorMenu client, SinglePhotonDetectorBlockEntity detector) {
        ContainerData server = new WideContainerData(detector.menuData());
        for (int i = 0; i < server.getCount(); i++) {
            client.setData(i, (short) server.get(i));
        }
        helper.assertValueEqual(client.result(), InterferometerResult.of(detector), "the result across the wire at " + detector.getBlockPos());
    }

    static void assertFailed(GameTestHelper helper, List<Check> checks, QMLang... failing) {
        Set<Component> failed = checks.stream().filter(check -> !check.passed()).map(Check::label).collect(Collectors.toSet());
        helper.assertValueEqual(failed, Arrays.stream(failing).map(label -> (Component) label.translate()).collect(Collectors.toSet()), "failed checks");
    }

    static void assertParses(GameTestHelper helper, String json, boolean valid) {
        DataResult<ExperimentCriterion> parsed = ExperimentCriterion.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
        helper.assertValueEqual(parsed.result().isPresent(), valid, "whether " + json + " parses (" + parsed.error().map(Object::toString).orElse("no error") + ")");
    }

    static ResearchDefinition definition(GameTestHelper helper, ResourceLocation id) {
        ResearchDefinition definition = Research.registry(helper.getLevel().registryAccess()).get(id);
        if (definition == null) {
            helper.fail("no research " + id);
        }
        return definition;
    }

    @Nullable
    static ResearchData findData(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(QMItems.RESEARCH_DATA.get())) {
                return stack.get(QMDataComponents.RESEARCH_DATA);
            }
        }
        return null;
    }

    static void press(ServerPlayer player, int containerId, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(containerId, button), player);
    }
}
