package qmech.common.simulation;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.physics.sim.SimulationScheduler;

/**
 * The world side of {@link SimulationScheduler}: one scheduler per server level, all sharing one pool of worker
 * threads, each ticked at the end of its level's tick with the configured budget.
 * <p>
 * Schedulers and the pool are created on first use and dropped when the server stops, so an integrated server that
 * opens another world starts clean. All methods are called on the server thread.
 */
public final class LevelSimulations {

    private static final Map<ResourceKey<Level>, SimulationScheduler<BlockPos>> SCHEDULERS = new HashMap<>();
    @Nullable
    private static ExecutorService workers;

    private LevelSimulations() {
    }

    /**
     * Queues a job owned by the block at {@code owner}. The job runs on a worker thread and must not touch the world;
     * {@code onResult} runs on the server thread during a later level tick.
     */
    public static <R> void submit(ServerLevel level, BlockPos owner, Supplier<R> work, Consumer<R> onResult) {
        scheduler(level).submit(owner.immutable(), work, onResult);
    }

    /**
     * Drops the jobs of the block at {@code owner} and discards results still in flight.
     */
    public static void cancel(ServerLevel level, BlockPos owner) {
        SimulationScheduler<BlockPos> scheduler = SCHEDULERS.get(level.dimension());
        if (scheduler != null) {
            scheduler.cancel(owner);
        }
    }

    /**
     * Whether the block at {@code owner} has a job queued, running, or waiting for its result to be applied.
     */
    public static boolean hasJobs(ServerLevel level, BlockPos owner) {
        SimulationScheduler<BlockPos> scheduler = SCHEDULERS.get(level.dimension());
        return scheduler != null && scheduler.hasJobs(owner);
    }

    private static SimulationScheduler<BlockPos> scheduler(ServerLevel level) {
        return SCHEDULERS.computeIfAbsent(level.dimension(), dimension -> {
            int threads = QMConfig.SERVER.simulationWorkerThreads.get();
            return new SimulationScheduler<>(workers(threads), threads, System::nanoTime,
                    (owner, error) -> QuantumMechanics.LOGGER.error("Simulation job of the machine at {} in {} failed", owner, dimension.location(), error));
        });
    }

    private static ExecutorService workers(int threads) {
        if (workers == null) {
            workers = Executors.newFixedThreadPool(threads, new WorkerThreadFactory());
        }
        return workers;
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            SimulationScheduler<BlockPos> scheduler = SCHEDULERS.get(level.dimension());
            if (scheduler != null) {
                scheduler.tick(QMConfig.SERVER.simulationBudgetNanos());
            }
        }
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            SCHEDULERS.remove(level.dimension());
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        SCHEDULERS.clear();
        if (workers != null) {
            // Jobs compute from captured data only, so interrupting them loses nothing that was saved.
            workers.shutdownNow();
            workers = null;
        }
    }

    /**
     * Named daemon threads, so a stuck job can never keep the JVM alive after the server stops.
     */
    private static final class WorkerThreadFactory implements ThreadFactory {

        private final AtomicInteger count = new AtomicInteger();

        @Override
        public Thread newThread(Runnable task) {
            Thread thread = new Thread(task, "qmech-simulation-" + count.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }
}
