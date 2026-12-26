package qmech.common.energy.cable;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import qmech.common.environment.CryocoolerBlock;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.physics.electric.CableLine;
import qmech.physics.electric.EnergySplit;
import qmech.physics.electric.SuperconductingLine;

/**
 * Touching cables in loaded chunks and the blocks they connect to. Built by flood fill on first use, dropped by
 * {@link CableNetworks} whenever it could have changed, never saved. FE pushed in goes on at once, split evenly among the
 * connected blocks that take it ({@link EnergySplit}), times the transmission of the cheapest path from the entry cable to
 * the one beside the block ({@link CableLine}, {@link SuperconductingLine}). A block touching the network on several faces
 * takes through the one with the best path, since its faces may share one buffer. It takes in at most its lowest cable
 * rating per tick, and never more than the blocks accept. Each connection keeps the fraction of a unit it was owed for the
 * next delivery; nothing goes back to the face that pushed it in.
 */
final class CableNetwork {

    static final int READING_TICKS = 20;

    private static final Direction[] DIRECTIONS = Direction.values();

    private final long[] cables;
    private final Long2IntOpenHashMap nodeByPos;
    private final double[] attenuation;
    private final int[][] neighbours;
    private final Connection[] connections;
    /** How many distinct blocks the connections lead to. */
    private final int blocks;
    /** The index in {@link #runs} of each cable's superconducting run, or -1 for a cable that has none. */
    private final int[] runOf;
    private final CableReading.Cooling[] runs;
    private final LongSet chunks;
    private final int rating;
    private final Long2ObjectOpenHashMap<double[]> transmissionsByEntry = new Long2ObjectOpenHashMap<>();

    private long tick = Long.MIN_VALUE;
    private int takenThisTick;
    private boolean transferring;

    private long window = Long.MIN_VALUE;
    private boolean windowWhole;
    private double windowCarried;
    private double windowLost;
    @Nullable
    private CableReading.Flow lastFlow;

    private CableNetwork(long[] cables, Long2IntOpenHashMap nodeByPos, double[] attenuation, int[][] neighbours, Connection[] connections,
            int blocks, int[] runOf, CableReading.Cooling[] runs, LongSet chunks, int rating) {
        this.cables = cables;
        this.nodeByPos = nodeByPos;
        this.attenuation = attenuation;
        this.neighbours = neighbours;
        this.connections = connections;
        this.blocks = blocks;
        this.runOf = runOf;
        this.runs = runs;
        this.chunks = chunks;
        this.rating = rating;
    }

