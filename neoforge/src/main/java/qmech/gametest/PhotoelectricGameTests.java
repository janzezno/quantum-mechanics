package qmech.gametest;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.beamline.BeamParticle;
import qmech.common.beamline.BeamStatus;
import qmech.common.beamline.BeamTrace;
import qmech.common.beamline.BeamlineComponentBlock;
import qmech.common.beamline.Beamline;
import qmech.common.beamline.LightFilter;
import qmech.common.beamline.LightSetup;
import qmech.common.beamline.LightSourceBlockEntity;
import qmech.common.beamline.PhotoelectricCellBlockEntity;
import qmech.common.beamline.PhotoelectricCellMenu;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.ExperimentCriterion;
import qmech.common.research.PhotoelectricResult;
import qmech.common.research.Research;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchDataItem;
import qmech.common.research.ResearchDefinition;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.physics.optics.DeBroglie;

/** The standard setup runs south along x = 1, y = 1: the Light Source at z = 0 and the cell at z = 4, facing it. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class PhotoelectricGameTests {

    private static final BlockPos SOURCE = new BlockPos(1, 1, 0);
    private static final BlockPos CELL = new BlockPos(1, 1, 4);
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final long SEED = 20261222L;
    private static final ResourceLocation PHOTOELECTRIC = QMResearch.PHOTOELECTRIC_EFFECT.location();

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void lightReachesACellThroughGlass(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 2), Blocks.GLASS);
        cellAt(helper, CELL, Direction.NORTH);
        BeamTrace trace = traceLight(helper, SOURCE);
        helper.assertValueEqual(trace.status(), BeamStatus.LIT, "light status");
        helper.assertValueEqual(trace.distance(), 4, "distance to the cell");
        helper.assertValueEqual(trace.target(), helper.absolutePos(CELL), "the cell lit");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void lightReachesThirtyTwoBlocks(GameTestHelper helper) {
        cellAt(helper, new BlockPos(0, 1, 32), Direction.NORTH);
        cellAt(helper, new BlockPos(2, 1, 33), Direction.NORTH);
        assertLight(helper, traceLight(helper, new BlockPos(0, 1, 0)), BeamStatus.LIT, 32);
        assertLight(helper, traceLight(helper, new BlockPos(2, 1, 0)), BeamStatus.NO_CELL, 32);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void anythingElseStopsTheLight(GameTestHelper helper) {
        BlockPos between = new BlockPos(1, 1, 2);
        assertLight(helper, traceLight(helper, SOURCE), BeamStatus.NO_CELL, Beamline.MAX_LENGTH);
        cellAt(helper, CELL, Direction.EAST);
        assertLight(helper, traceLight(helper, SOURCE), BeamStatus.MISALIGNED, 4);
        cellAt(helper, CELL, Direction.SOUTH);
        assertLight(helper, traceLight(helper, SOURCE), BeamStatus.MISALIGNED, 4);
        cellAt(helper, CELL, Direction.NORTH);
        helper.setBlock(between, Blocks.STONE);
        assertLight(helper, traceLight(helper, SOURCE), BeamStatus.BLOCKED, 2);
        // A beamline part is no window: a lamp's light has nothing for slits to work with.
        helper.setBlock(between, QMBlocks.SLIT_PLATE.get().defaultBlockState().setValue(BeamlineComponentBlock.FACING, Direction.SOUTH));
        assertLight(helper, traceLight(helper, SOURCE), BeamStatus.BLOCKED, 2);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void theLightSourceSendsItsIntensityInPhotonsEachTick(GameTestHelper helper) {
        LightSourceBlockEntity source = buildSetup(helper, LightFilter.BLUE, 40);
        PhotoelectricCellBlockEntity cell = helper.getBlockEntity(CELL);
        source.energy().setEnergy(10 * LightSourceBlockEntity.ENERGY_PER_TICK);

        helper.startSequence()
                .thenExecuteAfter(1, () -> helper.assertValueEqual(source.status(), BeamStatus.LIT, "status while shining"))
                .thenExecuteAfter(14, () -> {
                    helper.assertValueEqual(cell.photons(), 400L, "photons from 10 ticks at 40 %");
                    helper.assertValueEqual(cell.setup(), new LightSetup(LightFilter.BLUE, 40), "the run's light");
                    helper.assertValueEqual(source.status(), BeamStatus.OFF, "status once the energy ran out");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aChangedLightStartsANewRun(GameTestHelper helper) {
        LightSourceBlockEntity source = buildSetup(helper, LightFilter.NONE, 100);
        PhotoelectricCellBlockEntity cell = helper.getBlockEntity(CELL);
        helper.onEachTick(() -> source.energy().setEnergy(LightSourceBlockEntity.CAPACITY));
        int[] run = new int[1];

        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    run[0] = cell.run();
                    helper.assertTrue(cell.photons() >= 300, "only " + cell.photons() + " photons in 5 ticks");
                    source.stepFilter(1);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(cell.run(), run[0] + 1, "run after a filter change");
                    helper.assertTrue(cell.photons() <= 300, cell.photons() + " photons in a run 3 ticks old");
                    helper.assertValueEqual(cell.setup().filter(), LightFilter.YELLOW, "filter of the new run");
                    source.stepIntensity(-1);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertValueEqual(cell.run(), run[0] + 2, "run after an intensity change");
                    helper.assertValueEqual(cell.setup().intensity(), 90, "intensity of the new run");
                })
                .thenExecuteAfter(5, () -> helper.assertValueEqual(cell.run(), run[0] + 2, "run with nothing changed"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void brightLightBelowTheThresholdEjectsNoElectrons(GameTestHelper helper) {
        // Green, 546 nm: 2.27 eV a photon, short of sodium's 2.36 eV however many arrive.
        shine(helper, LightFilter.GREEN, 100, 100_000, cell -> {
            helper.assertValueEqual(cell.photons(), 100_000L, "photons");
            helper.assertValueEqual(cell.electrons(), 0L, "electrons from green light");
            helper.assertValueEqual(cell.voltage(), 0.0, "electrometer reading");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void dimLightAboveTheThresholdEjectsElectrons(GameTestHelper helper) {
        // Blue, 436 nm: 2.84 eV a photon. At 10 %, 2,000 photons take 200 ticks and eject about 200 electrons, fewer
        // reaching the anode as it charges.
        shine(helper, LightFilter.BLUE, 10, 2_000, cell -> {
            helper.assertTrue(cell.electrons() >= 100 && cell.electrons() <= 200, cell.electrons() + " electrons from 2,000 blue photons");
            helper.assertTrue(cell.voltage() > 0, "the electrometer didn't charge");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theElectrometerSettlesAtTheStoppingVoltage(GameTestHelper helper) {
        // hf − φ: blue 0.484 V, violet 0.701 V, ultraviolet 1.037 V; all lines together reach ultraviolet's.
        for (LightFilter filter : List.of(LightFilter.BLUE, LightFilter.VIOLET, LightFilter.ULTRAVIOLET, LightFilter.NONE)) {
            int nanometres = filter == LightFilter.NONE ? LightFilter.ULTRAVIOLET.wavelengthNm() : filter.wavelengthNm();
            double stopping = DeBroglie.photonEnergyEv(nanometres / 1e9) - 2.36;
            PhotoelectricCellBlockEntity cell = cellAt(helper, CENTER, Direction.NORTH);
            cell.seedNextRun(SEED);
            cell.receive(helper.getLevel(), new LightSetup(filter, 100), 4_000_000);
            double reading = cell.voltage();
            helper.assertTrue(reading >= stopping && reading < stopping + PhotoelectricCellBlockEntity.VOLTAGE_STEP,
                    filter + " light settled at " + reading + " V, expected " + stopping + " V");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void brightnessOnlyChangesHowFastTheElectrometerCharges(GameTestHelper helper) {
        // The same photons at 100 % or at 10 %, from the same seed: photon for photon the same run.
        PhotoelectricCellBlockEntity bright = cellAt(helper, new BlockPos(0, 1, 1), Direction.NORTH);
        PhotoelectricCellBlockEntity dim = cellAt(helper, new BlockPos(2, 1, 1), Direction.NORTH);
        bright.seedNextRun(SEED);
        dim.seedNextRun(SEED);
        for (int tick = 0; tick < 1_000; tick++) {
            if (tick < 100) {
                bright.receive(helper.getLevel(), new LightSetup(LightFilter.VIOLET, 100), 100);
            }
            dim.receive(helper.getLevel(), new LightSetup(LightFilter.VIOLET, 10), 10);
        }
        helper.assertValueEqual(dim.photons(), bright.photons(), "photons");
        helper.assertValueEqual(dim.electrons(), bright.electrons(), "electrons");
        helper.assertValueEqual(dim.voltage(), bright.voltage(), "electrometer reading");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void dischargeStartsTheRunAgain(GameTestHelper helper) {
        PhotoelectricCellBlockEntity cell = cellAt(helper, CENTER, Direction.NORTH);
        LightSetup light = new LightSetup(LightFilter.ULTRAVIOLET, 100);
        cell.receive(helper.getLevel(), light, 20_000);
        int run = cell.run();
        helper.assertTrue(cell.voltage() > 0.5, "the electrometer didn't charge: " + cell.voltage() + " V");
        cell.discharge(helper.getLevel());
        helper.assertValueEqual(cell.run(), run + 1, "run after Discharge");
        helper.assertValueEqual(cell.setup(), light, "light after Discharge");
        helper.assertValueEqual(cell.photons(), 0L, "photons after Discharge");
        helper.assertValueEqual(cell.electrons(), 0L, "electrons after Discharge");
        helper.assertValueEqual(cell.voltage(), 0.0, "electrometer reading after Discharge");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aCellKeepsItsRunThroughSaveAndLoad(GameTestHelper helper) {
        LightSourceBlockEntity source = buildSetup(helper, LightFilter.VIOLET, 50);
        PhotoelectricCellBlockEntity cell = helper.getBlockEntity(CELL);
        source.energy().setEnergy(10 * LightSourceBlockEntity.ENERGY_PER_TICK);

        helper.runAfterDelay(15, () -> {
            ServerLevel level = helper.getLevel();
            helper.assertValueEqual(cell.photons(), 500L, "photons before saving");
            CompoundTag saved = cell.saveWithFullMetadata(level.registryAccess());
            BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(CELL), cell.getBlockState(), saved, level.registryAccess());
            if (!(loaded instanceof PhotoelectricCellBlockEntity reloaded)) {
                helper.fail("loading the saved data gave " + loaded);
                return;
            }
            helper.assertValueEqual(reloaded.run(), cell.run(), "run");
            helper.assertValueEqual(reloaded.setup(), cell.setup(), "light");
            helper.assertValueEqual(reloaded.photons(), cell.photons(), "photons");
            helper.assertValueEqual(reloaded.electrons(), cell.electrons(), "electrons");
            helper.assertValueEqual(reloaded.voltage(), cell.voltage(), "electrometer reading");

            // Two copies of the saved run carry on identically: what follows depends on the seed and the count only.
            BlockEntity twin = BlockEntity.loadStatic(helper.absolutePos(CELL), cell.getBlockState(), saved, level.registryAccess());
            PhotoelectricCellBlockEntity copy = (PhotoelectricCellBlockEntity) twin;
            reloaded.receive(level, reloaded.setup(), 5_000);
            copy.receive(level, copy.setup(), 5_000);
            helper.assertValueEqual(reloaded.run(), cell.run(), "run after carrying on");
            helper.assertValueEqual(copy.electrons(), reloaded.electrons(), "electrons of two loaded copies");
            helper.assertValueEqual(copy.voltage(), reloaded.voltage(), "readings of two loaded copies");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theCellMenuCarriesCountsPastSixteenBits(GameTestHelper helper) {
        PhotoelectricCellBlockEntity cell = cellAt(helper, CENTER, Direction.NORTH);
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
        helper.assertValueEqual(client.light(), new LightSetup(LightFilter.ULTRAVIOLET, 70), "light");
        helper.assertValueEqual(client.photons(), 5_000_000_000L, "photons");
        helper.assertValueEqual(client.electrons(), 300_000_000L, "electrons");
        helper.assertValueEqual(client.voltage(), 1.0371, "electrometer reading");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void recordGivesTheRecorderTheRunAsResearchData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PhotoelectricCellBlockEntity cell = cellAt(helper, CENTER, Direction.NORTH);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = helper.absolutePos(CENTER);
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            int containerId = 7;
            player.containerMenu = new PhotoelectricCellMenu(containerId, cell);
            press(player, containerId, PhotoelectricCellMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 0, "Research Data before the first photon");

            cell.receive(level, new LightSetup(LightFilter.GREEN, 100), 12_000);
            PhotoelectricResult expected = PhotoelectricResult.of(cell);
            press(player, containerId, PhotoelectricCellMenu.BUTTON_RECORD);
            ResearchData data = findData(player);
            helper.assertTrue(data != null, "no Research Data in the inventory after Record");
            helper.assertValueEqual(data.result(), expected, "the recorded result");
            helper.assertValueEqual(data.recorder(), player.getUUID(), "the recorder");

            press(player, containerId, PhotoelectricCellMenu.BUTTON_DISCHARGE);
            helper.assertValueEqual(cell.photons(), 0L, "photons after Discharge");
            press(player, containerId, PhotoelectricCellMenu.BUTTON_RECORD);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.RESEARCH_DATA.get()), 1, "Research Data after recording a discharged run");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void photoelectricDataKeepsItsResultThroughSavingAndSyncing(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        PhotoelectricResult result = new PhotoelectricResult(LightFilter.VIOLET, 30, 123_456L, 7_890L, 0.7012);
        ItemStack data = ResearchDataItem.create(new ResearchData(result, UUID.randomUUID(), "test"));
        ItemStack loaded = ItemStack.parseOptional(server.registryAccess(), (CompoundTag) data.save(server.registryAccess()));
        helper.assertValueEqual(loaded.get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA), "after saving and loading");
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
        ItemStack.STREAM_CODEC.encode(buf, data);
        helper.assertValueEqual(ItemStack.STREAM_CODEC.decode(buf).get(QMDataComponents.RESEARCH_DATA), data.get(QMDataComponents.RESEARCH_DATA),
                "after the network");
        List<Component> lines = new ArrayList<>();
        result.describe(lines);
        helper.assertValueEqual(lines.size(), 4, "tooltip lines: light, photons, electrons, electrometer");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void photoelectricEffectWantsBrightLightThatEjectsNothingAndDimLightThatEjectsSome(GameTestHelper helper) {
        List<ExperimentCriterion> criteria = definition(helper, PHOTOELECTRIC).criteria();
        ExperimentCriterion bright = criteria.get(0);
        ExperimentCriterion dim = criteria.get(1);

        PhotoelectricCellBlockEntity cell = cellAt(helper, CENTER, Direction.NORTH);
        cell.seedNextRun(SEED);
        cell.receive(helper.getLevel(), new LightSetup(LightFilter.GREEN, 100), 50_000);
        PhotoelectricResult green = PhotoelectricResult.of(cell);
        cell.receive(helper.getLevel(), new LightSetup(LightFilter.BLUE, 10), 8_000);
        PhotoelectricResult blue = PhotoelectricResult.of(cell);
        helper.assertTrue(bright.test(green), "bright green light that ejected nothing doesn't count: " + green);
        helper.assertFalse(dim.test(green), "bright green light counts as dim light: " + green);
        helper.assertTrue(dim.test(blue), "dim blue light that ejected electrons doesn't count: " + blue);
        helper.assertFalse(bright.test(blue), "dim blue light counts as bright: " + blue);

        helper.assertFalse(bright.test(new PhotoelectricResult(LightFilter.GREEN, 100, 49_999, 0, 0)), "49,999 photons count");
        helper.assertFalse(bright.test(new PhotoelectricResult(LightFilter.GREEN, 90, 50_000, 0, 0)), "90 % counts as full intensity");
        helper.assertFalse(bright.test(new PhotoelectricResult(LightFilter.BLUE, 100, 50_000, 1, 0.001)), "one electron counts as none");
        helper.assertTrue(dim.test(new PhotoelectricResult(LightFilter.BLUE, 10, 5_000, 300, 0.3)), "300 electrons at 10 % don't count");
        helper.assertFalse(dim.test(new PhotoelectricResult(LightFilter.BLUE, 20, 5_000, 350, 0.35)), "20 % counts as dim");
        helper.assertFalse(dim.test(new PhotoelectricResult(LightFilter.BLUE, 10, 5_000, 299, 0.299)), "299 electrons count");
        helper.assertFalse(bright.test(ResearchGameTests.measured(BeamParticle.PHOTON, 2, 0, 600, 0.97, 0.03, true)), "a double-slit run counts");
        ExperimentCriterion fringes = definition(helper, QMResearch.WAVE_PARTICLE_DUALITY.location()).criteria().get(0);
        helper.assertFalse(fringes.test(green), "a photoelectric run counts as fringes");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void twoRunsCompletePhotoelectricEffectAndOpenWaveParticleDuality(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID player = UUID.randomUUID();
        ResourceLocation duality = QMResearch.WAVE_PARTICLE_DUALITY.location();
        helper.assertTrue(Research.isAvailable(server, player, PHOTOELECTRIC), "Photoelectric Effect isn't open from the start");
        helper.assertFalse(Research.isAvailable(server, player, duality), "Wave–Particle Duality is open before Photoelectric Effect");

        PhotoelectricResult dark = new PhotoelectricResult(LightFilter.YELLOW, 100, 50_000, 0, 0);
        PhotoelectricResult dim = new PhotoelectricResult(LightFilter.VIOLET, 10, 4_000, 310, 0.31);
        helper.assertValueEqual(Research.submit(server, player, dark), List.of(new Research.Credit(PHOTOELECTRIC, 0, false)), "credits for bright light");
        helper.assertValueEqual(Research.submit(server, player, dim), List.of(new Research.Credit(PHOTOELECTRIC, 1, true)), "credits for dim light");
        helper.assertTrue(Research.isComplete(helper.getLevel(), player, PHOTOELECTRIC), "Photoelectric Effect isn't complete");
        helper.assertTrue(Research.isAvailable(server, player, duality), "Wave–Particle Duality isn't open after Photoelectric Effect");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 400)
    public static void theStationCountsPhotoelectricData(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(CENTER, QMBlocks.RESEARCH_STATION.get());
        ResearchStationBlockEntity station = helper.getBlockEntity(CENTER);
        station.energy().setEnergy(ResearchStationBlockEntity.CAPACITY);
        station.setOwner(owner);
        PhotoelectricResult dark = new PhotoelectricResult(LightFilter.GREEN, 100, 50_000, 0, 0);
        station.inventory().setStackInSlot(ResearchStationBlockEntity.INPUT_SLOT, ResearchDataItem.create(new ResearchData(dark, owner, "test")));

        helper.succeedWhen(() -> {
            helper.assertValueEqual(station.outcome(), ResearchStationBlockEntity.Outcome.COUNTED, "the station's outcome");
            helper.assertValueEqual(station.outcomeResearch(), PHOTOELECTRIC, "the outcome's research");
            helper.assertValueEqual(Research.progress(helper.getLevel().getServer(), owner).metCriteria(PHOTOELECTRIC), Set.of(0), "criteria met");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void theLaserEmitterNeedsPhotoelectricEffect(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, owner, new ItemStack(Items.IRON_INGOT, 4), new ItemStack(Items.LAPIS_LAZULI, 2),
                new ItemStack(Items.GLASS), new ItemStack(Items.REDSTONE, 2), new ItemStack(QMItems.SILICON.get()));

        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(workbench.progress(), 0, "progress without the research");
                    helper.assertValueEqual(workbench.missingResearch(), PHOTOELECTRIC, "the research the workbench waits for");
                    Research.grant(helper.getLevel().getServer(), owner, PHOTOELECTRIC);
                })
                .thenWaitUntil(() -> {
                    ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                    helper.assertTrue(output.is(QMItems.LASER_EMITTER.get()), "output is " + output);
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void thePhotoelectricKitNeedsNoResearch(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = workbench(helper, UUID.randomUUID(), new ItemStack(Items.IRON_INGOT, 4), new ItemStack(Items.GLASS),
                new ItemStack(Items.LANTERN), new ItemStack(Items.REDSTONE, 2), new ItemStack(Items.COPPER_INGOT));
        helper.succeedWhen(() -> {
            ItemStack output = workbench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(output.is(QMItems.LIGHT_SOURCE.get()), "output is " + output);
        });
    }

    private static LightSourceBlockEntity buildSetup(GameTestHelper helper, LightFilter filter, int intensity) {
        helper.setBlock(SOURCE, QMBlocks.LIGHT_SOURCE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        LightSourceBlockEntity source = helper.getBlockEntity(SOURCE);
        source.setFilter(filter);
        source.setIntensity(intensity);
        cellAt(helper, CELL, Direction.NORTH).seedNextRun(SEED);
        return source;
    }

    /** Shines for a few ticks first, so the cell takes its light from a real Light Source. */
    private static void shine(GameTestHelper helper, LightFilter filter, int intensity, int photons,
            Consumer<PhotoelectricCellBlockEntity> check) {
        LightSourceBlockEntity source = buildSetup(helper, filter, intensity);
        PhotoelectricCellBlockEntity cell = helper.getBlockEntity(CELL);
        source.energy().setEnergy(5 * LightSourceBlockEntity.ENERGY_PER_TICK);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(cell.photons(), 5L * intensity, "photons from the Light Source");
            helper.assertValueEqual(cell.setup(), new LightSetup(filter, intensity), "the run's light");
            cell.receive(helper.getLevel(), cell.setup(), photons - 5 * intensity);
            check.accept(cell);
            helper.succeed();
        });
    }

    private static PhotoelectricCellBlockEntity cellAt(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, QMBlocks.PHOTOELECTRIC_CELL.get().defaultBlockState().setValue(BeamlineComponentBlock.FACING, facing));
        return helper.getBlockEntity(pos);
    }

    private static BeamTrace traceLight(GameTestHelper helper, BlockPos source) {
        return Beamline.traceLight(helper.getLevel(), helper.absolutePos(source), Direction.SOUTH);
    }

    private static void assertLight(GameTestHelper helper, BeamTrace trace, BeamStatus status, int distance) {
        helper.assertValueEqual(trace.status(), status, "light status");
        helper.assertValueEqual(trace.distance(), distance, "distance for " + status);
    }

    private static LaboratoryWorkbenchBlockEntity workbench(GameTestHelper helper, UUID owner, ItemStack... ingredients) {
        helper.setBlock(CENTER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity workbench = helper.getBlockEntity(CENTER);
        workbench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        workbench.setOwner(owner);
        for (int slot = 0; slot < ingredients.length; slot++) {
            workbench.inventory().setStackInSlot(slot, ingredients[slot]);
        }
        return workbench;
    }

    private static ResearchDefinition definition(GameTestHelper helper, ResourceLocation id) {
        ResearchDefinition definition = Research.registry(helper.getLevel().registryAccess()).get(id);
        if (definition == null) {
            helper.fail("no research " + id);
        }
        return definition;
    }

    @Nullable
    private static ResearchData findData(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(QMItems.RESEARCH_DATA.get())) {
                return stack.get(QMDataComponents.RESEARCH_DATA);
            }
        }
        return null;
    }

    private static void press(ServerPlayer player, int containerId, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(containerId, button), player);
    }
}
