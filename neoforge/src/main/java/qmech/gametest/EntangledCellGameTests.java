package qmech.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.PairSavedData;
import qmech.common.qubit.QubitBasis;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.qubit.Qubits;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMScannerTargets;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.ScannerSettings;
import qmech.physics.quantum.BellState;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.DensityMatrix;
import qmech.physics.quantum.MeasurementBasis;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class EntangledCellGameTests {

    private static final BlockPos FIRST = new BlockPos(0, 1, 1);
    private static final BlockPos SECOND = new BlockPos(2, 1, 1);
    private static final int PAIRS = 16;
    private static final double TOLERANCE = 1e-12;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void measuringOneHalfInAChamberCollapsesItsPartnerInAnother(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (QubitBasis basis : List.of(QubitBasis.Z, QubitBasis.X)) {
            MeasurementChamberBlockEntity alice = chamber(helper, FIRST, basis, 11);
            MeasurementChamberBlockEntity bob = chamber(helper, SECOND, basis, 12);
            int ones = 0;
            for (int i = 0; i < PAIRS; i++) {
                List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
                QubitState first = state(pass(helper, alice, cell(pair.get(0))));
                helper.assertValueEqual(first, new QubitState(basis.physics().eigenstate(alice.lastOutcome()), true, now(helper)), "measured half");
                helper.assertTrue(PairSavedData.get(server).snapshot(pair.get(0).pair().id(), 0) == null, "a measured half stayed in the pair");
                pass(helper, bob, cell(pair.get(1)));
                // Φ+ gives equal outcomes along z and along x.
                helper.assertValueEqual(bob.lastOutcome(), alice.lastOutcome(), basis + " outcomes of pair " + i);
                helper.assertTrue(PairSavedData.get(server).snapshot(pair.get(1).pair().id(), 1) == null, "the pair outlived both measurements");
                ones += alice.lastOutcome();
            }
            helper.assertTrue(ones > 0 && ones < PAIRS, basis + ": every pair gave the same outcome");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aGateStationActsOnOneHalfOfThePair(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        helper.setBlock(FIRST, QMBlocks.GATE_STATION.get());
        GateStationBlockEntity station = helper.getBlockEntity(FIRST);
        station.stepGate(1);
        SplittableRandom random = new SplittableRandom(5);
        for (int i = 0; i < PAIRS; i++) {
            List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
            QubitState flipped = state(pass(helper, station, cell(pair.get(0))));
            helper.assertTrue(flipped.entangled(), "the gate took the half out of its pair");
            // X on one half of Φ+ gives Ψ+: opposite outcomes along z.
            int a = Qubits.measure(server, flipped, MeasurementBasis.Z, random).outcome();
            int b = Qubits.measure(server, pair.get(1), MeasurementBasis.Z, random).outcome();
            helper.assertValueEqual(a + b, 1, "z outcomes of pair " + i);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void eachHalfDecaysFromItsOwnClockWhereItIsRead(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long start = now(helper);
        DensityMatrix source = BellState.PSI_MINUS.werner(0.9);
        List<QubitState> pair = entangle(helper, source);
        Decoherence warm = new Decoherence(40, 25, 0.1);
        Decoherence cold = new Decoherence(900, 700, 0.95);
        QubitState first = Qubits.settle(server, pair.get(0), warm, start + 100);
        QubitState second = Qubits.settle(server, pair.get(1), cold, start + 300);
        first = Qubits.settle(server, first, cold, start + 400);
        helper.assertTrue(first.entangled() && second.entangled(), "a settled half left its pair");
        DensityMatrix expected = source.copy().decohere(0, warm, 5).decohere(1, cold, 15).decohere(0, cold, 15);
        PairSavedData.Snapshot snapshot = PairSavedData.get(server).snapshot(first.pair().id(), 0);
        helper.assertTrue(snapshot.state().approxEquals(expected, TOLERANCE), "register after three reads");
        helper.assertValueEqual(snapshot.firstTime(), start + 400, "first clock");
        helper.assertValueEqual(snapshot.secondTime(), start + 300, "second clock");
        Qubits.discard(server, first);
        Qubits.discard(server, second);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aHalfWhosePartnerIsGoneBecomesASingleQubit(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long now = now(helper);
        List<QubitState> destroyed = entangle(helper, BellState.PHI_PLUS.werner(1));
        Qubits.discard(server, destroyed.get(0));
        QubitState left = Qubits.settle(server, destroyed.get(1), Decoherence.NONE, now);
        helper.assertValueEqual(left, new QubitState(BlochVector.MIXED, false, now), "half of a destroyed Φ+");
        helper.assertTrue(PairSavedData.get(server).snapshot(destroyed.get(1).pair().id(), 1) == null, "the last half kept the pair");

        List<QubitState> measured = entangle(helper, BellState.PHI_PLUS.werner(1));
        Qubits.Measurement measurement = Qubits.measure(server, measured.get(0), MeasurementBasis.X, new SplittableRandom(3));
        QubitState partner = Qubits.settle(server, measured.get(1), Decoherence.NONE, now);
        helper.assertTrue(!partner.entangled() && !partner.measured(), "partner after the measurement: " + partner);
        helper.assertTrue(distance(partner.vector(), MeasurementBasis.X.eigenstate(measurement.outcome())) < TOLERANCE,
                "partner of outcome " + measurement.outcome() + ": " + partner.vector());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void ofTwoCopiesOfAHalfOnlyTheFirstReadKeepsTheQubit(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long now = now(helper);
        List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
        QubitState copy = pair.get(0);
        QubitState original = Qubits.settle(server, pair.get(0), Decoherence.NONE, now);
        helper.assertValueEqual(Qubits.settle(server, copy, Decoherence.NONE, now), new QubitState(BlochVector.MIXED, true, now), "the stale copy");
        Qubits.discard(server, copy);
        helper.assertTrue(PairSavedData.get(server).snapshot(original.pair().id(), 0) != null, "destroying the stale copy freed the half");
        original = Qubits.settle(server, original, Decoherence.NONE, now);
        helper.assertTrue(original.entangled(), "the stale copy took the half");
        // A reference saved after the register, as when the world stops before saving its pairs, is still the qubit.
        QubitState.PairHalf ahead = new QubitState.PairHalf(original.pair().id(), 0, original.pair().custody() + 5);
        helper.assertTrue(Qubits.settle(server, QubitState.half(ahead), Decoherence.NONE, now).entangled(), "a newer reference was refused");
        helper.assertTrue(!Qubits.settle(server, original, Decoherence.NONE, now).entangled(), "an older reference still held the half");
        CompoundTag saved = PairSavedData.get(server).save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(saved.getList("pairs", Tag.TAG_COMPOUND).stream()
                .map(CompoundTag.class::cast)
                .anyMatch(tag -> tag.getUUID("id").equals(ahead.id()) && tag.getInt("firstCustody") == ahead.custody() + 1 && tag.getInt("secondCustody") == 0),
                "custody on disk");
        Qubits.discard(server, QubitState.half(new QubitState.PairHalf(ahead.id(), 0, ahead.custody() + 1)));
        Qubits.discard(server, pair.get(1));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyADestroyedItemFreesItsHalf(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
        UUID id = pair.get(0).pair().id();
        for (Entity.RemovalReason reason : Entity.RemovalReason.values()) {
            if (!reason.shouldDestroy()) {
                drop(helper, pair.get(0)).remove(reason);
                helper.assertTrue(PairSavedData.get(server).snapshot(id, 0) != null, reason + " freed the half");
            }
        }
        drop(helper, pair.get(0)).discard();
        helper.assertTrue(PairSavedData.get(server).snapshot(id, 0) == null, "a despawned or voided cell kept its half");
        drop(helper, pair.get(1)).kill();
        helper.assertTrue(PairSavedData.get(server).snapshot(id, 1) == null, "a burnt cell kept its half");

        List<QubitState> copied = entangle(helper, BellState.PHI_PLUS.werner(1));
        QubitState kept = Qubits.settle(server, copied.get(0), Decoherence.NONE, now(helper));
        drop(helper, copied.get(0)).kill();
        helper.assertTrue(Qubits.settle(server, kept, Decoherence.NONE, now(helper)).entangled(), "destroying a stale copy freed the half");
        Qubits.discard(server, copied.get(1));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theGeneratorFreesTheHalfItPreparesAgain(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        helper.setBlock(FIRST, QMBlocks.QUBIT_GENERATOR.get());
        QubitGeneratorBlockEntity generator = helper.getBlockEntity(FIRST);
        List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
        QubitState fresh = state(pass(helper, generator, cell(pair.get(0))));
        helper.assertValueEqual(fresh, QubitState.prepared(MeasurementBasis.Z.eigenstate(0), now(helper)), "prepared cell");
        helper.assertTrue(PairSavedData.get(server).snapshot(pair.get(0).pair().id(), 0) == null, "the overwritten half stayed in the pair");
        helper.assertValueEqual(Qubits.settle(server, pair.get(1), Decoherence.NONE, now(helper)).vector(), BlochVector.MIXED, "the partner");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void scannerProbesThatAreHalvesCollapseTheirPartners(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        long now = now(helper);
        List<QubitState> probes = new ArrayList<>();
        List<QubitState> partners = new ArrayList<>();
        for (int i = 0; i < QuantumScannerItem.SHOTS; i++) {
            List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
            probes.add(pair.get(0));
            partners.add(pair.get(1));
        }
        ItemStack scanner = QMItems.QUANTUM_SCANNER.toStack();
        scanner.set(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT.withTarget(QMScannerTargets.NIOBIUM));
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(probes, 0));
        QuantumScannerItem.spend(helper.getLevel(), helper.absoluteVec(Vec3.ZERO), scanner, QMScannerTargets.NIOBIUM, new double[3], new SplittableRandom(9));
        for (QubitState partner : partners) {
            QubitState left = Qubits.settle(server, partner, Decoherence.NONE, now);
            helper.assertTrue(!left.entangled() && Math.abs(left.vector().length() - 1) < TOLERANCE, "partner of a spent probe: " + left);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 200)
    public static void aStorageSettlesAHalfInTheRegisterAndKeepsItEntangled(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        helper.setBlock(FIRST, QMBlocks.QUBIT_STORAGE.get());
        QubitStorageBlockEntity storage = helper.getBlockEntity(FIRST);
        long start = now(helper);
        List<QubitState> pair = entangle(helper, BellState.PHI_PLUS.werner(1));
        UUID id = pair.get(0).pair().id();
        helper.assertTrue(storage.itemCapability(null).insertItem(0, cell(pair.get(0)), false).isEmpty(), "the storage refused a half");
        helper.runAfterDelay(60, () -> {
            ItemStack out = storage.itemCapability(null).extractItem(0, 1, false);
            long taken = now(helper);
            PairSavedData.Snapshot snapshot = PairSavedData.get(server).snapshot(id, 0);
            helper.assertTrue(state(out).entangled() && snapshot != null, "the half left its pair in storage");
            helper.assertValueEqual(snapshot.firstTime(), taken, "stored half's clock");
            helper.assertValueEqual(snapshot.secondTime(), start, "partner's clock");
            helper.assertTrue(Qubits.settle(server, state(out), Decoherence.NONE, taken).entangled(), "the stored half came out stale");
            Qubits.discard(server, pair.get(1));
            helper.succeed();
        });
    }

    private static List<QubitState> entangle(GameTestHelper helper, DensityMatrix state) {
        List<QubitState> pair = Qubits.entangle(helper.getLevel().getServer(), state, now(helper));
        helper.assertTrue(pair != null, "no room for a pair");
        return pair;
    }

    private static MeasurementChamberBlockEntity chamber(GameTestHelper helper, BlockPos pos, QubitBasis basis, long seed) {
        helper.setBlock(pos, QMBlocks.MEASUREMENT_CHAMBER.get());
        MeasurementChamberBlockEntity chamber = helper.getBlockEntity(pos);
        chamber.selectBasis(basis);
        chamber.seedNextRun(seed);
        chamber.clear();
        return chamber;
    }

    private static ItemStack pass(GameTestHelper helper, QubitMachineBlockEntity machine, ItemStack cell) {
        machine.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        machine.inventory().setStackInSlot(QubitMachineBlockEntity.INPUT, cell);
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        ItemStack out = machine.inventory().extractItem(QubitMachineBlockEntity.OUTPUT, 1, false);
        helper.assertTrue(out.is(QMItems.QUBIT_CELL.get()), "the machine didn't pass the cell on");
        return out;
    }

    private static ItemEntity drop(GameTestHelper helper, QubitState state) {
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.5, 1.5));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, cell(state));
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static QubitState state(ItemStack cell) {
        QubitState state = cell.get(QMDataComponents.QUBIT_STATE);
        if (state == null) {
            throw new IllegalStateException("an empty cell came out");
        }
        return state;
    }

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static double distance(BlochVector a, BlochVector b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
    }
}