    static CableNetwork build(ServerLevel level, BlockPos start) {
        Long2IntOpenHashMap nodeByPos = new Long2IntOpenHashMap();
        nodeByPos.defaultReturnValue(-1);
        LongArrayList cables = new LongArrayList();
        List<BlockState> states = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        nodeByPos.put(start.asLong(), 0);
        cables.add(start.asLong());
        states.add(level.getBlockState(start));
        queue.add(start);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction direction : DIRECTIONS) {
                cursor.setWithOffset(pos, direction);
                long key = cursor.asLong();
                if (nodeByPos.containsKey(key) || !level.isLoaded(cursor)) {
                    continue;
                }
                BlockState state = level.getBlockState(cursor);
                if (state.getBlock() instanceof CableBlock) {
                    nodeByPos.put(key, cables.size());
                    cables.add(key);
                    states.add(state);
                    queue.add(cursor.immutable());
                }
            }
        }

        int count = cables.size();
        double[] attenuation = new double[count];
        int[][] neighbours = new int[count][];
        List<Connection> connections = new ArrayList<>();
        Long2IntOpenHashMap blockByPos = new Long2IntOpenHashMap();
        LongSet chunks = new LongOpenHashSet();
        int rating = Integer.MAX_VALUE;
        for (int node = 0; node < count; node++) {
            BlockPos pos = BlockPos.of(cables.getLong(node));
            BlockState state = states.get(node);
            CableBlock cable = (CableBlock) state.getBlock();
            attenuation[node] = cable.attenuation();
            rating = Math.min(rating, cable.rating());
            IntArrayList adjacent = new IntArrayList();
            for (Direction direction : DIRECTIONS) {
                BlockPos neighbourPos = pos.relative(direction);
                // A chunk next to a cable decides what the network reaches when it loads or unloads.
                chunks.add(ChunkPos.asLong(neighbourPos));
                int neighbour = nodeByPos.get(neighbourPos.asLong());
                if (neighbour >= 0) {
                    adjacent.add(neighbour);
                } else if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction))) {
                    int block = blockByPos.computeIfAbsent(neighbourPos.asLong(), key -> blockByPos.size());
                    connections.add(new Connection(node, direction, block,
                            BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level, neighbourPos, direction.getOpposite())));
                }
            }
            neighbours[node] = adjacent.toIntArray();
        }

        int[] runOf = new int[count];
        Arrays.fill(runOf, -1);
        List<CableReading.Cooling> runs = new ArrayList<>();
        for (int node = 0; node < count; node++) {
            if (runOf[node] < 0 && states.get(node).getBlock() instanceof SuperconductingCableBlock cable) {
                runs.add(cool(level, cables, states, neighbours, attenuation, runOf, node, cable, runs.size()));
            }
        }
        return new CableNetwork(cables.toLongArray(), nodeByPos, attenuation, neighbours, connections.toArray(Connection[]::new), blockByPos.size(),
                runOf, runs.toArray(CableReading.Cooling[]::new), chunks, rating);
    }

    /**
     * Gathers the run of touching {@code cable} blocks from {@code start}, counts the Cryocoolers whose front touches it,
     * and gives its blocks no attenuation if they keep it cold.
     */
    private static CableReading.Cooling cool(ServerLevel level, LongArrayList cables, List<BlockState> states, int[][] neighbours, double[] attenuation,
            int[] runOf, int start, SuperconductingCableBlock cable, int run) {
        IntArrayList members = new IntArrayList();
        runOf[start] = run;
        members.add(start);
        for (int i = 0; i < members.size(); i++) {
            for (int next : neighbours[members.getInt(i)]) {
                if (runOf[next] < 0 && states.get(next).getBlock() == cable) {
                    runOf[next] = run;
                    members.add(next);
                }
            }
        }
        int coldHeads = 0;
        int coolingDown = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int i = 0; i < members.size(); i++) {
            BlockPos pos = BlockPos.of(cables.getLong(members.getInt(i)));
            for (Direction direction : DIRECTIONS) {
                cursor.setWithOffset(pos, direction);
                if (!level.isLoaded(cursor)) {
                    continue;
                }
                BlockState state = level.getBlockState(cursor);
                // A cooler's front touches one block, so no cooler is counted twice.
                if (state.getBlock() instanceof CryocoolerBlock && state.getValue(MachineBlock.FACING) == direction.getOpposite()
                        && level.getBlockEntity(cursor) instanceof CryocoolerBlockEntity cooler) {
                    if (cooler.hasColdHead()) {
                        coldHeads++;
                    } else if (cooler.isCooling()) {
                        coolingDown++;
                    }
                }
            }
        }
        SuperconductingLine line = cable.line();
        boolean superconducting = line.superconducts(members.size(), coldHeads);
        if (superconducting) {
            for (int i = 0; i < members.size(); i++) {
                attenuation[members.getInt(i)] = 0;
            }
        }
        return new CableReading.Cooling(members.size(), coldHeads, coolingDown, line.coldHeadsNeeded(members.size()), line.criticalTemperature(),
                superconducting);
    }

    long[] cables() {
        return cables;
    }

    boolean touchesChunk(long chunk) {
        return chunks.contains(chunk);
    }

    /**
     * Takes up to {@code maxReceive} FE in at the cable at {@code entry} and hands it on.
     *
     * @param from the side of the entry cable the FE comes in through, whose neighbour gets none of it; null if unknown
     * @return the FE taken in
     */
    int receive(ServerLevel level, BlockPos entry, @Nullable Direction from, int maxReceive, boolean simulate) {
        int entryNode = nodeByPos.get(entry.asLong());
        if (transferring || entryNode < 0 || maxReceive <= 0) {
            // A block we hand FE to may push it back into the network at once; it gets nothing back.
            return 0;
        }
        long now = level.getGameTime();
        if (now != tick) {
            tick = now;
            takenThisTick = 0;
        }
        int budget = Math.min(maxReceive, rating - takenThisTick);
        if (budget <= 0) {
            return 0;
        }

        double[] transmissions = transmissionsFrom(entryNode);
        IEnergyStorage[] targets = new IEnergyStorage[connections.length];
        double[] needs = new double[connections.length];
        int[] chosen = new int[blocks];
        Arrays.fill(chosen, -1);
        for (int i = 0; i < connections.length; i++) {
            Connection connection = connections[i];
            if (connection.node == entryNode && connection.side == from || transmissions[i] <= 0) {
                continue;
            }
            IEnergyStorage target = connection.cache.getCapability();
            if (target == null || !target.canReceive()) {
                continue;
            }
            // The most that could arrive here this time: the whole budget, with the fraction already owed.
            int mostArriving = Math.max(1, (int) Math.floor(budget * transmissions[i] + connection.owed));
            int wants = target.receiveEnergy(mostArriving, true);
            if (wants <= 0) {
                continue;
            }
            int other = chosen[connection.block];
            if (other >= 0) {
                if (transmissions[other] >= transmissions[i]) {
                    continue;
                }
                targets[other] = null;
                needs[other] = 0;
            }
            chosen[connection.block] = i;
            targets[i] = target;
            // A block that takes all of it may have the whole budget. One that takes less gets what makes exactly its
            // FE arrive, the fraction owed included.
            needs[i] = wants >= mostArriving ? budget : Math.max(0, wants - connection.owed) / transmissions[i];
        }
        double[] shares = EnergySplit.share(budget, needs);
        double total = Arrays.stream(shares).sum();
        if (!(total > 0)) {
            return 0;
        }
        // Rounded down, but never to nothing: the fractions owed would otherwise leave a last unit that never arrives.
        int taken = Math.max(1, Math.min(budget, (int) Math.floor(total + 1e-9)));
        if (simulate) {
            return taken;
        }

        double scale = taken / total;
        double lost = 0;
        double unsent = 0;
        transferring = true;
        try {
            for (int i = 0; i < connections.length; i++) {
                if (targets[i] == null || shares[i] <= 0) {
                    continue;
                }
                Connection connection = connections[i];
                double sent = shares[i] * scale;
                double arriving = sent * transmissions[i] + connection.owed;
                int whole = (int) Math.floor(arriving);
                int accepted = whole > 0 ? targets[i].receiveEnergy(whole, false) : 0;
                // A block that takes less than it said (one buffer behind several ports) leaves the rest at the source.
                int refused = whole - accepted;
                double kept = Math.min(sent, refused / transmissions[i]);
                connection.owed = arriving - whole + refused - kept * transmissions[i];
                lost += (sent - kept) * (1 - transmissions[i]);
                unsent += kept;
            }
        } finally {
            transferring = false;
        }
        int drawn = (int) Math.ceil(taken - unsent - 1e-9);
        lost += drawn - (taken - unsent);
        takenThisTick += drawn;
        record(now, drawn, lost);
        return drawn;
    }

    CableReading reading(long now, BlockPos pos) {
        record(now, 0, 0);
        int linked = 0;
        for (Connection connection : connections) {
            if (connection.cache.getCapability() != null) {
                linked++;
            }
        }
        int node = nodeByPos.get(pos.asLong());
        return new CableReading(cables.length, linked, rating, lastFlow, node >= 0 && runOf[node] >= 0 ? runs[runOf[node]] : null);
    }

    /**
     * Adds to the reading window, which runs over whole {@link #READING_TICKS}-tick stretches of game time. A window that
     * closes becomes the reading; if a whole window passed with nothing, the reading is idle. The network's first
     * window started part way through, so it gives no reading.
     */
    private void record(long now, double carried, double lost) {
        long index = Math.floorDiv(now, READING_TICKS);
        if (index != window) {
            if (window != Long.MIN_VALUE) {
                if (index > window + 1) {
                    lastFlow = CableReading.Flow.IDLE;
                } else if (windowWhole) {
                    lastFlow = new CableReading.Flow(windowCarried / READING_TICKS, windowLost / READING_TICKS);
                }
            }
            windowWhole = window != Long.MIN_VALUE;
            window = index;
            windowCarried = 0;
            windowLost = 0;
        }
        windowCarried += carried;
        windowLost += lost;
    }

    /**
     * The transmission from the entry cable to each connection, along the path of least attenuation (Dijkstra over
     * the cables, each cable's attenuation counted once, entry and exit included). Kept for the network's life.
     */
    private double[] transmissionsFrom(int entryNode) {
        double[] cached = transmissionsByEntry.get(entryNode);
        if (cached != null) {
            return cached;
        }
        double[] distance = new double[cables.length];
        Arrays.fill(distance, Double.POSITIVE_INFINITY);
        distance[entryNode] = attenuation[entryNode];
        PriorityQueue<double[]> queue = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        queue.add(new double[] {distance[entryNode], entryNode});
        while (!queue.isEmpty()) {
            double[] head = queue.poll();
            int node = (int) head[1];
            if (head[0] > distance[node]) {
                continue;
            }
            for (int next : neighbours[node]) {
                double through = distance[node] + attenuation[next];
                if (through < distance[next]) {
                    distance[next] = through;
                    queue.add(new double[] {through, next});
                }
            }
        }
        double[] transmissions = new double[connections.length];
        for (int i = 0; i < connections.length; i++) {
            double path = distance[connections[i].node];
            transmissions[i] = path == Double.POSITIVE_INFINITY ? 0 : CableLine.transmission(path);
        }
        transmissionsByEntry.put(entryNode, transmissions);
        return transmissions;
    }

    private static final class Connection {
        private final int node;
        private final Direction side;
        /** The block it leads to, numbered within the network. */
        private final int block;
        private final BlockCapabilityCache<IEnergyStorage, Direction> cache;
        private double owed;

        private Connection(int node, Direction side, int block, BlockCapabilityCache<IEnergyStorage, Direction> cache) {
            this.node = node;
            this.side = side;
            this.block = block;
            this.cache = cache;
        }
    }
}
