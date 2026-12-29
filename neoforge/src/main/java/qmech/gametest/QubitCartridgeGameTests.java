package qmech.gametest;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.qubit.BellTestApparatusBlockEntity;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.common.qubit.EntanglementSourceBlockEntity;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.QubitCartridgeItem;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Research;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Gates;

import static qmech.common.qubit.QubitMachineBlockEntity.INPUT;
import static qmech.common.qubit.QubitMachineBlockEntity.OUTPUT;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class QubitCartridgeGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos ISOLATED = new BlockPos(8, 2, 8);
    private static final BlochVector ZERO = new BlochVector(0, 0, 1);
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final long TEN_MINUTES = 12_000;

    private QubitCartridgeGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void preparingACartridgeCostsAsMuchAsItsCells(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.QUBIT_GENERATOR.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(CENTER);
        int cost = 3_600;
        generator.inventory().setStackInSlot(INPUT, QMItems.QUBIT_CARTRIDGE.toStack(2));
        generator.energy().setEnergy(cost - 1);
        tick(helper, generator);
        helper.assertTrue(generator.inventory().getStackInSlot(OUTPUT).isEmpty(), "prepared a cartridge short of power");
        helper.assertValueEqual(generator.energy().getEnergyStored(), cost - 1, "energy while waiting");
        generator.energy().setEnergy(cost);
        tick(helper, generator);
        ItemStack prepared = generator.inventory().getStackInSlot(OUTPUT);
        helper.assertTrue(prepared.is(QMItems.QUBIT_CARTRIDGE.get()) && prepared.getCount() == 1, "expected one cartridge, got " + prepared);
        helper.assertValueEqual(prepared.get(QMDataComponents.QUBIT_STATE), QubitState.prepared(ZERO, helper.getLevel().getGameTime()), "prepared state");
        helper.assertValueEqual(prepared.getMaxStackSize(), 1, "prepared stack limit");
        helper.assertValueEqual(generator.inventory().getStackInSlot(INPUT).getCount(), 1, "cartridges left");
        helper.assertValueEqual(generator.energy().getEnergyStored(), 0, "energy after the preparation");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aGateTurnsAnAgedCartridgeExactlyAsItTurnsACell(GameTestHelper helper) {
        helper.setBlock(ISOLATED, QMBlocks.GATE_STATION.get());
        GateStationBlockEntity station = helper.getBlockEntity(ISOLATED);
        QubitState aged = QubitState.prepared(PLUS, helper.getLevel().getGameTime() - TEN_MINUTES);
        station.energy().setEnergy(50 + 1_800);
        ItemStack cell = pass(helper, station, holding(QMItems.QUBIT_CELL.toStack(), aged));
        helper.assertValueEqual(station.energy().getEnergyStored(), 1_800, "energy after the cell");
        ItemStack cartridge = pass(helper, station, holding(QMItems.QUBIT_CARTRIDGE.toStack(), aged));
        helper.assertValueEqual(station.energy().getEnergyStored(), 0, "energy after the cartridge");
        helper.assertTrue(cartridge.is(QMItems.QUBIT_CARTRIDGE.get()), "expected a cartridge, got " + cartridge);
        QubitState state = cartridge.get(QMDataComponents.QUBIT_STATE);
        helper.assertValueEqual(state, cell.get(QMDataComponents.QUBIT_STATE), "cartridge and cell after H");
        // T₂ = 20 min in quiet plains, and H carries what is left along x to z.
        helper.assertTrue(Math.abs(state.vector().z() - Math.exp(-0.5)) < 1e-9, "z after ten minutes and H: " + state.vector().z());
        station.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        QubitState fresh = QubitState.prepared(ZERO, helper.getLevel().getGameTime());
        helper.assertValueEqual(pass(helper, station, holding(QMItems.QUBIT_CARTRIDGE.toStack(), fresh)).get(QMDataComponents.QUBIT_STATE),
                fresh.apply(Gates.H), "fresh cartridge after H");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aStorageKeepsACartridgePerSlotAndSettlesItLikeACell(GameTestHelper helper) {
        helper.setBlock(ISOLATED, QMBlocks.QUBIT_STORAGE.get());
        QubitStorageBlockEntity storage = helper.getBlockEntity(ISOLATED);
        IItemHandler automation = storage.itemCapability(null);
        QubitState aged = QubitState.prepared(PLUS, helper.getLevel().getGameTime() - TEN_MINUTES);
        helper.assertTrue(!automation.insertItem(0, QMItems.QUBIT_CARTRIDGE.toStack(), true).isEmpty(), "an empty cartridge was accepted");
        for (int slot = 0; slot < QubitStorageBlockEntity.SLOT_COUNT - 1; slot++) {
            helper.assertTrue(automation.insertItem(slot, holding(QMItems.QUBIT_CARTRIDGE.toStack(), aged), false).isEmpty(), "slot " + slot + " refused");
        }
        int last = QubitStorageBlockEntity.SLOT_COUNT - 1;
        helper.assertTrue(automation.insertItem(last, holding(QMItems.QUBIT_CELL.toStack(), aged), false).isEmpty(), "a cell was refused");
        helper.assertTrue(!automation.insertItem(0, holding(QMItems.QUBIT_CARTRIDGE.toStack(), aged), true).isEmpty(), "a second cartridge in one slot");
        helper.runAfterDelay(25, () -> {
            ItemStack cell = automation.extractItem(last, 1, false);
            for (int slot = 0; slot < last; slot++) {
                ItemStack cartridge = automation.extractItem(slot, 1, false);
                helper.assertTrue(cartridge.is(QMItems.QUBIT_CARTRIDGE.get()), "expected a cartridge, got " + cartridge);
                helper.assertValueEqual(cartridge.get(QMDataComponents.QUBIT_STATE), cell.get(QMDataComponents.QUBIT_STATE), "state from slot " + slot);
            }
            helper.assertTrue(!cell.get(QMDataComponents.QUBIT_STATE).equals(aged), "the storage never settled its contents");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void machinesThatReadSingleQubitsRefuseCartridges(GameTestHelper helper) {
        ItemStack empty = QMItems.QUBIT_CARTRIDGE.toStack();
        ItemStack prepared = holding(QMItems.QUBIT_CARTRIDGE.toStack(), QubitState.prepared(PLUS));
        for (ItemStack cartridge : List.of(empty, prepared)) {
            helper.assertFalse(MeasurementChamberBlockEntity.SLOTS.get(INPUT).filter().test(cartridge), "Measurement Chamber takes " + cartridge);
            helper.assertFalse(BlochViewerBlockEntity.SLOTS.get(INPUT).filter().test(cartridge), "Bloch Viewer takes " + cartridge);
            helper.assertFalse(EntanglementSourceBlockEntity.SLOTS.get(EntanglementSourceBlockEntity.INPUT).filter().test(cartridge),
                    "Entanglement Source takes " + cartridge);
            helper.assertFalse(BellTestApparatusBlockEntity.SLOTS.get(BellTestApparatusBlockEntity.FIRST).filter().test(cartridge),
                    "Bell Test Apparatus takes " + cartridge);
        }
        helper.assertFalse(GateStationBlockEntity.SLOTS.get(INPUT).filter().test(empty), "Gate Station takes an empty cartridge");
        helper.assertFalse(QubitCellItem.sameKind(prepared, holding(QMItems.QUBIT_CELL.toStack(), QubitState.prepared(PLUS))), "a cartridge gathers cells");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void theWorkbenchPacksOnlyEmptyCells(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        UUID owner = UUID.randomUUID();
        Research.grant(level.getServer(), owner, QMResearch.SUPERPOSITION.location());
        helper.setBlock(CENTER, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity bench = helper.getBlockEntity(CENTER);
        bench.setOwner(owner);
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        bench.inventory().setStackInSlot(0, QMItems.QUBIT_CELL.toStack(16));
        bench.inventory().setStackInSlot(1, QMItems.QUBIT_CELL.toStack(16));
        bench.inventory().setStackInSlot(2, QMItems.QUBIT_CELL.toStack(3));
        bench.inventory().setStackInSlot(3, new ItemStack(Items.IRON_INGOT, 2));
        ItemStack prepared = holding(QMItems.QUBIT_CELL.toStack(), QubitState.prepared(PLUS));
        bench.inventory().setStackInSlot(4, prepared.copy());
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(bench.progress(), 0, "progress with a prepared cell");
                    helper.assertTrue(ItemStack.matches(bench.inventory().getStackInSlot(4), prepared), "the prepared cell was used");
                    bench.inventory().setStackInSlot(4, QMItems.QUBIT_CELL.toStack());
                })
                .thenWaitUntil(() -> {
                    ItemStack output = bench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                    helper.assertTrue(output.is(QMItems.QUBIT_CARTRIDGE.get()) && output.getCount() == 1 && !QubitCellItem.isPrepared(output),
                            "expected an empty cartridge, got " + output);
                })
                .thenExecute(() -> {
                    for (int slot = 0; slot < LaboratoryWorkbenchBlockEntity.INPUT_SLOTS; slot++) {
                        helper.assertTrue(bench.inventory().getStackInSlot(slot).isEmpty(), QubitCartridgeItem.CELLS + " cells leave nothing in slot " + slot);
                    }
                })
                .thenSucceed();
    }

    private static ItemStack holding(ItemStack stack, QubitState state) {
        stack.set(QMDataComponents.QUBIT_STATE, state);
        return stack;
    }

    private static ItemStack pass(GameTestHelper helper, QubitMachineBlockEntity machine, ItemStack stack) {
        machine.inventory().setStackInSlot(INPUT, stack);
        tick(helper, machine);
        return machine.inventory().extractItem(OUTPUT, 1, false);
    }

    private static void tick(GameTestHelper helper, QubitMachineBlockEntity machine) {
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }
}
