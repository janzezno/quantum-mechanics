package qmech.physics.sim;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Runs simulation jobs off the server thread and hands their results back on it, within a time budget. One scheduler
 * serves one level.
 * <p>
 * {@link #submit}, {@link #cancel} and {@link #tick} run on the server thread; jobs run on the executor and must not
 * touch world state. Each tick adds {@code budgetNanos} of credit, capped at one tick's worth. A job starts only while
 * the credit is positive and is charged its measured run time when it finishes, so a long job overdraws and holds back
 * the next ones.
 *
 * @param <K> the owner key; needs value-based {@code equals} and {@code hashCode}
 */
public final class SimulationScheduler<K> {

    private final Executor executor;
    private final int maxInFlight;
    private final LongSupplier nanoClock;
    private final BiConsumer<? super K, Throwable> onFailure;

    /** Server thread only. */
    private final ArrayDeque<Job<?>> queue = new ArrayDeque<>();
    private final ConcurrentLinkedQueue<Job<?>> finished = new ConcurrentLinkedQueue<>();
    /** Server thread only. */
    private final ArrayDeque<Job<?>> results = new ArrayDeque<>();
    /** Server thread only. */
    private final Map<K, List<Job<?>>> jobsByOwner = new HashMap<>();

    private int running;
    private long creditNanos;

    /**
     * @param nanoClock monotonic, {@code System::nanoTime} outside tests; called from workers too
     * @param onFailure told about a job or callback that threw, or a rejected job; called on the server thread
     */
    public SimulationScheduler(Executor executor, int maxInFlight, LongSupplier nanoClock, BiConsumer<? super K, Throwable> onFailure) {
        if (maxInFlight < 1) {
            throw new IllegalArgumentException("maxInFlight must be at least 1, got " + maxInFlight);
        }
        this.executor = Objects.requireNonNull(executor, "executor");
        this.maxInFlight = maxInFlight;
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");
        this.onFailure = Objects.requireNonNull(onFailure, "onFailure");
    }

    /** {@code work} runs on a worker; {@code onResult} gets the result on the server thread, no earlier than the next tick. */
    public <R> void submit(K owner, Supplier<? extends R> work, Consumer<? super R> onResult) {
        Job<R> job = new Job<>(Objects.requireNonNull(owner, "owner"), Objects.requireNonNull(work, "work"), Objects.requireNonNull(onResult, "onResult"));
        queue.add(job);
        jobsByOwner.computeIfAbsent(owner, key -> new ArrayList<>(2)).add(job);
    }

    /** A cancelled job that is still running is charged its compute time when it finishes. */
    public void cancel(K owner) {
        List<Job<?>> jobs = jobsByOwner.remove(owner);
        if (jobs == null) {
            return;
        }
        for (Job<?> job : jobs) {
            job.cancelled = true;
            queue.remove(job);
            results.remove(job);
        }
    }

    public boolean hasJobs(K owner) {
        return jobsByOwner.containsKey(owner);
    }

    public void tick(long budgetNanos) {
        if (budgetNanos <= 0) {
            throw new IllegalArgumentException("The budget must be positive, got " + budgetNanos + " ns");
        }
        collectFinished();
        creditNanos = Math.min(creditNanos + budgetNanos, budgetNanos);
        applyResults(budgetNanos);
        startJobs();
    }

    private void collectFinished() {
        Job<?> job;
        while ((job = finished.poll()) != null) {
            running--;
            creditNanos -= job.runNanos;
            if (!job.cancelled) {
                results.add(job);
            }
        }
    }

    private void applyResults(long budgetNanos) {
        long start = nanoClock.getAsLong();
        while (!results.isEmpty() && nanoClock.getAsLong() - start < budgetNanos) {
            Job<?> job = results.poll();
            forget(job);
            if (job.failure != null) {
                onFailure.accept(job.owner, job.failure);
                continue;
            }
            try {
                job.deliver();
            } catch (RuntimeException e) {
                onFailure.accept(job.owner, e);
            }
        }
    }

    private void startJobs() {
        while (creditNanos > 0 && running < maxInFlight && !queue.isEmpty()) {
            Job<?> job = queue.poll();
            running++;
            try {
                executor.execute(job);
            } catch (RejectedExecutionException e) {
                running--;
                forget(job);
                onFailure.accept(job.owner, e);
            }
        }
    }

    private void forget(Job<?> job) {
        List<Job<?>> jobs = jobsByOwner.get(job.owner);
        if (jobs != null && jobs.remove(job) && jobs.isEmpty()) {
            jobsByOwner.remove(job.owner);
        }
    }

    public int queuedJobs() {
        return queue.size();
    }

    /** Including cancelled jobs still running. */
    public int runningJobs() {
        return running;
    }

    public int pendingResults() {
        return results.size();
    }

    /** Negative while a long job's overdraft is being repaid. */
    public long creditNanos() {
        return creditNanos;
    }

    /** The {@link ConcurrentLinkedQueue} hand-off to {@link #finished} publishes the result fields to the server thread. */
    private final class Job<R> implements Runnable {

        private final K owner;
        private final Supplier<? extends R> work;
        private final Consumer<? super R> onResult;

        /** Server thread only. */
        private boolean cancelled;
        private R result;
        private Throwable failure;
        private long runNanos;

        private Job(K owner, Supplier<? extends R> work, Consumer<? super R> onResult) {
            this.owner = owner;
            this.work = work;
            this.onResult = onResult;
        }

        @Override
        public void run() {
            long start = nanoClock.getAsLong();
            try {
                result = work.get();
            } catch (Throwable t) {
                // Reported on the server thread; a thread pool would otherwise swallow it.
                failure = t;
            }
            runNanos = nanoClock.getAsLong() - start;
            finished.add(this);
        }

        private void deliver() {
            onResult.accept(result);
        }
    }
}
