package qmech.gametest;

import io.netty.buffer.Unpooled;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import qmech.QuantumMechanics;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.common.qubit.BlochViewerMenu;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Research;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.MeasurementBasis;

import static qmech.common.qubit.QubitMachineBlockEntity.INPUT;
import static qmech.common.qubit.QubitMachineBlockEntity.OUTPUT;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class BlochViewerGameTests {

    private static final BlockPos VIEWER = new BlockPos(1, 1, 1);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void generatorAndHadamardGiveAnEstimateNearPositiveX(GameTestHelper helper) {
        BlockPos first = VIEWER.west();
        BlockPos second = VIEWER.east();
        helper.setBlock(first, QMBlocks.QUBIT_GENERATOR.get());
        helper.setBlock(second, QMBlocks.GATE_STATION.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(first);
        GateStationBlockEntity station = helper.getBlockEntity(second);
        BlochViewerBlockEntity viewer = viewer(helper);
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        for (int i = 0; i < 3_000; i++) {
            cell = pass(helper, viewer, pass(helper, station, pass(helper, generator, cell)));
        }
        helper.assertValueEqual(viewer.counted(), 3_000L, "fresh preparations");
        BlochVector estimate = viewer.estimate();
        // 1,000 samples per axis give a standard error of at most 0.032 on Y and Z.
        helper.assertTrue(estimate != null && estimate.x() > 0.98 && Math.abs(estimate.y()) < 0.13 && Math.abs(estimate.z()) < 0.13,
                "expected |+⟩ near +X, got " + estimate);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyFreshCellsAdvanceTheCycleAndEachCollapsesOnce(GameTestHelper helper) {
        BlochViewerBlockEntity viewer = viewer(helper);
        ItemStack cell = pass(helper, viewer, prepared(BlochVector.MIXED));
        assertMeasured(helper, cell, MeasurementBasis.X);
        helper.assertTrue(viewer.estimate() == null, "one cell revealed an estimate");
        cell = pass(helper, viewer, cell);
        assertMeasured(helper, cell, MeasurementBasis.Y);
        helper.assertValueEqual(viewer.notCounted(), 1L, "repeated measurement");
        helper.assertValueEqual(viewer.counted(), 1L, "count after a repeated measurement");
        assertMeasured(helper, pass(helper, viewer, prepared(BlochVector.MIXED)), MeasurementBasis.Y);
        helper.assertTrue(viewer.estimate() == null, "estimate before measuring Z");
        assertMeasured(helper, pass(helper, viewer, prepared(BlochVector.MIXED)), MeasurementBasis.Z);
        BlochVector estimate = viewer.estimate();
        helper.assertTrue(estimate != null && Math.abs(estimate.length() - 1) < 1e-10, "three samples should project onto the surface");
        assertMeasured(helper, pass(helper, viewer, cell), MeasurementBasis.X);
        helper.assertValueEqual(viewer.estimate(), estimate, "a repeated measurement changed the estimate");
        viewer.clear();
        helper.assertValueEqual(viewer.notCounted(), 0L, "uncounted after Clear");
        assertMeasured(helper, pass(helper, viewer, prepared(BlochVector.MIXED)), MeasurementBasis.X);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyEstimateTracksTheObservedOutcomesEvenMidCycle(GameTestHelper helper) {
        BlochViewerBlockEntity viewer = viewer(helper);
        // A mixed input has no preferred direction. Its actual outcomes still give a noisy, changing estimate.
        int[] zeros = new int[3];
        int[] ones = new int[3];
        for (int i = 0; i < 30; i++) {
            ItemStack out = pass(helper, viewer, prepared(BlochVector.MIXED));
            BlochVector collapsed = out.get(QMDataComponents.QUBIT_STATE).vector();
            int axis = i % 3;
            if (collapsed.x() + collapsed.y() + collapsed.z() > 0) {
                zeros[axis]++;
            } else {
                ones[axis]++;
            }
            if (i >= 2) {
                BlochVector expected = BlochVector.fromMeasurements(zeros[0], ones[0], zeros[1], ones[1], zeros[2], ones[2]);
                helper.assertValueEqual(viewer.estimate(), expected, "estimate after " + (i + 1) + " cells");
            }
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void viewerWaitsForAPreparedCellPowerAndOutputSpace(GameTestHelper helper) {
        BlochViewerBlockEntity viewer = viewer(helper);
        helper.assertFalse(viewer.inventory().isItemValid(INPUT, QMItems.QUBIT_CELL.toStack()), "accepted an empty cell");
        viewer.inventory().setStackInSlot(INPUT, prepared(BlochVector.MIXED));
        viewer.energy().setEnergy(49);
        tick(helper, viewer);
        helper.assertValueEqual(viewer.counted(), 0L, "measurements without enough power");
        viewer.energy().setEnergy(100);
        tick(helper, viewer);
        viewer.inventory().setStackInSlot(INPUT, prepared(BlochVector.MIXED));
        tick(helper, viewer);
        helper.assertValueEqual(viewer.counted(), 1L, "measurements with blocked output");
        helper.assertValueEqual(viewer.energy().getEnergyStored(), 50, "FE left after one cell");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void savedViewerResumesMidCycleWithTheSameDraws(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlochViewerBlockEntity viewer = viewer(helper);
        for (int i = 0; i < 5; i++) {
            pass(helper, viewer, prepared(BlochVector.MIXED));
        }
        pass(helper, viewer, pass(helper, viewer, prepared(BlochVector.MIXED)));
        pass(helper, viewer, prepared(BlochVector.MIXED));
        CompoundTag tag = viewer.saveWithFullMetadata(level.registryAccess());
        BlochViewerBlockEntity loaded = (BlochViewerBlockEntity) BlockEntity.loadStatic(viewer.getBlockPos(), viewer.getBlockState(), tag,
                level.registryAccess());
        helper.assertTrue(loaded != null, "viewer failed to load");
        helper.assertValueEqual(loaded.estimate(), viewer.estimate(), "saved estimate");
        helper.assertValueEqual(loaded.notCounted(), 1L, "saved repeats");
        helper.assertValueEqual(loaded.counted(), 7L, "saved samples");
        for (int i = 0; i < 20; i++) {
            ItemStack a = pass(helper, viewer, prepared(BlochVector.MIXED));
            ItemStack b = pass(helper, loaded, prepared(BlochVector.MIXED));
            helper.assertValueEqual(b.get(QMDataComponents.QUBIT_STATE), a.get(QMDataComponents.QUBIT_STATE), "outcome " + i);
            helper.assertValueEqual(loaded.estimate(), viewer.estimate(), "estimate " + i);
        }
        tag.putLongArray("ones", new long[] {1, 3, 1});
        viewer.loadWithComponents(tag, level.registryAccess());
        helper.assertTrue(viewer.counted() == 0 && viewer.estimate() == null, "accepted more Y ones than measurements");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void hologramSyncIncludesOnlyTheEstimateAndClearsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlochViewerBlockEntity viewer = viewer(helper);
        BlochViewerBlockEntity client = new BlochViewerBlockEntity(viewer.getBlockPos(), viewer.getBlockState());
        pass(helper, viewer, prepared(BlochVector.MIXED));
        helper.assertValueEqual(viewer.getUpdateTag(level.registryAccess()).getAllKeys(), Set.of("redstone_control"), "single cell update");
        for (int i = 0; i < 2; i++) {
            pass(helper, viewer, prepared(BlochVector.MIXED));
        }
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(viewer.getBlockPos(), QMBlocks.BLOCH_VIEWER.get()), "no hologram update scheduled");
        CompoundTag update = viewer.getUpdateTag(level.registryAccess());
        helper.assertValueEqual(update.getAllKeys(), Set.of("redstone_control", "hologram"), "hologram fields");
        client.handleUpdateTag(update, level.registryAccess());
        helper.assertValueEqual(client.estimate(), viewer.estimate(), "hologram estimate");
        viewer.clear();
        client.handleUpdateTag(viewer.getUpdateTag(level.registryAccess()), level.registryAccess());
        helper.assertTrue(client.estimate() == null, "stale hologram after Clear");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void menuReceivesSignedCoordinatesAndWideCountsAndClearsTheRun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlochViewerBlockEntity viewer = viewer(helper);
        CompoundTag tag = viewer.saveWithFullMetadata(level.registryAccess());
        tag.putLong("counted", 6_000_000_000L);
        tag.putLong("not_counted", 5_000_000_000L);
        tag.putLongArray("ones", new long[] {1_500_000_000L, 750_000_000L, 1_000_000_000L});
        viewer.loadWithComponents(tag, level.registryAccess());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            RegistryFriendlyByteBuf extra = new RegistryFriendlyByteBuf(Unpooled.EMPTY_BUFFER, level.registryAccess(), ConnectionType.NEOFORGE);
            BlochViewerMenu client = new BlochViewerMenu(5, player.getInventory(), extra);
            helper.assertTrue(client.estimate() == null, "initial menu estimate");
            WideContainerData data = new WideContainerData(viewer.menuData());
            for (int i = 0; i < data.getCount(); i++) {
                client.setData(i, (short) data.get(i));
            }
            helper.assertValueEqual(client.counted(), 6_000_000_000L, "menu samples");
            helper.assertValueEqual(client.notCounted(), 5_000_000_000L, "menu repeats");
            helper.assertValueEqual(client.estimate(), new Vec3(-0.5, 0.25, 0), "menu estimate");

            BlockPos pos = viewer.getBlockPos();
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            player.containerMenu = viewer.createMenu(5, player.getInventory(), player);
            MenuActionPayload.dispatch(new MenuButtonPayload(5, 99), player);
            helper.assertValueEqual(viewer.counted(), client.counted(), "unknown button changed the run");
            MenuActionPayload.dispatch(new MenuButtonPayload(5, BlochViewerMenu.BUTTON_CLEAR), player);
            helper.assertTrue(viewer.counted() == 0 && viewer.notCounted() == 0 && viewer.estimate() == null, "Clear left a run");
        } finally {
            player.containerMenu = player.inventoryMenu;
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void superpositionUnlocksTheViewer(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        Research.grant(helper.getLevel().getServer(), owner, QMResearch.SPIN.location());
        helper.setBlock(VIEWER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity bench = helper.getBlockEntity(VIEWER);
        bench.setOwner(owner);
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        ItemStack[] ingredients = {new ItemStack(Items.IRON_INGOT, 4), new ItemStack(QMItems.NIOBIUM_INGOT.get(), 2), new ItemStack(Items.GLASS, 2),
                new ItemStack(QMItems.SILICON.get(), 2), new ItemStack(Items.AMETHYST_SHARD)};
        for (int slot = 0; slot < ingredients.length; slot++) {
            bench.inventory().setStackInSlot(slot, ingredients[slot]);
        }
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(bench.progress(), 0, "progress before Superposition");
                    helper.assertTrue(QMResearch.SUPERPOSITION.location().equals(bench.missingResearch()), "wrong research gate");
                    Research.grant(helper.getLevel().getServer(), owner, QMResearch.SUPERPOSITION.location());
                })
                .thenWaitUntil(() -> helper.assertTrue(bench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT)
                        .is(QMItems.BLOCH_VIEWER.get()), "expected a Bloch Viewer"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, timeoutTicks = 800)
    public static void guidePowersTheHopperLineWithRoomForTheHologram(GameTestHelper helper) {
        ChestBlockEntity output = MeasurementChamberGameTests.hopperLine(helper, QMBlocks.BLOCH_VIEWER.get(), new BlockPos(3, 2, 0));
        BlockPos pos = new BlockPos(2, 2, 0);
        BlochViewerBlockEntity viewer = helper.getBlockEntity(pos);
        viewer.seedNextRun(2026);
        helper.assertTrue(helper.getBlockState(pos.above()).isAir(), "blocked hologram");
        helper.succeedWhen(() -> {
            helper.assertTrue(!output.getItem(26).isEmpty(), "waiting for a chest of measured cells");
            helper.assertValueEqual(viewer.counted(), 27L, "counted preparations");
            helper.assertTrue(viewer.estimate() != null && viewer.estimate().x() > 0.7, "expected a rough +X estimate");
        });
    }

    private static BlochViewerBlockEntity viewer(GameTestHelper helper) {
        helper.setBlock(VIEWER, QMBlocks.BLOCH_VIEWER.get());
        BlochViewerBlockEntity viewer = helper.getBlockEntity(VIEWER);
        viewer.seedNextRun(2026);
        return viewer;
    }

    private static void assertMeasured(GameTestHelper helper, ItemStack cell, MeasurementBasis basis) {
        QubitState state = cell.get(QMDataComponents.QUBIT_STATE);
        helper.assertTrue(state != null && state.measured() && (state.vector().equals(basis.eigenstate(0)) || state.vector().equals(basis.eigenstate(1))),
                "expected collapse in " + basis + ", got " + state);
    }

    private static ItemStack prepared(BlochVector vector) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(vector));
        return cell;
    }

    private static void tick(GameTestHelper helper, QubitMachineBlockEntity machine) {
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    private static ItemStack pass(GameTestHelper helper, QubitMachineBlockEntity machine, ItemStack cell) {
        machine.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        machine.inventory().setStackInSlot(INPUT, cell);
        tick(helper, machine);
        ItemStack out = machine.inventory().extractItem(OUTPUT, 1, false);
        helper.assertTrue(out.is(QMItems.QUBIT_CELL.get()) && machine.inventory().getStackInSlot(INPUT).isEmpty(), "expected one output and no input");
        return out;
    }
}
