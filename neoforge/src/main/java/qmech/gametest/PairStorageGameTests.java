package qmech.gametest;

import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.qubit.PairSavedData;
import qmech.physics.math.ComplexMatrix;
import qmech.physics.quantum.BellState;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.DensityMatrix;
import qmech.physics.quantum.Gates;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class PairStorageGameTests {

    private static final long TIME = 1L << 35;

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void oneServerOwnsBothHalvesAndCopiesNeverChangeTheRegister(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        PairSavedData data = PairSavedData.get(server);
        DensityMatrix source = BellState.PHI_PLUS.werner(0.8);
        ComplexMatrix prepared = source.toMatrix();
        UUID id = create(helper, data, source);
        try {
            source.apply(Gates.X, 0);
            PairSavedData.Snapshot first = read(helper, data, id, 0);
            helper.assertValueEqual(first.state().toMatrix(), prepared, "state after changing the input");
            first.state().apply(Gates.Z, 1);
            PairSavedData other = PairSavedData.get(server);
            helper.assertTrue(other == data, "server created a second registry");
            helper.assertValueEqual(read(helper, other, id, 1).state().toMatrix(), prepared, "state after changing a snapshot");
        } finally {
            data.release(id, 0);
            data.release(id, 1);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void oneReleasedHalfStaysReleasedAndTheOtherSurvivesReload(GameTestHelper helper) {
        PairSavedData data = PairSavedData.FACTORY.constructor().get();
        DensityMatrix source = BellState.PSI_MINUS.werner(0.7).apply(Gates.S, 0).decohere(1, new Decoherence(2, 3, 0.4), 0.5);
        UUID id = create(helper, data, source);
        UUID other = create(helper, data, source);
        helper.assertFalse(id.equals(other), "equal preparations shared a UUID");
        helper.assertTrue(data.isDirty(), "creation did not mark the registry dirty");
        data.setDirty(false);
        helper.assertTrue(data.release(id, 1), "could not release the second half");
        helper.assertTrue(data.isDirty(), "release did not mark the registry dirty");
        CompoundTag tag = data.save(new CompoundTag(), helper.getLevel().registryAccess());
        PairSavedData loaded = PairSavedData.FACTORY.deserializer().apply(tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded.snapshot(id, 1) == null, "released half came back");
        helper.assertFalse(loaded.release(id, 1), "released the same half twice");
        helper.assertFalse(loaded.release(UUID.randomUUID(), 0), "released a missing pair");
        PairSavedData.Snapshot kept = read(helper, loaded, id, 0);
        helper.assertValueEqual(kept.state().toMatrix(), source.toMatrix(), "complex state after reload");
        helper.assertValueEqual(kept.firstTime(), TIME, "first clock");
        helper.assertValueEqual(kept.secondTime(), TIME, "second clock");
        helper.assertFalse(loaded.isDirty(), "read or duplicate release dirtied the registry");
        helper.assertTrue(loaded.release(id, 0), "could not release the remaining half");
        helper.assertTrue(loaded.isDirty(), "last release did not mark the registry dirty");
        CompoundTag after = loaded.save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertValueEqual(after.getList("pairs", Tag.TAG_COMPOUND).size(), 1, "pairs remaining on disk");
        PairSavedData again = PairSavedData.FACTORY.deserializer().apply(after, helper.getLevel().registryAccess());
        helper.assertTrue(again.snapshot(id, 0) == null, "reclaimed pair came back");
        read(helper, again, other, 0);
        read(helper, again, other, 1);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aFullRegistryKeepsLivePairsUntilTheLastHalfIsGone(GameTestHelper helper) {
        PairSavedData data = PairSavedData.FACTORY.constructor().get();
        DensityMatrix source = BellState.PHI_MINUS.werner(1);
        UUID first = create(helper, data, source);
        for (int i = 1; i < PairSavedData.MAX_PAIRS; i++) {
            create(helper, data, source);
        }
        data.setDirty(false);
        helper.assertTrue(data.isFull(), "a registry at the limit isn't full");
        helper.assertTrue(data.create(source, TIME) == null, "created a pair past the limit");
        helper.assertFalse(data.isDirty(), "refused creation dirtied the registry");
        helper.assertTrue(data.release(first, 0), "oldest pair was evicted");
        helper.assertTrue(data.isFull(), "a pair with one live half doesn't free its slot");
        helper.assertTrue(data.create(source, TIME) == null, "reused a slot with a live half");
        helper.assertTrue(data.release(first, 1), "lost the remaining half");
        UUID next = create(helper, data, source);
        helper.assertFalse(first.equals(next), "reused a spent identity");
        helper.assertTrue(data.create(source, TIME) == null, "freed more than one slot");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void malformedPairsDoNotInvalidateTheirNeighboursOrReviveSpentHalves(GameTestHelper helper) {
        PairSavedData data = PairSavedData.FACTORY.constructor().get();
        UUID valid = create(helper, data, BellState.PSI_PLUS.werner(0.55));
        data.release(valid, 0);
        CompoundTag tag = data.save(new CompoundTag(), helper.getLevel().registryAccess());
        ListTag pairs = tag.getList("pairs", Tag.TAG_COMPOUND);
        CompoundTag duplicate = pairs.getCompound(0).copy();
        duplicate.putByte("live", (byte) 3);
        pairs.add(duplicate);
        CompoundTag truncated = duplicate.copy();
        truncated.putUUID("id", UUID.randomUUID());
        truncated.putLongArray("state", new long[31]);
        pairs.add(truncated);
        CompoundTag invalid = duplicate.copy();
        invalid.putUUID("id", UUID.randomUUID());
        invalid.putLongArray("state", new long[32]);
        pairs.add(invalid);
        CompoundTag badMask = duplicate.copy();
        badMask.putUUID("id", UUID.randomUUID());
        badMask.putByte("live", (byte) 4);
        pairs.add(badMask);
        PairSavedData loaded = PairSavedData.FACTORY.deserializer().apply(tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded.snapshot(valid, 0) == null, "duplicate replaced the live mask");
        read(helper, loaded, valid, 1);
        CompoundTag saved = loaded.save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertValueEqual(saved.getList("pairs", Tag.TAG_COMPOUND).size(), 1, "valid pairs");
        helper.succeed();
    }

    private static UUID create(GameTestHelper helper, PairSavedData data, DensityMatrix source) {
        UUID id = data.create(source, TIME);
        helper.assertTrue(id != null, "unexpectedly full registry");
        return id;
    }

    private static PairSavedData.Snapshot read(GameTestHelper helper, PairSavedData data, UUID id, int half) {
        PairSavedData.Snapshot snapshot = data.snapshot(id, half);
        helper.assertTrue(snapshot != null, "missing half " + half);
        return snapshot;
    }
}
