package qmech.common;

import net.neoforged.neoforge.common.ModConfigSpec;
import qmech.common.research.ResearchSharing;

/** {@code config/qmech-server.toml}, synced to clients; a copy in a world's {@code serverconfig/} overrides it. */
public final class QMConfig {

    /** A full 20-qubit state takes 16 MiB, and memory doubles with every qubit. */
    public static final int HARD_MAX_QUBITS = 20;

    public static final Server SERVER;
    public static final ModConfigSpec SERVER_SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SERVER = new Server(builder);
        SERVER_SPEC = builder.build();
    }

    private QMConfig() {
    }

    public static final class Server {

        public final ModConfigSpec.DoubleValue simulationBudgetMillis;
        public final ModConfigSpec.IntValue simulationWorkerThreads;
        public final ModConfigSpec.IntValue maxQubits;
        public final ModConfigSpec.DoubleValue coherenceTimeMultiplier;
        public final ModConfigSpec.DoubleValue sunlightMultiplier;
        public final ModConfigSpec.BooleanValue giveManualOnFirstJoin;
        public final ModConfigSpec.EnumValue<ResearchSharing> researchSharing;
        public final ModConfigSpec.BooleanValue researchGates;

        private Server(ModConfigSpec.Builder builder) {
            builder.translation(QMLang.CONFIG_SIMULATION.key()).push("simulation");
            simulationBudgetMillis = builder
                    .comment("Compute time each dimension's simulations may use per server tick, in milliseconds.",
                            "Jobs run on worker threads; a long job borrows ahead and delays the dimension's next jobs.",
                            "Applying results on the server thread also stops for the tick after this much time.")
                    .translation(QMLang.CONFIG_BUDGET.key())
                    .defineInRange("budgetMillisPerTick", 10.0, 0.1, 50.0);
            simulationWorkerThreads = builder
                    .comment("Worker threads shared by all dimensions for simulation jobs.")
                    .translation(QMLang.CONFIG_WORKER_THREADS.key())
                    .worldRestart()
                    .defineInRange("workerThreads", 2, 1, 16);
            builder.pop();

            builder.translation(QMLang.CONFIG_QUANTUM.key()).push("quantum");
            maxQubits = builder
                    .comment("The largest qubit register any machine may simulate. Memory doubles with every qubit: 16 qubits take 1 MiB, 20 take 16 MiB.")
                    .translation(QMLang.CONFIG_MAX_QUBITS.key())
                    .defineInRange("maxQubits", 16, 1, HARD_MAX_QUBITS);
            coherenceTimeMultiplier = builder
                    .comment("Multiply every qubit's T₁ and T₂ by this factor. At 2.0, cells keep their state twice as long.",
                            "The next time a cell is read, the current setting applies to all time since its last read.")
                    .translation(QMLang.CONFIG_COHERENCE_TIME_MULTIPLIER.key())
                    .defineInRange("coherenceTimeMultiplier", 1.0, 0.1, 10.0);
            builder.pop();

            builder.translation(QMLang.CONFIG_ENERGY.key()).push("energy");
            sunlightMultiplier = builder
                    .comment("Multiply the FE a Photonic Generator makes from sunlight by this factor. At 1.0, a silicon cell makes 45 FE/t at a clear noon.",
                            "It scales sunlight only: a Power Laser's beam still returns less FE than the laser drew, so no loop gains energy.",
                            "The generator's output limit grows with it, so the buffer still drains while the sun shines.")
                    .translation(QMLang.CONFIG_SUNLIGHT_MULTIPLIER.key())
                    .defineInRange("sunlightMultiplier", 1.0, 0.0, 10.0);
            builder.pop();

            builder.translation(QMLang.CONFIG_GUIDE.key()).push("guide");
            giveManualOnFirstJoin = builder
                    .comment("Give each player a Laboratory Manual the first time they join while this is on.")
                    .translation(QMLang.CONFIG_GIVE_MANUAL.key())
                    .define("giveManualOnFirstJoin", true);
            builder.pop();

            builder.translation(QMLang.CONFIG_RESEARCH.key()).push("research");
            researchSharing = builder
                    .comment("Who shares research.",
                            "PLAYER: each player researches on their own.",
                            "TEAM: each FTB Teams party shares one research tree, which belongs to the party: a player who joins gets all of it,",
                            "one who leaves keeps none. A player in no party, or every player on a server without FTB Teams, researches on their own.",
                            "SERVER: everyone shares one research tree.",
                            "Each player's, team's and the server's research is kept apart, so switching back and forth loses nothing.")
                    .translation(QMLang.CONFIG_SHARING.key())
                    .defineEnum("sharing", ResearchSharing.PLAYER);
            researchGates = builder
                    .comment("Whether research gates content. When off, every Laboratory recipe crafts and every guide page is open to everyone.",
                            "Research is still tracked, so turning gates back on takes up where everyone was.")
                    .translation(QMLang.CONFIG_GATES.key())
                    .define("gates", true);
            builder.pop();
        }

        public long simulationBudgetNanos() {
            return Math.round(simulationBudgetMillis.get() * 1_000_000.0);
        }
    }
}
