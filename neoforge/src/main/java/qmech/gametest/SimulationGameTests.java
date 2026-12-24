package qmech.gametest;

import java.util.SplittableRandom;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.registries.QMBlocks;
import qmech.common.simulation.LevelSimulations;
import qmech.physics.quantum.Gates;
import qmech.physics.quantum.StateVector;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class SimulationGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void simulationResultsArriveOnTheServerThread(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Thread serverThread = level.getServer().getRunningThread();
        AtomicReference<Thread> jobThread = new AtomicReference<>();
        AtomicReference<Thread> resultThread = new AtomicReference<>();
        AtomicReference<int[]> outcomes = new AtomicReference<>();
        int shots = 1_000;

        // Measure a Bell pair 1,000 times: the qubits always agree, |00⟩ and |11⟩ each about half the time.
        LevelSimulations.submit(level, helper.absolutePos(CENTER), () -> {
            jobThread.set(Thread.currentThread());
            RandomGenerator random = new SplittableRandom(2026);
            int[] counts = new int[4];
            for (int shot = 0; shot < shots; shot++) {
                counts[StateVector.zero(2).apply(Gates.H, 0).cnot(0, 1).measureAll(random)]++;
            }
            return counts;
        }, counts -> {
            resultThread.set(Thread.currentThread());
            outcomes.set(counts);
        });

        helper.succeedWhen(() -> {
            int[] counts = outcomes.get();
            helper.assertTrue(counts != null, "no result yet");
            helper.assertTrue(resultThread.get() == serverThread, "the result was applied on " + resultThread.get());
            helper.assertTrue(jobThread.get() != serverThread, "the job ran on the server thread");
            helper.assertTrue(counts[1] == 0 && counts[2] == 0, "a Bell pair disagreed");
            helper.assertTrue(counts[0] > 400 && counts[3] > 400, "|00⟩ " + counts[0] + " times and |11⟩ " + counts[3] + " times in " + shots);
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void removingAMachineCancelsItsSimulationJobs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CENTER);
        helper.setBlock(CENTER, QMBlocks.LABORATORY_WORKBENCH.get());
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean delivered = new AtomicBoolean();
        LevelSimulations.submit(level, pos, () -> {
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return 1;
        }, result -> delivered.set(true));

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(LevelSimulations.hasJobs(level, pos), "the job should still be running");
            // Breaking the block removes its block entity, as a chunk unload does; both cancel the machine's jobs.
            helper.setBlock(CENTER, Blocks.AIR);
            helper.assertFalse(LevelSimulations.hasJobs(level, pos), "the job survived the machine");
            release.countDown();
            helper.runAfterDelay(10, () -> {
                helper.assertFalse(delivered.get(), "the result of a removed machine's job was delivered");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void serverConfigHasTheDesignDefaults(GameTestHelper helper) {
        helper.assertTrue(QMConfig.SERVER_SPEC.isLoaded(), "the server config is not loaded");
        helper.assertValueEqual(QMConfig.SERVER.maxQubits.getDefault(), 16, "default max qubits");
        helper.assertValueEqual(QMConfig.HARD_MAX_QUBITS, 20, "hard qubit limit");
        helper.assertValueEqual(QMConfig.SERVER.simulationBudgetMillis.getDefault(), 10.0, "default budget");
        helper.assertValueEqual(QMConfig.SERVER.simulationWorkerThreads.getDefault(), 2, "default worker threads");
        helper.succeed();
    }
}
