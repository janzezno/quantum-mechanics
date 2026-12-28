package qmech.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.connection.ConnectionType;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.RedstoneControl;
import qmech.common.machine.WideContainerData;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.GateStationMenu;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitSeal;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.StationGate;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Research;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Gate;
import qmech.physics.quantum.Gates;

import static qmech.common.qubit.QubitMachineBlockEntity.INPUT;
import static qmech.common.qubit.QubitMachineBlockEntity.OUTPUT;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class QubitGameTests {

    private static final BlockPos GENERATOR = new BlockPos(0, 1, 1);
    private static final BlockPos STATION = new BlockPos(2, 1, 1);
    private static final BlochVector ZERO = new BlochVector(0, 0, 1);
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final BlochVector MIXED = new BlochVector(-0.2, 0.3, 0.7);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void cellsSaveTheirExactStateAndSendItOnlySealed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack empty = QMItems.QUBIT_CELL.toStack();
        helper.assertValueEqual(empty.getMaxStackSize(), QubitCellItem.EMPTY_STACK, "empty cell stack limit");
        checkTooltip(helper, empty, QMLang.CELL_EMPTY);
        int referenceLength = packet(level, prepared(ZERO)).length;
        List<QubitState> states = new ArrayList<>();
        for (BlochVector vector : List.of(ZERO, PLUS, MIXED, BlochVector.MIXED)) {
            states.add(QubitState.prepared(vector));
            states.add(new QubitState(vector, true, QubitState.UNSTAMPED));
            states.add(new QubitState(vector, false, 123_456_789_012L));
        }
        states.add(QubitState.half(new QubitState.PairHalf(new UUID(0x0123_4567_89AB_CDEFL, 0x7EDC_BA98_7654_3210L), 1, 7)));
        for (QubitState state : states) {
            ItemStack cell = QMItems.QUBIT_CELL.toStack();
            cell.set(QMDataComponents.QUBIT_STATE, state);
            ItemStack loaded = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) cell.save(level.registryAccess()));
            helper.assertValueEqual(loaded.get(QMDataComponents.QUBIT_STATE), state, "saved state");
            checkTooltip(helper, loaded, QMLang.CELL_PREPARED);
            // Every packet has the same length and a fresh nonce, so a client can't compare two cells.
            byte[] first = packet(level, loaded);
            byte[] second = packet(level, loaded);
            helper.assertValueEqual(first.length, referenceLength, "packet length of " + state);
            helper.assertTrue(!Arrays.equals(first, second), "two packets of " + state + " were the same");
            // Nor can it read one: the state's own bytes appear nowhere in the packet.
            ByteBuffer plain = ByteBuffer.allocate(Double.BYTES + Long.BYTES).putDouble(state.vector().z()).putLong(state.time());
            helper.assertTrue(state.vector().z() == 0 || !contains(first, Arrays.copyOfRange(plain.array(), 0, Double.BYTES)), "a packet shows z of " + state);
            helper.assertTrue(!contains(first, Arrays.copyOfRange(plain.array(), Double.BYTES, plain.capacity())), "a packet shows the clock of " + state);
            helper.assertTrue(state.pair() == null || !contains(first, ByteBuffer.allocate(Long.BYTES).putLong(state.pair().id().getMostSignificantBits()).array()),
                    "a packet shows the pair of " + state);
            RegistryFriendlyByteBuf buffer = buffer(level);
            try {
                buffer.writeBytes(first);
                helper.assertValueEqual(ItemStack.STREAM_CODEC.decode(buffer).get(QMDataComponents.QUBIT_STATE), state, "opened by the server");
            } finally {
                buffer.release();
            }
            // A client without the key holds a placeholder and sends the seal back unchanged.
            QubitState view = QubitSeal.clientView(state);
            helper.assertTrue(view.seal() != null && view.vector().equals(BlochVector.MIXED) && !view.measured() && view.time() == QubitState.UNSTAMPED
                            && view.pair() == null,
                    "a client could read " + state + " as " + view);
            ItemStack client = QMItems.QUBIT_CELL.toStack();
            client.set(QMDataComponents.QUBIT_STATE, view);
            checkTooltip(helper, client, QMLang.CELL_PREPARED);
            helper.assertTrue(GateStationBlockEntity.SLOTS.get(INPUT).filter().test(client), "client rejects a prepared cell");
            helper.assertValueEqual(roundTrip(QubitSeal.streamCodec(() -> null), QubitSeal.STREAM_CODEC, view), state, "returned by a client");
        }
        // A seal a client altered, or one from no server, opens to the bare placeholder.
        QubitSeal.Seal seal = QubitSeal.clientView(QubitState.prepared(ZERO)).seal();
        byte[] altered = seal.bytes().clone();
        altered[altered.length - 1] ^= 1;
        helper.assertValueEqual(roundTrip(QubitSeal.STREAM_CODEC, QubitSeal.STREAM_CODEC, QubitState.sealed(new QubitSeal.Seal(altered))), QubitState.HIDDEN,
                "an altered seal");
        helper.assertValueEqual(roundTrip(QubitSeal.streamCodec(() -> null), QubitSeal.STREAM_CODEC, QubitState.prepared(ZERO)), QubitState.HIDDEN,
                "a state sealed without a key");
        helper.succeed();
    }

    /**
     * The creative inventory sends the client's copy of each item it moves, and the server keeps that copy. The seal
     * inside brings the real state back instead of the placeholder.
     */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aCellMovedInTheCreativeInventoryKeepsItsState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        QubitState state = new QubitState(MIXED, true, level.getGameTime() - 100);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.CREATIVE);
            ItemStack client = QMItems.QUBIT_CELL.toStack();
            client.set(QMDataComponents.QUBIT_STATE, QubitSeal.clientView(state));
            RegistryFriendlyByteBuf buffer = buffer(level);
            try {
                ServerboundSetCreativeModeSlotPacket.STREAM_CODEC.encode(buffer, new ServerboundSetCreativeModeSlotPacket(36, client));
                player.connection.handleSetCreativeModeSlot(ServerboundSetCreativeModeSlotPacket.STREAM_CODEC.decode(buffer));
            } finally {
                buffer.release();
            }
            helper.assertValueEqual(player.getInventory().getItem(0).get(QMDataComponents.QUBIT_STATE), state, "the cell in the first hotbar slot");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    /**
     * No two prepared cells compare equal on a client: each remote client's cell has a seal of its own, and a singleplayer
     * client holds the real, clock-stamped states.
     */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void shiftDoubleClickGathersCellsOfOneKind(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        QubitState zero = QubitState.prepared(ZERO, now - 40);
        QubitState plus = new QubitState(PLUS, true, now - 7);
        ItemStack remote = cell(QubitSeal.clientView(zero));
        QubitState remoteState = remote.get(QMDataComponents.QUBIT_STATE);
        helper.assertTrue(!ItemStack.isSameItemSameComponents(remote, cell(QubitSeal.clientView(zero))), "two seals of one state compare equal");
        helper.assertTrue(QubitCellItem.sameKind(remote, cell(QubitSeal.clientView(zero))), "remote client, one state");
        helper.assertTrue(QubitCellItem.sameKind(remote, cell(QubitSeal.clientView(plus))), "remote client, other states");
        helper.assertTrue(QubitCellItem.sameKind(cell(zero), cell(plus)), "singleplayer client, other states");
        ItemStack empty = QMItems.QUBIT_CELL.toStack();
        helper.assertTrue(QubitCellItem.sameKind(empty, QMItems.QUBIT_CELL.toStack()), "empty cells");
        helper.assertTrue(!QubitCellItem.sameKind(remote, empty), "a prepared cell gathers empty ones");
        helper.assertTrue(!QubitCellItem.sameKind(empty, remote), "an empty cell gathers prepared ones");
        ItemStack named = cell(QubitSeal.clientView(zero));
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Bell pair A"));
        ItemStack namedToo = cell(QubitSeal.clientView(plus));
        namedToo.set(DataComponents.CUSTOM_NAME, Component.literal("Bell pair A"));
        helper.assertTrue(!QubitCellItem.sameKind(remote, named), "a renamed cell gathered with plain ones");
        helper.assertTrue(QubitCellItem.sameKind(named, namedToo), "cells with one name");
        helper.assertTrue(!QubitCellItem.sameKind(new ItemStack(Items.STONE), new ItemStack(Items.STONE)), "stone counts as a cell");
        helper.assertTrue(remote.get(QMDataComponents.QUBIT_STATE) == remoteState, "comparing changed the cell");
        helper.succeed();
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static boolean contains(byte[] bytes, byte[] part) {
        for (int start = 0; start + part.length <= bytes.length; start++) {
            if (Arrays.equals(bytes, start, start + part.length, part, 0, part.length)) {
                return true;
            }
        }
        return false;
    }

    private static byte[] packet(ServerLevel level, ItemStack stack) {
        RegistryFriendlyByteBuf buffer = buffer(level);
        try {
            ItemStack.STREAM_CODEC.encode(buffer, stack);
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return bytes;
        } finally {
            buffer.release();
        }
    }

    private static QubitState roundTrip(StreamCodec<ByteBuf, QubitState> sender, StreamCodec<ByteBuf, QubitState> receiver, QubitState state) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            sender.encode(buffer, state);
            return receiver.decode(buffer);
        } finally {
            buffer.release();
        }
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void invalidSavedStatesFailDecoding(GameTestHelper helper) {
        for (String json : List.of("[0,1]", "[0,0,0,0]", "[1,1,0]", "[0,0,1e400]")) {
            helper.assertTrue(QubitState.VECTOR_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).isError(),
                    "decoded an invalid vector " + json);
        }
        for (String json : List.of("[0,0,1]", "{\"vector\": [1,1,0]}", "{\"measured\": true}", "{\"vector\": [0,0,1], \"measured\": 2}")) {
            helper.assertTrue(QubitState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).isError(), "decoded an invalid state " + json);
        }
        helper.assertValueEqual(QubitState.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"vector\": [0,0,-1]}")).getOrThrow(),
                QubitState.prepared(new BlochVector(0, 0, -1)), "a state without the flag is unmeasured");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aNamedCellTravelsThroughPreparationAndHadamardTwice(GameTestHelper helper) {
        helper.setBlock(GENERATOR, QMBlocks.QUBIT_GENERATOR.get());
        helper.setBlock(STATION, QMBlocks.GATE_STATION.get());
        IItemHandler generator = poweredMachine(helper, GENERATOR);
        IItemHandler station = poweredMachine(helper, STATION);
        ItemStack empty = QMItems.QUBIT_CELL.toStack();
        Component name = Component.literal("A");
        empty.set(DataComponents.CUSTOM_NAME, name);
        helper.assertTrue(!station.insertItem(INPUT, empty, true).isEmpty(), "empty cell accepted by station");
        helper.assertTrue(!generator.insertItem(INPUT, new ItemStack(Items.STONE), true).isEmpty(), "generator accepted stone");
        helper.assertTrue(generator.insertItem(INPUT, empty, false).isEmpty(), "generator refused empty cell");
        helper.assertTrue(generator.extractItem(INPUT, 1, false).isEmpty(), "hopper stole the input");
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    ItemStack zero = take(helper, generator, ZERO);
                    helper.assertTrue(!station.insertItem(OUTPUT, zero, true).isEmpty(), "output accepted an insert");
                    helper.assertTrue(station.insertItem(INPUT, zero, false).isEmpty(), "station refused |0⟩");
                })
                .thenExecuteAfter(2, () -> {
                    ItemStack plus = take(helper, station, PLUS);
                    helper.assertTrue(station.insertItem(INPUT, plus, false).isEmpty(), "station refused |+⟩");
                })
                .thenExecuteAfter(2, () -> {
                    ItemStack zero = take(helper, station, ZERO);
                    helper.assertValueEqual(zero.get(DataComponents.CUSTOM_NAME), name, "name after three passes");
                    QubitGeneratorBlockEntity source = helper.getBlockEntity(GENERATOR);
                    GateStationBlockEntity gate = helper.getBlockEntity(STATION);
                    helper.assertValueEqual(source.energy().getEnergyStored(), 200 - QubitGeneratorBlockEntity.ENERGY_PER_CELL, "one preparation");
                    helper.assertValueEqual(gate.energy().getEnergyStored(), 200 - 2 * GateStationBlockEntity.ENERGY_PER_CELL, "two gates");
                })
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void shiftClickCarriesOneCellThroughHadamardPhaseFlipHadamard(GameTestHelper helper) {
        helper.setBlock(GENERATOR, QMBlocks.QUBIT_GENERATOR.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(GENERATOR);
        GateStationBlockEntity station = station(helper);
        generator.energy().setEnergy(200);
        station.energy().setEnergy(200);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(9, QMItems.QUBIT_CELL.toStack());
        AbstractContainerMenu source = generator.createMenu(1, player.getInventory(), player);
        // Two machine slots precede the player's main inventory. Shift-click back fills the last hotbar slot first.
        source.clicked(2, 0, ClickType.QUICK_MOVE, player);
        tick(helper, generator);
        source.clicked(OUTPUT, 0, ClickType.QUICK_MOVE, player);
        AbstractContainerMenu gate = station.createMenu(2, player.getInventory(), player);
        for (int steps : List.of(0, 3, -3)) {
            station.stepGate(steps);
            gate.clicked(gate.slots.size() - 1, 0, ClickType.QUICK_MOVE, player);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.QUBIT_CELL.get()), 0, "cell left in inventory");
            tick(helper, station);
            gate.clicked(OUTPUT, 0, ClickType.QUICK_MOVE, player);
            helper.assertValueEqual(player.getInventory().countItem(QMItems.QUBIT_CELL.get()), 1, "cells after taking the output");
        }
        // All in one tick: no time passes, so the state is exact.
        helper.assertValueEqual(withoutClock(player.getInventory().getItem(8).get(QMDataComponents.QUBIT_STATE)), QubitState.prepared(new BlochVector(0, 0, -1)),
                "H Z H gives |1⟩");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void generatorResetsAMeasuredCellToAFreshZero(GameTestHelper helper) {
        helper.setBlock(GENERATOR, QMBlocks.QUBIT_GENERATOR.get());
        IItemHandler generator = poweredMachine(helper, GENERATOR);
        ItemStack used = QMItems.QUBIT_CELL.toStack();
        used.set(QMDataComponents.QUBIT_STATE, new QubitState(MIXED, true, QubitState.UNSTAMPED));
        helper.assertTrue(generator.insertItem(INPUT, used, false).isEmpty(), "used cell refused");
        helper.runAfterDelay(2, () -> {
            take(helper, generator, ZERO);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void emptyCellsStackAndTheGeneratorPreparesThemOneAtATime(GameTestHelper helper) {
        helper.assertValueEqual(QMItems.QUBIT_CELL.toStack().getMaxStackSize(), QubitCellItem.EMPTY_STACK, "empty cells per stack");
        helper.assertValueEqual(prepared(PLUS).getMaxStackSize(), 1, "prepared cells per stack");
        helper.setBlock(GENERATOR, QMBlocks.QUBIT_GENERATOR.get());
        IItemHandler generator = poweredMachine(helper, GENERATOR);
        helper.assertTrue(generator.insertItem(INPUT, QMItems.QUBIT_CELL.toStack(3), false).isEmpty(), "a stack of empty cells refused");
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertValueEqual(generator.getStackInSlot(INPUT).getCount(), 2, "empty cells after the first");
                    helper.assertValueEqual(generator.extractItem(OUTPUT, 64, false).getCount(), 1, "first prepared cell");
                })
                .thenExecuteAfter(2, () -> {
                    ItemStack second = generator.extractItem(OUTPUT, 64, false);
                    helper.assertTrue(second.getCount() == 1 && second.has(QMDataComponents.QUBIT_STATE), "second prepared cell " + second);
                    helper.assertValueEqual(generator.getStackInSlot(INPUT).getCount(), 1, "empty cells after the second");
                })
                .thenExecuteAfter(2, () -> helper.assertTrue(generator.getStackInSlot(OUTPUT).isEmpty()
                        && generator.getStackInSlot(INPUT).getCount() == 1, "a cell prepared without energy"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyGateActsOnTheIncomingMixedState(GameTestHelper helper) {
        GateStationBlockEntity station = station(helper);
        station.energy().setEnergy(1_000);
        double radians = Math.toRadians(105);
        List<Gate> gates = List.of(Gates.H, Gates.X, Gates.Y, Gates.Z, Gates.S, Gates.T, Gates.rx(radians), Gates.ry(radians),
                Gates.rz(radians), Gates.phase(radians), Gates.I);
        helper.assertValueEqual(StationGate.values().length, gates.size(), "number of gates");
        for (StationGate setting : StationGate.values()) {
            if (setting == StationGate.RX) {
                station.stepAngle(1);
            }
            station.inventory().setStackInSlot(INPUT, prepared(MIXED));
            tick(helper, station);
            take(helper, station.inventory(), MIXED.apply(gates.get(setting.ordinal())));
            station.stepGate(1);
        }
        // A gate measures nothing: a measured cell stays measured, and a fresh one fresh.
        ItemStack measured = QMItems.QUBIT_CELL.toStack();
        measured.set(QMDataComponents.QUBIT_STATE, new QubitState(MIXED, true, QubitState.UNSTAMPED));
        station.inventory().setStackInSlot(INPUT, measured);
        tick(helper, station);
        helper.assertValueEqual(withoutClock(station.inventory().extractItem(OUTPUT, 1, false).get(QMDataComponents.QUBIT_STATE)),
                new QubitState(MIXED, true, QubitState.UNSTAMPED), "a measured cell through I");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void blockedStationNeitherChangesTheCellNorUsesEnergy(GameTestHelper helper) {
        GateStationBlockEntity station = station(helper);
        int cost = GateStationBlockEntity.ENERGY_PER_CELL;
        station.inventory().setStackInSlot(INPUT, prepared(ZERO));
        station.energy().setEnergy(cost - 1);
        tick(helper, station);
        checkWaiting(helper, station, cost - 1);
        station.energy().setEnergy(cost);
        station.setRedstoneControl(RedstoneControl.NEVER);
        tick(helper, station);
        checkWaiting(helper, station, cost);
        station.setRedstoneControl(RedstoneControl.IGNORED);
        station.inventory().setStackInSlot(OUTPUT, prepared(MIXED));
        tick(helper, station);
        checkWaiting(helper, station, cost);
        helper.assertValueEqual(station.inventory().extractItem(OUTPUT, 1, false).get(QMDataComponents.QUBIT_STATE), QubitState.prepared(MIXED),
                "previous output");
        tick(helper, station);
        take(helper, station.inventory(), PLUS);
        helper.assertValueEqual(station.energy().getEnergyStored(), 0, "energy after the gate");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void malformedInputsCannotBeSplitOrPassedThroughAGate(GameTestHelper helper) {
        GateStationBlockEntity station = station(helper);
        station.energy().setEnergy(200);
        for (ItemStack invalid : List.of(QMItems.QUBIT_CELL.toStack(), prepared(PLUS).copyWithCount(2), new ItemStack(Items.STONE))) {
            station.inventory().setStackInSlot(INPUT, invalid);
            tick(helper, station);
            helper.assertTrue(station.inventory().getStackInSlot(OUTPUT).isEmpty(), "station produced a cell from " + invalid);
            helper.assertValueEqual(station.energy().getEnergyStored(), 200, "energy after invalid input");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void gateAndAngleButtonsChangeTheOperationAndSyncToTheClient(GameTestHelper helper) {
        GateStationBlockEntity station = station(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos pos = station.getBlockPos();
            player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
            GateStationMenu menu = (GateStationMenu) station.createMenu(5, player.getInventory(), player);
            player.containerMenu = menu;
            press(player, GateStationMenu.BUTTON_GATE_DOWN);
            press(player, GateStationMenu.BUTTON_ANGLE_UP);
            helper.assertValueEqual(menu.gate(), StationGate.H, "initial gate");
            helper.assertValueEqual(menu.angle(), 90, "angle unchanged for fixed gates");
            for (int i = 0; i < 12; i++) {
                press(player, GateStationMenu.BUTTON_GATE_UP);
            }
            helper.assertValueEqual(menu.gate(), StationGate.I, "end of dial");
            for (int i = 0; i < 3; i++) {
                press(player, GateStationMenu.BUTTON_GATE_DOWN);
            }
            helper.assertValueEqual(menu.gate(), StationGate.RY, "three steps back");
            for (int i = 0; i < 25; i++) {
                press(player, GateStationMenu.BUTTON_ANGLE_UP);
            }
            helper.assertValueEqual(menu.angle(), 345, "upper stop");
            for (int i = 0; i < 25; i++) {
                press(player, GateStationMenu.BUTTON_ANGLE_DOWN);
            }
            helper.assertValueEqual(menu.angle(), 0, "lower stop");
            press(player, GateStationMenu.BUTTON_ANGLE_UP);
            press(player, 99);
            RegistryFriendlyByteBuf extra = new RegistryFriendlyByteBuf(Unpooled.EMPTY_BUFFER, helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
            GateStationMenu client = new GateStationMenu(5, player.getInventory(), extra);
            WideContainerData data = new WideContainerData(station.menuData());
            for (int i = 0; i < data.getCount(); i++) {
                client.setData(i, (short) data.get(i));
            }
            helper.assertValueEqual(client.gate(), StationGate.RY, "synced gate");
            helper.assertValueEqual(client.angle(), 15, "synced angle");
            station.energy().setEnergy(200);
            station.inventory().setStackInSlot(INPUT, prepared(ZERO));
            tick(helper, station);
            take(helper, station.inventory(), ZERO.apply(Gates.ry(Math.toRadians(15))));
        } finally {
            player.containerMenu = player.inventoryMenu;
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aSavedStationAppliesItsSavedGateToItsSavedCell(GameTestHelper helper) {
        GateStationBlockEntity station = station(helper);
        station.stepGate(StationGate.PHASE.ordinal());
        station.stepAngle(-3);
        station.energy().setEnergy(200);
        station.inventory().setStackInSlot(INPUT, prepared(MIXED));
        ServerLevel level = helper.getLevel();
        CompoundTag tag = station.saveWithFullMetadata(level.registryAccess());
        helper.assertFalse(station.getUpdateTag(level.registryAccess()).contains("inventory"), "world packet contains the inventory");
        GateStationBlockEntity loaded = (GateStationBlockEntity) BlockEntity.loadStatic(station.getBlockPos(), station.getBlockState(), tag,
                level.registryAccess());
        helper.assertTrue(loaded != null, "station failed to load");
        tick(helper, loaded);
        take(helper, loaded.inventory(), MIXED.apply(Gates.phase(Math.PI / 4)));
        tag.putString("gate", "invalid");
        tag.putInt("angle", 82);
        station.loadWithComponents(tag, level.registryAccess());
        helper.assertValueEqual(station.menuData().get(GateStationBlockEntity.DATA_GATE), StationGate.H.ordinal(), "unknown gate fallback");
        helper.assertValueEqual(GateStationBlockEntity.ANGLES.value(station.menuData().get(GateStationBlockEntity.DATA_ANGLE)), 75, "snapped angle");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void breakingAWorkingStationDropsTheOnlyCell(GameTestHelper helper) {
        GateStationBlockEntity station = station(helper);
        station.energy().setEnergy(200);
        station.inventory().setStackInSlot(INPUT, prepared(ZERO));
        tick(helper, station);
        helper.getLevel().destroyBlock(station.getBlockPos(), true);
        helper.assertItemEntityCountIs(QMItems.QUBIT_CELL.get(), STATION, 2.0, 1);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void spinUnlocksCraftingAnEmptyCell(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        helper.setBlock(GENERATOR, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity bench = helper.getBlockEntity(GENERATOR);
        bench.setOwner(owner);
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        bench.inventory().setStackInSlot(0, QMItems.NIOBIUM_INGOT.toStack());
        bench.inventory().setStackInSlot(1, QMItems.SILICON.toStack());
        bench.inventory().setStackInSlot(2, new ItemStack(Items.GLASS_PANE));
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(bench.progress(), 0, "progress before Spin");
                    helper.assertValueEqual(bench.missingResearch(), QMResearch.SPIN.location(), "required research");
                    Research.grant(helper.getLevel().getServer(), owner, QMResearch.SPIN.location());
                })
                .thenWaitUntil(() -> {
                    ItemStack output = bench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT);
                    helper.assertTrue(output.is(QMItems.QUBIT_CELL.get()) && !output.has(QMDataComponents.QUBIT_STATE) && output.getCount() == 4,
                            "expected four empty cells, got " + output);
                })
                .thenSucceed();
    }

    private static GateStationBlockEntity station(GameTestHelper helper) {
        helper.setBlock(STATION, QMBlocks.GATE_STATION.get());
        return helper.getBlockEntity(STATION);
    }

    private static void press(ServerPlayer player, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(player.containerMenu.containerId, button), player);
    }

    private static void tick(GameTestHelper helper, QubitMachineBlockEntity machine) {
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    private static RegistryFriendlyByteBuf buffer(ServerLevel level) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
    }

    private static void checkTooltip(GameTestHelper helper, ItemStack cell, QMLang status) {
        List<Component> lines = new ArrayList<>();
        QMItems.QUBIT_CELL.get().appendHoverText(cell, Item.TooltipContext.EMPTY, lines, TooltipFlag.Default.ADVANCED);
        helper.assertValueEqual(lines.stream().map(Component::getString).toList(), List.of(status.translate().getString()), "cell tooltip");
    }

    private static double distance(BlochVector a, BlochVector b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
    }

    /**
     * The state with its decoherence clock taken off, for comparing states that machines stamped. A cell given to a
     * machine unstamped decays by nothing at its first read, so its vector is exact.
     */
    static QubitState withoutClock(QubitState state) {
        return new QubitState(state.vector(), state.measured(), QubitState.UNSTAMPED);
    }

    private static ItemStack prepared(BlochVector state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(state));
        return cell;
    }

    private static IItemHandler poweredMachine(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(energy != null && !energy.canExtract() && energy.receiveEnergy(200, false) == 200, "energy capability at " + pos);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.DOWN);
        helper.assertTrue(items != null, "item capability at " + pos);
        return items;
    }

    private static ItemStack take(GameTestHelper helper, IItemHandler inventory, BlochVector expected) {
        ItemStack result = inventory.extractItem(OUTPUT, 1, false);
        helper.assertTrue(result.is(QMItems.QUBIT_CELL.get()) && result.getCount() == 1, "expected one cell, got " + result);
        // A cell handed on between ticks decays a little on the way: a few ticks at room temperature move it by about
        // Δt/T₂ ≈ 10⁻⁴.
        QubitState state = result.get(QMDataComponents.QUBIT_STATE);
        helper.assertTrue(state != null && !state.measured() && distance(state.vector(), expected) < 1e-3, "output state " + state + ", expected " + expected);
        helper.assertTrue(inventory.getStackInSlot(INPUT).isEmpty() && inventory.getStackInSlot(OUTPUT).isEmpty(), "cell left behind");
        return result;
    }

    private static void checkWaiting(GameTestHelper helper, GateStationBlockEntity station, int energy) {
        helper.assertValueEqual(station.inventory().getStackInSlot(INPUT).get(QMDataComponents.QUBIT_STATE), QubitState.prepared(ZERO), "waiting input");
        helper.assertValueEqual(station.energy().getEnergyStored(), energy, "energy while blocked");
    }
}
