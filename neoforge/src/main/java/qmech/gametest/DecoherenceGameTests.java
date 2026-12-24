package qmech.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.qubit.StationGate;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Gates;

/** Every machine stands at the centre of a 17×5×17 space, so no other test's machines or heat reach it. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class DecoherenceGameTests {

    private static final BlockPos CENTER = new BlockPos(8, 2, 8);
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final BlochVector ONE = new BlochVector(0, 0, -1);
    private static final long TEN_MINUTES = 12_000;
    private static final int FIRST_PLAYER_HOTBAR = QubitStorageBlockEntity.SLOT_COUNT + 27;

    private DecoherenceGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aMachineActsOnTheStateDecayedSinceItsStamp(GameTestHelper helper) {
        GateStationBlockEntity station = identityStation(helper);
        long now = helper.getLevel().getGameTime();
        ItemStack out = pass(helper, station, cell(QubitState.prepared(PLUS, now - TEN_MINUTES)));
        QubitState state = out.get(QMDataComponents.QUBIT_STATE);
        Decoherence here = Environments.decoherence(helper.getLevel(), station.getBlockPos());
        helper.assertValueEqual(state, new QubitState(here.evolve(PLUS, 600), false, now).apply(Gates.I), "the cell after I");
        // Quiet plains: T₂ = 20 min, so ten minutes leave e^(−½) of the coherence and a warm equilibrium near the centre.
        assertClose(helper, Math.exp(-0.5), state.vector().x(), 1e-9, "x after ten minutes");
        helper.assertTrue(Math.abs(state.vector().z()) < 1e-3, "z after ten minutes: " + state.vector().z());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void anUnstampedOrFutureCellStartsItsClockUndecayed(GameTestHelper helper) {
        GateStationBlockEntity station = identityStation(helper);
        long now = helper.getLevel().getGameTime();
        for (QubitState state : List.of(QubitState.prepared(PLUS), QubitState.prepared(PLUS, now + 1_000), QubitState.prepared(PLUS, now))) {
            ItemStack out = pass(helper, station, cell(state));
            helper.assertValueEqual(out.get(QMDataComponents.QUBIT_STATE), QubitState.prepared(PLUS, now).apply(Gates.I), "the cell after I from " + state);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theChamberDrawsFromTheDecayedState(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.MEASUREMENT_CHAMBER.get());
        MeasurementChamberBlockEntity chamber = helper.getBlockEntity(CENTER);
        chamber.seedNextRun(2026);
        long now = helper.getLevel().getGameTime();
        int cells = 400;
        for (int i = 0; i < cells; i++) {
            pass(helper, chamber, cell(QubitState.prepared(ONE)));
        }
        helper.assertValueEqual(chamber.count(1), (long) cells, "fresh |1⟩ always gives 1");
        chamber.clear();
        // Six T₁ at room temperature: z ≈ −e⁻⁶, so the outcomes are practically even. Binomial(400, ½): σ = 10.
        for (int i = 0; i < cells; i++) {
            pass(helper, chamber, cell(QubitState.prepared(ONE, now - 6 * TEN_MINUTES)));
        }
        helper.assertTrue(Math.abs(chamber.count(0) - cells / 2) <= 40, "an hour-old |1⟩ isn't even: " + chamber.count(0) + " zeros of " + cells);
        helper.succeed();
    }

    /** After one T₂ (20 min in plains) |+⟩ keeps e⁻¹ of its length; 1,000 samples per axis give a standard error near 0.03. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aCellLeftWarmShrinksOnTheBlochViewer(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.BLOCH_VIEWER.get());
        BlochViewerBlockEntity viewer = helper.getBlockEntity(CENTER);
        viewer.seedNextRun(2026);
        long now = helper.getLevel().getGameTime();
        int cells = 3_000;
        for (int i = 0; i < cells; i++) {
            pass(helper, viewer, cell(QubitState.prepared(PLUS, now)));
        }
        BlochVector fresh = viewer.estimate();
        helper.assertTrue(fresh != null && fresh.x() > 0.9 && length(fresh) > 0.9, "fresh |+⟩ estimate " + fresh);
        viewer.clear();
        viewer.seedNextRun(2027);
        for (int i = 0; i < cells; i++) {
            pass(helper, viewer, cell(QubitState.prepared(PLUS, now - 2 * TEN_MINUTES)));
        }
        BlochVector old = viewer.estimate();
        helper.assertTrue(old != null && Math.abs(old.x() - Math.exp(-1)) < 0.12 && length(old) < 0.55,
                "|+⟩ left 20 min should shrink to about e⁻¹ along +X, got " + old);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theStorageHoldsOnePreparedCellPerSlotAndShowsItsInterior(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper);
        IItemHandler automation = storage.itemCapability(null);
        helper.assertTrue(!automation.insertItem(0, QMItems.QUBIT_CELL.toStack(), true).isEmpty(), "an empty cell was accepted");
        helper.assertTrue(!automation.insertItem(0, new ItemStack(Items.DIAMOND), true).isEmpty(), "a diamond was accepted");
        helper.assertTrue(automation.insertItem(0, cell(QubitState.prepared(PLUS)), false).isEmpty(), "a prepared cell was refused");
        helper.assertTrue(!automation.insertItem(0, cell(QubitState.prepared(PLUS)), true).isEmpty(), "a second cell went into a full slot");
        helper.assertValueEqual(automation.getSlotLimit(0), 1, "slot limit");
        helper.assertValueEqual(automation.getSlots(), 9, "slots");
        // Quiet plains: 288 K, T₁ 10 min, T₂ 20 min.
        helper.assertValueEqual(storage.menuData().get(QubitStorageBlockEntity.DATA_TEMPERATURE), 288_000, "temperature (mK)");
        helper.assertValueEqual(storage.menuData().get(QubitStorageBlockEntity.DATA_T1), 600, "T₁ (s)");
        helper.assertValueEqual(storage.menuData().get(QubitStorageBlockEntity.DATA_T2), 1_200, "T₂ (s)");
        helper.assertTrue(storage.energyCapability(Direction.UP) == null || storage.energyCapability(Direction.UP).getMaxEnergyStored() == 0,
                "the storage takes no power");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(!helper.getBlockState(CENTER).getValue(MachineBlock.ACTIVE), "the storage turned active and would make noise");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theTimeMultiplierScalesAmbientDecayAndTheStorageReadout(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper);
        long now = helper.getLevel().getGameTime();
        double previous = QMConfig.SERVER.coherenceTimeMultiplier.get();
        // Keep the config change within one tick so it cannot affect another test.
        try {
            QMConfig.SERVER.coherenceTimeMultiplier.set(2.0);
            storage.itemCapability(null).insertItem(0, cell(QubitState.prepared(PLUS, now - TEN_MINUTES)), false);
            QubitState state = storage.inventory().getStackInSlot(0).get(QMDataComponents.QUBIT_STATE);
            assertClose(helper, Math.exp(-0.25), state.vector().x(), 1e-9, "ten minutes at T₂ = 40 min");
            helper.assertValueEqual(storage.menuData().get(QubitStorageBlockEntity.DATA_T1), 1_200, "T₁ (s)");
            helper.assertValueEqual(storage.menuData().get(QubitStorageBlockEntity.DATA_T2), 2_400, "T₂ (s)");
        } finally {
            QMConfig.SERVER.coherenceTimeMultiplier.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theStorageChargesTimeOutsideAtItsSurroundingsWhenACellComesIn(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper);
        long now = helper.getLevel().getGameTime();
        Decoherence ambient = Environments.decoherence(helper.getLevel(), storage.getBlockPos());
        storage.itemCapability(null).insertItem(4, cell(QubitState.prepared(PLUS, now - TEN_MINUTES)), false);
        helper.assertValueEqual(storage.inventory().getStackInSlot(4).get(QMDataComponents.QUBIT_STATE),
                new QubitState(ambient.evolve(PLUS, 600), false, now), "the stored cell");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void everyWayOutOfTheStorageSettlesTheCell(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper);
        ServerLevel level = helper.getLevel();
        long in = level.getGameTime();
        Decoherence ambient = Environments.decoherence(level, storage.getBlockPos());
        BlochVector admitted = ambient.evolve(PLUS, 600);
        for (int slot = 0; slot < QubitStorageBlockEntity.SLOT_COUNT; slot++) {
            storage.itemCapability(null).insertItem(slot, cell(QubitState.prepared(PLUS, in - TEN_MINUTES)), false);
        }
        helper.runAfterDelay(40, () -> {
            long out = level.getGameTime();
            QubitState expected = new QubitState(storage.interiorDecoherence().evolve(admitted, (out - in) / QubitState.TICKS_PER_SECOND), false, out);
            helper.assertTrue(!expected.vector().equals(admitted), "no time passed inside");
            assertState(helper, storage.itemCapability(null).extractItem(0, 1, false), expected, "extracted by automation");

            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            try {
                AbstractContainerMenu menu = storage.createMenu(7, player.getInventory(), player);
                player.containerMenu = menu;
                menu.clicked(1, 0, ClickType.PICKUP, player);
                assertState(helper, menu.getCarried(), expected, "picked up");
                menu.setCarried(ItemStack.EMPTY);

                menu.clicked(2, 0, ClickType.QUICK_MOVE, player);
                ItemStack moved = ItemStack.EMPTY;
                for (int index = 0; index < player.getInventory().getContainerSize(); index++) {
                    if (player.getInventory().getItem(index).is(QMItems.QUBIT_CELL.get())) {
                        moved = player.getInventory().getItem(index);
                    }
                }
                assertState(helper, moved, expected, "shift-clicked");
                moved.setCount(0);

                menu.clicked(3, 8, ClickType.SWAP, player);
                helper.assertValueEqual(FIRST_PLAYER_HOTBAR + 8, menu.slots.size() - 1, "the last hotbar slot's menu index");
                assertState(helper, player.getInventory().getItem(8), expected, "swapped to the hotbar");
                player.getInventory().setItem(8, ItemStack.EMPTY);

                menu.setCarried(cell(QubitState.prepared(PLUS)));
                menu.clicked(4, 0, ClickType.PICKUP, player);
                assertState(helper, menu.getCarried(), expected, "swapped with a carried cell");
                assertState(helper, storage.inventory().getStackInSlot(4), QubitState.prepared(PLUS, out), "the cell swapped in");
                menu.setCarried(ItemStack.EMPTY);

                // Clicks check mayPickup, which extracts in simulation and settles on its own. Code that calls
                // quickMoveStack or setStackInSlot directly relies on the hooks of its own.
                menu.quickMoveStack(player, 5);
                ItemStack direct = ItemStack.EMPTY;
                for (int index = 0; index < player.getInventory().getContainerSize(); index++) {
                    if (player.getInventory().getItem(index).is(QMItems.QUBIT_CELL.get())) {
                        direct = player.getInventory().getItem(index);
                    }
                }
                assertState(helper, direct, expected, "moved by quickMoveStack");
                direct.setCount(0);
                ItemStack replaced = storage.inventory().getStackInSlot(6);
                storage.inventory().setStackInSlot(6, ItemStack.EMPTY);
                assertState(helper, replaced, expected, "replaced by setStackInSlot");
            } finally {
                player.containerMenu = player.inventoryMenu;
                level.getServer().getPlayerList().remove(player);
            }

            BlockPos pos = storage.getBlockPos();
            level.destroyBlock(pos, true);
            List<ItemEntity> drops = helper.getEntities(EntityType.ITEM, CENTER, 2);
            int dropped = 0;
            for (ItemEntity drop : drops) {
                ItemStack stack = drop.getItem();
                QubitState state = stack.get(QMDataComponents.QUBIT_STATE);
                if (state != null && !state.vector().equals(PLUS)) {
                    assertState(helper, stack, expected, "dropped");
                    dropped++;
                }
            }
            helper.assertValueEqual(dropped, 2, "decayed cells dropped from slots 7 and 8");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void theStorageSettlesItsCellsWhenItsInteriorChanges(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper);
        ServerLevel level = helper.getLevel();
        long in = level.getGameTime();
        Decoherence quiet = storage.interiorDecoherence();
        storage.itemCapability(null).insertItem(0, cell(QubitState.prepared(PLUS, in)), false);
        // Noise reaches the inside at once; heat takes a while (CryogenicsGameTests), so a generator two blocks away
        // makes the change.
        BlockPos generatorPos = CENTER.north(2);
        helper.setBlock(generatorPos, QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(generatorPos);
        helper.runAfterDelay(20, () -> {
            long placed = level.getGameTime();
            generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
            helper.runAfterDelay(40, () -> {
                Decoherence hot = Environments.decoherence(level, storage.getBlockPos());
                helper.assertTrue(hot.t2() < quiet.t2(), "the burning generator didn't add noise");
                long out = level.getGameTime();
                QubitState state = storage.itemCapability(null).extractItem(0, 1, false).get(QMDataComponents.QUBIT_STATE);
                boolean matched = false;
                // One tick for the generator to light, then within one interval.
                for (long noticed = placed; noticed <= placed + 1 + QubitStorageBlockEntity.SAMPLE_INTERVAL; noticed++) {
                    BlochVector before = quiet.evolve(PLUS, (noticed - in) / QubitState.TICKS_PER_SECOND);
                    matched |= state.equals(new QubitState(hot.evolve(before, (out - noticed) / QubitState.TICKS_PER_SECOND), false, out));
                }
                helper.assertTrue(matched, "the cell wasn't charged quiet then noisy: " + state);
                helper.assertTrue(!state.equals(new QubitState(quiet.evolve(PLUS, (out - in) / QubitState.TICKS_PER_SECOND), false, out)),
                        "the cell was charged quiet throughout");
                helper.succeed();
            });
        });
    }

    private static GateStationBlockEntity identityStation(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.GATE_STATION.get());
        GateStationBlockEntity station = helper.getBlockEntity(CENTER);
        station.stepGate(StationGate.values().length);
        return station;
    }

    private static QubitStorageBlockEntity storage(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.QUBIT_STORAGE.get());
        return helper.getBlockEntity(CENTER);
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static ItemStack pass(GameTestHelper helper, QubitMachineBlockEntity machine, ItemStack cell) {
        machine.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        machine.inventory().setStackInSlot(QubitMachineBlockEntity.INPUT, cell);
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        ItemStack out = machine.inventory().extractItem(QubitMachineBlockEntity.OUTPUT, 1, false);
        helper.assertTrue(out.is(QMItems.QUBIT_CELL.get()), "expected a cell out of " + machine);
        return out;
    }

    private static void assertState(GameTestHelper helper, ItemStack stack, QubitState expected, String what) {
        helper.assertTrue(stack.is(QMItems.QUBIT_CELL.get()), what + ": expected a cell, got " + stack);
        helper.assertValueEqual(stack.get(QMDataComponents.QUBIT_STATE), expected, what);
    }

    private static double length(BlochVector vector) {
        return Math.sqrt(vector.x() * vector.x() + vector.y() * vector.y() + vector.z() * vector.z());
    }

    private static void assertClose(GameTestHelper helper, double expected, double actual, double tolerance, String what) {
        helper.assertTrue(Math.abs(expected - actual) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }
}
