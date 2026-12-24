package qmech.common.energy.cable;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlocks;

/**
 * The cable networks of each loaded level, built on first use and dropped when a cable is placed, removed or reconnected,
 * a cold head on a superconducting run crosses its critical temperature, or a chunk the network touches loads or unloads.
 * Networks hold no FE, so dropping one loses at most the fractions of a unit it owed.
 */
public final class CableNetworks {

    private static final Map<ResourceKey<Level>, Long2ObjectOpenHashMap<CableNetwork>> LEVELS = new HashMap<>();

    private CableNetworks() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, blockEntity, side) -> new Entry(level, pos.immutable(), side),
                QMBlocks.COPPER_CABLE.get(), QMBlocks.NIOBIUM_CABLE.get());
    }

    public static CableReading reading(ServerLevel level, BlockPos pos) {
        CableNetwork network = networkAt(level, pos);
        return network == null ? CableReading.NONE : network.reading(level.getGameTime(), pos);
    }

    /** As when a cold head on it crossed the cable's critical temperature. */
    public static void coolingChanged(ServerLevel level, BlockPos pos) {
        changed(level, pos);
    }

    static void changed(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Long2ObjectOpenHashMap<CableNetwork> networks = LEVELS.get(serverLevel.dimension());
        if (networks == null) {
            return;
        }
        drop(networks, networks.get(pos.asLong()));
        for (Direction direction : Direction.values()) {
            drop(networks, networks.get(pos.relative(direction).asLong()));
        }
    }

    @Nullable
    static CableNetwork networkAt(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof CableBlock)) {
            return null;
        }
        Long2ObjectOpenHashMap<CableNetwork> networks = LEVELS.computeIfAbsent(level.dimension(), key -> new Long2ObjectOpenHashMap<>());
        CableNetwork network = networks.get(pos.asLong());
        if (network == null) {
            network = CableNetwork.build(level, pos);
            for (long cable : network.cables()) {
                networks.put(cable, network);
            }
        }
        return network;
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        chunkChanged(event.getLevel(), event.getChunk().getPos().toLong());
    }

    public static void onChunkUnload(ChunkEvent.Unload event) {
        chunkChanged(event.getLevel(), event.getChunk().getPos().toLong());
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LEVELS.remove(level.dimension());
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        LEVELS.clear();
    }

    private static void chunkChanged(Object level, long chunk) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverLevel.getServer().isSameThread()) {
            serverLevel.getServer().execute(() -> chunkChanged(serverLevel, chunk));
            return;
        }
        Long2ObjectOpenHashMap<CableNetwork> networks = LEVELS.get(serverLevel.dimension());
        if (networks == null || networks.isEmpty()) {
            return;
        }
        networks.values().stream().distinct().filter(network -> network.touchesChunk(chunk)).toList().forEach(network -> drop(networks, network));
    }

    private static void drop(Long2ObjectOpenHashMap<CableNetwork> networks, @Nullable CableNetwork network) {
        if (network == null) {
            return;
        }
        for (long cable : network.cables()) {
            networks.remove(cable, network);
        }
    }

    /**
     * One cable's FE capability, seen from one side. It finds its network at each call, so a cache holding it stays
     * valid while the cable stands, however often the network is rebuilt.
     *
     * @param side the side of the cable the caller touches, which gets none of what it pushes in; null if unknown
     */
    private record Entry(Level level, BlockPos pos, @Nullable Direction side) implements IEnergyStorage {

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (!(level instanceof ServerLevel serverLevel)) {
                return 0;
            }
            CableNetwork network = networkAt(serverLevel, pos);
            return network == null ? 0 : network.receive(serverLevel, pos, side, toReceive, simulate);
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return 0;
        }

        @Override
        public int getMaxEnergyStored() {
            return level.getBlockState(pos).getBlock() instanceof CableBlock cable ? cable.rating() : 0;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
