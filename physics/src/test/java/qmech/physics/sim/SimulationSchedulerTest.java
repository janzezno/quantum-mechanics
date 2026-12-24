package qmech.physics.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;
import org.junit.jupiter.api.Test;

class SimulationSchedulerTest {

    private static final long MS = 1_000_000L;
    private static final long BUDGET = 10 * MS;

    private static final Executor DIRECT = Runnable::run;

    @Test
    void resultsAreDeliveredOnlyByTickAndOneTickAfterTheJobStarts() {
        List<String> log = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 4, System::nanoTime, SimulationSchedulerTest::fail);
        scheduler.submit("a", () -> {
            log.add("ran");
            return 42;
        }, result -> log.add("result " + result));

        assertEquals(List.of(), log, "submit must not run the job");
        scheduler.tick(BUDGET);
        assertEquals(List.of("ran"), log);
        scheduler.tick(BUDGET);
        assertEquals(List.of("ran", "result 42"), log);
        assertFalse(scheduler.hasJobs("a"));
    }

    @Test
    void jobsRunOnTheExecutorAndResultsOnTheTickingThread() throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            AtomicReference<Thread> jobThread = new AtomicReference<>();
            AtomicReference<Thread> resultThread = new AtomicReference<>();
            SimulationScheduler<String> scheduler = new SimulationScheduler<>(pool, 2, System::nanoTime, SimulationSchedulerTest::fail);
            scheduler.submit("a", () -> {
                jobThread.set(Thread.currentThread());
                return "done";
            }, result -> resultThread.set(Thread.currentThread()));

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (resultThread.get() == null && System.nanoTime() < deadline) {
                scheduler.tick(BUDGET);
                Thread.sleep(1);
            }
            assertSame(Thread.currentThread(), resultThread.get(), "results must be applied on the ticking thread");
            assertNotSame(Thread.currentThread(), jobThread.get(), "jobs must run on the executor");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void resultsArriveInSubmissionOrder() {
        List<String> delivered = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 8, System::nanoTime, SimulationSchedulerTest::fail);
        for (String job : List.of("a1", "b1", "a2", "c1", "b2")) {
            scheduler.submit(job.substring(0, 1), () -> job, delivered::add);
        }
        scheduler.tick(BUDGET);
        scheduler.tick(BUDGET);
        assertEquals(List.of("a1", "b1", "a2", "c1", "b2"), delivered);
    }

    @Test
    void aLevelNeverRunsMoreJobsAtOnceThanItsCap() {
        ManualExecutor executor = new ManualExecutor();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(executor, 2, System::nanoTime, SimulationSchedulerTest::fail);
        for (int i = 0; i < 5; i++) {
            scheduler.submit("a", () -> 0, result -> {
            });
        }

        scheduler.tick(BUDGET);
        assertEquals(2, executor.waiting(), "two jobs may start");
        assertEquals(2, scheduler.runningJobs());
        assertEquals(3, scheduler.queuedJobs());

        scheduler.tick(BUDGET);
        assertEquals(2, executor.waiting(), "no new job while two are still running");

        executor.runAll();
        scheduler.tick(BUDGET);
        assertEquals(2, executor.waiting(), "the two finished jobs free two places");
        assertEquals(1, scheduler.queuedJobs());
    }

    @Test
    void aLongJobSpendsCreditAheadAndDelaysTheNextOne() {
        FakeClock clock = new FakeClock();
        List<Integer> startTicks = new ArrayList<>();
        int[] tick = {0};
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 1, clock, SimulationSchedulerTest::fail);
        for (int i = 0; i < 2; i++) {
            scheduler.submit("a", () -> {
                startTicks.add(tick[0]);
                clock.advance(30 * MS);
                return 0;
            }, result -> {
            });
        }

        for (tick[0] = 1; tick[0] <= 6; tick[0]++) {
            scheduler.tick(BUDGET);
        }

        // Tick 1 starts a 30 ms job with 10 ms of credit. The 20 ms overdraft plus the next 10 ms take three ticks of
        // income to repay, so the second job starts on tick 4.
        assertEquals(List.of(1, 4), startTicks);
    }

    @Test
    void anIdleLevelCannotSaveUpCreditForABurst() {
        FakeClock clock = new FakeClock();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 1, clock, SimulationSchedulerTest::fail);
        for (int i = 0; i < 100; i++) {
            scheduler.tick(BUDGET);
        }
        assertEquals(BUDGET, scheduler.creditNanos(), "credit is capped at one tick's budget");

        List<Integer> startTicks = new ArrayList<>();
        int[] tick = {0};
        for (int i = 0; i < 3; i++) {
            scheduler.submit("a", () -> {
                startTicks.add(tick[0]);
                clock.advance(2 * BUDGET);
                return 0;
            }, result -> {
            });
        }
        for (tick[0] = 1; tick[0] <= 6; tick[0]++) {
            scheduler.tick(BUDGET);
        }
        assertEquals(List.of(1, 3, 5), startTicks);
    }

    @Test
    void overManyTicksALevelUsesNoMoreComputeThanItsBudget() {
        FakeClock clock = new FakeClock();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 4, clock, SimulationSchedulerTest::fail);
        int jobs = 200;
        long jobNanos = 5 * MS;
        int[] delivered = {0};
        for (int i = 0; i < jobs; i++) {
            scheduler.submit("owner" + (i % 7), () -> {
                clock.advance(jobNanos);
                return 0;
            }, result -> delivered[0]++);
        }

        int ticks = 0;
        while (delivered[0] < jobs) {
            scheduler.tick(BUDGET);
            ticks++;
            assertTrue(ticks < 10_000, "the scheduler stalled");
        }

        // 200 jobs × 5 ms = 1000 ms of compute at 10 ms per tick needs at least 100 ticks. Credit can be overdrawn by at
        // most one round of in-flight jobs, so the level may finish at most a few ticks early, never more.
        double computePerTick = (double) jobs * jobNanos / ticks;
        assertTrue(computePerTick <= BUDGET * 1.05, "used " + computePerTick / MS + " ms per tick against a 10 ms budget over " + ticks + " ticks");
        assertTrue(computePerTick >= BUDGET * 0.9, "only " + computePerTick / MS + " ms per tick: the budget is not being used");
    }

    @Test
    void applyingResultsStopsWhenTheTickBudgetIsSpent() {
        FakeClock clock = new FakeClock();
        List<Integer> delivered = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 8, clock, SimulationSchedulerTest::fail);
        for (int i = 0; i < 5; i++) {
            int id = i;
            scheduler.submit("a", () -> id, result -> {
                delivered.add(result);
                clock.advance(4 * MS);
            });
        }

        scheduler.tick(BUDGET);
        scheduler.tick(BUDGET);
        // Each result takes 4 ms to apply: three fit in 10 ms (started at 0, 4 and 8 ms), the fourth would start at 12.
        assertEquals(List.of(0, 1, 2), delivered);
        assertEquals(2, scheduler.pendingResults());
        scheduler.tick(BUDGET);
        assertEquals(List.of(0, 1, 2, 3, 4), delivered);
    }

    @Test
    void cancelDropsQueuedJobsAndDiscardsTheResultOfARunningOne() {
        ManualExecutor executor = new ManualExecutor();
        List<String> ran = new ArrayList<>();
        List<String> delivered = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(executor, 1, System::nanoTime, SimulationSchedulerTest::fail);
        for (String job : List.of("a1", "a2", "b1", "a3")) {
            scheduler.submit(job.substring(0, 1), () -> {
                ran.add(job);
                return job;
            }, delivered::add);
        }

        scheduler.tick(BUDGET);
        assertEquals(1, executor.waiting(), "a1 has started");
        scheduler.cancel("a");
        assertFalse(scheduler.hasJobs("a"));
        assertTrue(scheduler.hasJobs("b"));

        for (int i = 0; i < 4; i++) {
            executor.runAll();
            scheduler.tick(BUDGET);
        }
        assertEquals(List.of("a1", "b1"), ran, "a2 and a3 were cancelled before they started");
        assertEquals(List.of("b1"), delivered, "the result of the cancelled a1 is discarded");
        assertEquals(0, scheduler.runningJobs());
    }

    @Test
    void aStaleResultIsNotDeliveredToANewJobOfTheSameOwner() {
        ManualExecutor executor = new ManualExecutor();
        List<String> delivered = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(executor, 2, System::nanoTime, SimulationSchedulerTest::fail);
        scheduler.submit("a", () -> "old", delivered::add);
        scheduler.tick(BUDGET);
        scheduler.cancel("a");
        scheduler.submit("a", () -> "new", delivered::add);

        for (int i = 0; i < 3; i++) {
            executor.runAll();
            scheduler.tick(BUDGET);
        }
        assertEquals(List.of("new"), delivered);
    }

    @Test
    void aFailingJobIsReportedAndTheSchedulerCarriesOn() {
        List<String> failures = new ArrayList<>();
        List<String> delivered = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 4, System::nanoTime,
                (owner, error) -> failures.add(owner + ": " + error.getMessage()));
        scheduler.submit("a", () -> {
            throw new IllegalStateException("boom");
        }, result -> delivered.add("a"));
        scheduler.submit("b", () -> "b", delivered::add);
        scheduler.submit("c", () -> "c", result -> {
            throw new IllegalArgumentException("bad handler");
        });
        scheduler.submit("d", () -> "d", delivered::add);

        scheduler.tick(BUDGET);
        scheduler.tick(BUDGET);
        assertEquals(List.of("a: boom", "c: bad handler"), failures);
        assertEquals(List.of("b", "d"), delivered);
        assertFalse(scheduler.hasJobs("a"));
        assertFalse(scheduler.hasJobs("c"));
    }

    @Test
    void aRejectedJobIsReportedAndFreesItsPlace() {
        List<String> failures = new ArrayList<>();
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(job -> {
            throw new RejectedExecutionException("shut down");
        }, 1, System::nanoTime, (owner, error) -> failures.add(owner));
        scheduler.submit("a", () -> 0, result -> {
        });
        scheduler.submit("b", () -> 0, result -> {
        });

        scheduler.tick(BUDGET);
        assertEquals(List.of("a", "b"), failures);
        assertEquals(0, scheduler.runningJobs());
        assertFalse(scheduler.hasJobs("a"));
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationScheduler<String>(DIRECT, 0, System::nanoTime, SimulationSchedulerTest::fail));
        SimulationScheduler<String> scheduler = new SimulationScheduler<>(DIRECT, 1, System::nanoTime, SimulationSchedulerTest::fail);
        assertThrows(IllegalArgumentException.class, () -> scheduler.tick(0));
        assertThrows(NullPointerException.class, () -> scheduler.submit(null, () -> 0, result -> {
        }));
    }

    @Test
    void anIdleTickCostsMicroseconds() {
        SimulationScheduler<Integer> idle = new SimulationScheduler<>(DIRECT, 2, System::nanoTime, SimulationSchedulerTest::fail);
        SimulationScheduler<Integer> busy = new SimulationScheduler<>(new ManualExecutor(), 2, System::nanoTime, SimulationSchedulerTest::fail);
        for (int i = 0; i < 10_000; i++) {
            busy.submit(i, () -> 0, result -> {
            });
        }
        busy.tick(BUDGET);

        long bestIdle = Long.MAX_VALUE;
        long bestBusy = Long.MAX_VALUE;
        for (int round = 0; round < 2_000; round++) {
            long start = System.nanoTime();
            idle.tick(BUDGET);
            long middle = System.nanoTime();
            busy.tick(BUDGET);
            long end = System.nanoTime();
            bestIdle = Math.min(bestIdle, middle - start);
            bestBusy = Math.min(bestBusy, end - middle);
        }
        System.out.printf("SimulationScheduler.tick: idle %.2f µs, 10,000 queued %.2f µs%n", bestIdle / 1e3, bestBusy / 1e3);
        assertTrue(bestIdle < 50_000, "idle tick took " + bestIdle + " ns");
        assertTrue(bestBusy < 50_000, "tick with 10,000 queued jobs took " + bestBusy + " ns");
    }

    private static void fail(Object owner, Throwable error) {
        throw new AssertionError("unexpected failure of " + owner, error);
    }

    private static final class FakeClock implements LongSupplier {

        private long now;

        void advance(long nanos) {
            now += nanos;
        }

        @Override
        public long getAsLong() {
            return now;
        }
    }

    private static final class ManualExecutor implements Executor {

        private final ArrayDeque<Runnable> waiting = new ArrayDeque<>();

        @Override
        public void execute(Runnable command) {
            waiting.add(command);
        }

        int waiting() {
            return waiting.size();
        }

        void runAll() {
            while (!waiting.isEmpty()) {
                waiting.poll().run();
            }
        }
    }
}
