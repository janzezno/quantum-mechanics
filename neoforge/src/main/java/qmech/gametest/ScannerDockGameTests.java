package qmech.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.RedstoneControl;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMScannerTargets;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.ScannerDockBlockEntity;
import qmech.common.scanner.ScannerDockMenu;
import qmech.common.scanner.ScannerSettings;
import qmech.physics.quantum.BlochVector;

import static qmech.common.scanner.ScannerDockBlockEntity.INPUT;
import static qmech.common.scanner.ScannerDockBlockEntity.OUTPUT;
import static qmech.common.scanner.ScannerDockBlockEntity.SCANNER;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ScannerDockGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyPlayersCanMoveTheScanner(GameTestHelper helper) {
        ScannerDockBlockEntity dock = place(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new ScannerDockMenu(1, player.getInventory(), dock);
        ItemStack scanner = scanner(0, 0);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, dock.getBlockPos(), Direction.UP);
        helper.assertTrue(items != null, "dock exposes its item handler");
        helper.assertTrue(!items.isItemValid(SCANNER, scanner) && !items.insertItem(SCANNER, scanner, false).isEmpty(), "pipes cannot dock");
        helper.assertTrue(!items.insertItem(INPUT, new ItemStack(QMItems.QUBIT_CELL.get()), false).isEmpty(), "empty cells refused");
        ItemStack cell = prepared(123);
        helper.assertTrue(items.insertItem(INPUT, cell, true).isEmpty() && items.getStackInSlot(INPUT).isEmpty(), "simulation left input empty");
        helper.assertTrue(items.insertItem(INPUT, cell, false).isEmpty(), "one prepared cell queued");
        tick(helper, dock);
        helper.assertTrue(!menu.hasScanner() && items.getStackInSlot(INPUT).getCount() == 1, "waits for the scanner");
        player.getInventory().setItem(9, scanner);
        menu.quickMoveStack(player, ScannerDockBlockEntity.SLOTS.size());
        helper.assertTrue(menu.hasScanner() && player.getInventory().getItem(9).isEmpty(), "shift-click docks");
        helper.assertTrue(items.extractItem(SCANNER, 1, false).isEmpty() && items.extractItem(INPUT, 1, false).isEmpty(), "pipes cannot take either");
        dock.setRedstoneControl(RedstoneControl.NEVER);
        tick(helper, dock);
        helper.assertValueEqual(menu.magazine().total(), 0, "redstone pauses loading");
        dock.setRedstoneControl(RedstoneControl.IGNORED);
        tick(helper, dock);
        helper.assertValueEqual(menu.magazine().prepared(), List.of(QubitState.prepared(PLUS, 123)), "menu sees the original state and clock");
        ItemStack taken = menu.quickMoveStack(player, SCANNER);
        helper.assertTrue(!menu.hasScanner() && taken.is(QMItems.QUANTUM_SCANNER.get()), "shift-click retrieves the scanner");
        helper.assertValueEqual(taken.get(QMDataComponents.PROBE_MAGAZINE).total(), 1, "the cell leaves with the scanner");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void fullOutputsAndFullMagazinesKeepEveryCell(GameTestHelper helper) {
        ScannerDockBlockEntity dock = place(helper);
        ItemStack scanner = scanner(235, 17);
        dock.inventory().setStackInSlot(SCANNER, scanner);
        dock.inventory().setStackInSlot(INPUT, prepared(300));
        dock.inventory().setStackInSlot(OUTPUT, new ItemStack(QMItems.QUBIT_CELL.get(), 15));
        tick(helper, dock);
        helper.assertValueEqual(magazine(dock).spent(), 16, "only one shell fit");
        helper.assertValueEqual(dock.inventory().getStackInSlot(OUTPUT).getCount(), 16, "stack capped at 16");
        helper.assertValueEqual(magazine(dock).prepared().getLast(), QubitState.prepared(PLUS, 300), "one input filled the free place");
        dock.inventory().setStackInSlot(INPUT, prepared(301));
        tick(helper, dock);
        helper.assertValueEqual(magazine(dock).total(), 252, "blocked magazine stays full");
        helper.assertValueEqual(dock.inventory().getStackInSlot(INPUT).getCount(), 1, "blocked input untouched");

        var copy = new ScannerDockBlockEntity(dock.getBlockPos(), dock.getBlockState());
        copy.loadWithComponents(dock.saveWithoutMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertValueEqual(magazine(copy), magazine(dock), "saved states and spent count");
        helper.assertValueEqual(copy.inventory().getStackInSlot(INPUT).get(QMDataComponents.QUBIT_STATE), QubitState.prepared(PLUS, 301), "saved input");
        IItemHandler items = dock.itemCapability(Direction.DOWN);
        ItemStack shells = items.extractItem(OUTPUT, 64, false);
        helper.assertTrue(shells.is(QMItems.QUBIT_CELL.get()) && !shells.has(QMDataComponents.QUBIT_STATE) && shells.getCount() == 16, "16 empties");
        tick(helper, dock);
        helper.assertValueEqual(magazine(dock).spent(), 0, "remaining shells out");
        helper.assertValueEqual(dock.inventory().getStackInSlot(OUTPUT).getCount(), 16, "second stack of 16");
        helper.assertValueEqual(magazine(dock).prepared().getFirst().time(), 1L, "oldest still first");
        helper.assertValueEqual(magazine(dock).prepared().getLast().time(), 301L, "queued cell loaded last");
        helper.assertValueEqual(magazine(dock).total(), 237, "235 original cells plus two inputs");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aFullScannerWaitsWhileHoppersFeedAndDrainTheDock(GameTestHelper helper) {
        ScannerDockBlockEntity dock = place(helper);
        dock.inventory().setStackInSlot(SCANNER, scanner(251, 1));
        dock.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.INPUT);
        dock.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BOTTOM, SideMode.OUTPUT);
        helper.setBlock(CENTER.above(), Blocks.HOPPER);
        helper.setBlock(CENTER.below(), Blocks.HOPPER);
        HopperBlockEntity source = helper.getBlockEntity(CENTER.above());
        source.setItem(0, prepared(300));
        source.setItem(1, prepared(301));
        helper.runAfterDelay(25, () -> {
            helper.assertValueEqual(magazine(dock).prepared().size(), 252, "seven scans ready");
            helper.assertValueEqual(magazine(dock).prepared().getLast().time(), 300L, "the first hopper cell fit");
            helper.assertValueEqual(dock.inventory().getStackInSlot(INPUT).get(QMDataComponents.QUBIT_STATE).time(), 301L, "the second waits");
            helper.assertContainerContains(CENTER.below(), QMItems.QUBIT_CELL.get());
            helper.assertTrue(dock.inventory().getStackInSlot(OUTPUT).isEmpty(), "the hopper took the shell");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void breakingTheDockReturnsTheLoadedScannerAndBothBuffers(GameTestHelper helper) {
        ScannerDockBlockEntity dock = place(helper);
        dock.inventory().setStackInSlot(SCANNER, scanner(236, 16));
        dock.inventory().setStackInSlot(INPUT, prepared(300));
        dock.inventory().setStackInSlot(OUTPUT, new ItemStack(QMItems.QUBIT_CELL.get(), 16));
        ProbeMagazine before = magazine(dock);
        helper.getLevel().destroyBlock(dock.getBlockPos(), true);
        helper.assertItemEntityCountIs(QMItems.SCANNER_DOCK.get(), CENTER, 2, 1);
        helper.assertItemEntityCountIs(QMItems.QUANTUM_SCANNER.get(), CENTER, 2, 1);
        helper.assertItemEntityCountIs(QMItems.QUBIT_CELL.get(), CENTER, 2, 17);
        List<ItemStack> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(dock.getBlockPos()).inflate(1))
                .stream().map(ItemEntity::getItem).toList();
        helper.assertTrue(drops.stream().anyMatch(stack -> before.equals(stack.get(QMDataComponents.PROBE_MAGAZINE))), "dropped magazine intact");
        helper.assertTrue(drops.stream().anyMatch(stack -> QubitState.prepared(PLUS, 300).equals(stack.get(QMDataComponents.QUBIT_STATE))),
                "queued cell keeps its clock");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 440)
    public static void aSpentScanRefillsItselfThroughTheGeneratorAndHGate(GameTestHelper helper) {
        ScannerDockBlockEntity dock = place(helper);
        helper.setBlock(CENTER.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.NORTH));
        helper.setBlock(CENTER.west().north(), QMBlocks.QUBIT_GENERATOR.get());
        helper.setBlock(CENTER.north(), QMBlocks.GATE_STATION.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(CENTER.west().north());
        GateStationBlockEntity gate = helper.getBlockEntity(CENTER.north());
        route(generator, Direction.SOUTH, Direction.EAST);
        route(gate, Direction.WEST, Direction.SOUTH);
        route(dock, Direction.NORTH, Direction.WEST);
        int shots = QuantumScannerItem.SHOTS;
        generator.energy().setEnergy(shots * QubitGeneratorBlockEntity.ENERGY_PER_CELL);
        gate.energy().setEnergy(shots * GateStationBlockEntity.ENERGY_PER_CELL);
        ItemStack scanner = scanner(shots, 0);
        ScannerSettings settings = ScannerSettings.DEFAULT.withTarget(QMScannerTargets.MONAZITE);
        scanner.set(QMDataComponents.SCANNER_SETTINGS, settings);
        QuantumScannerItem.Scan scan = QuantumScannerItem.spend(helper.getLevel(), Vec3.atCenterOf(dock.getBlockPos()), scanner,
                QMScannerTargets.MONAZITE, new double[3], new SplittableRandom(7));
        dock.inventory().setStackInSlot(SCANNER, scanner);
        helper.assertValueEqual(magazine(dock).spent(), shots, "one spent scan to start");
        helper.succeedWhen(() -> {
            ProbeMagazine magazine = magazine(dock);
            helper.assertValueEqual(magazine.prepared().size(), shots, "one scan reloaded");
            helper.assertValueEqual(magazine.spent(), 0, "no shells left");
            helper.assertTrue(magazine.prepared().stream().allMatch(cell -> cell.vector().x() > 0.99), "all cells passed through H");
            ItemStack loaded = dock.inventory().getStackInSlot(SCANNER);
            helper.assertValueEqual(loaded.get(QMDataComponents.SCANNER_SETTINGS), settings, "target preserved");
            helper.assertValueEqual(loaded.get(QMDataComponents.SCAN_READING), scan.reading(), "last reading preserved");
            helper.assertContainerEmpty(CENTER.west());
            helper.assertTrue(dock.inventory().getStackInSlot(OUTPUT).isEmpty(), "no extra shells");
        });
    }

    private static ScannerDockBlockEntity place(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.SCANNER_DOCK.get());
        return helper.getBlockEntity(CENTER);
    }

    private static void tick(GameTestHelper helper, ScannerDockBlockEntity dock) {
        MachineBlockEntity.serverTick(helper.getLevel(), dock.getBlockPos(), dock.getBlockState(), dock);
    }

    private static void route(MachineBlockEntity machine, Direction from, Direction toward) {
        machine.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.of(machine.facing(), from), SideMode.INPUT);
        machine.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.of(machine.facing(), toward), SideMode.OUTPUT);
        machine.sideConfig().setEject(true);
    }

    private static ItemStack scanner(int count, int spent) {
        List<QubitState> cells = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            cells.add(QubitState.prepared(PLUS, i));
        }
        ItemStack scanner = new ItemStack(QMItems.QUANTUM_SCANNER.get());
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(cells, spent));
        return scanner;
    }

    private static ProbeMagazine magazine(ScannerDockBlockEntity dock) {
        return dock.inventory().getStackInSlot(SCANNER).getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
    }

    private static ItemStack prepared(long stamp) {
        ItemStack cell = new ItemStack(QMItems.QUBIT_CELL.get());
        cell.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(PLUS, stamp));
        return cell;
    }
}
