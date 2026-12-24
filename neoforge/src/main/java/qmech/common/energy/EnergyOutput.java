package qmech.common.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.SideConfig;

/**
 * A generator's push of FE into the neighbours on its energy output faces, as its side configuration sets them.
 */
public final class EnergyOutput {

    private static final Direction[] DIRECTIONS = Direction.values();

    private final MachineBlockEntity machine;
    @Nullable
    private BlockCapabilityCache<IEnergyStorage, Direction>[] neighbours;

    public EnergyOutput(MachineBlockEntity machine) {
        this.machine = machine;
    }

    /**
     * Hands up to {@code maxPerTick} FE from the machine's buffer to the neighbours that take it, in direction order.
     */
    public void push(ServerLevel level, BlockPos pos, int maxPerTick) {
        if (machine.energy().getEnergyStored() <= 0) {
            return;
        }
        if (neighbours == null) {
            neighbours = createNeighbourCaches(level, pos);
        }
        int budget = Math.min(maxPerTick, machine.energy().getEnergyStored());
        for (int i = 0; i < DIRECTIONS.length; i++) {
            if (!machine.sideMode(SideConfig.Type.ENERGY, DIRECTIONS[i]).allowsOutput()) {
                continue;
            }
            IEnergyStorage target = neighbours[i].getCapability();
            if (target == null || !target.canReceive()) {
                continue;
            }
            int sent = target.receiveEnergy(budget, false);
            machine.energy().consume(sent);
            budget -= sent;
            if (budget <= 0) {
                return;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static BlockCapabilityCache<IEnergyStorage, Direction>[] createNeighbourCaches(ServerLevel level, BlockPos pos) {
        BlockCapabilityCache<IEnergyStorage, Direction>[] caches = new BlockCapabilityCache[DIRECTIONS.length];
        for (int i = 0; i < DIRECTIONS.length; i++) {
            Direction direction = DIRECTIONS[i];
            caches[i] = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level, pos.relative(direction), direction.getOpposite());
        }
        return caches;
    }
}
