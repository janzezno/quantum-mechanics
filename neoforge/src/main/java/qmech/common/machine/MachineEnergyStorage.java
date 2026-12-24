package qmech.common.machine;

import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** A machine's FE buffer. The per-call limits apply to neighbours; {@link #generate} and {@link #consume} ignore them. */
public class MachineEnergyStorage extends EnergyStorage {

    private final Runnable onChanged;
    private final IEnergyStorage receiveOnly = new View(true, false);
    private final IEnergyStorage extractOnly = new View(false, true);

    public MachineEnergyStorage(int capacity, int maxReceive, int maxExtract, Runnable onChanged) {
        super(capacity, maxReceive, maxExtract);
        this.onChanged = onChanged;
    }

    @Nullable
    public IEnergyStorage view(SideMode mode) {
        return switch (mode) {
            case NONE -> null;
            case INPUT -> receiveOnly;
            // Energy is never offered Out 1 or Out 2 (SideConfig.modes); a forged one is treated as Out.
            case OUTPUT, OUTPUT_1, OUTPUT_2 -> extractOnly;
            case BOTH -> this;
        };
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int received = super.receiveEnergy(toReceive, simulate);
        if (received > 0 && !simulate) {
            onChanged.run();
        }
        return received;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        int extracted = super.extractEnergy(toExtract, simulate);
        if (extracted > 0 && !simulate) {
            onChanged.run();
        }
        return extracted;
    }

    public int generate(int amount) {
        int added = Math.min(amount, capacity - energy);
        if (added > 0) {
            energy += added;
            onChanged.run();
        }
        return added;
    }

    public int consume(int amount) {
        int removed = Math.min(amount, energy);
        if (removed > 0) {
            energy -= removed;
            onChanged.run();
        }
        return removed;
    }

    public void setMaxExtract(int maxExtract) {
        this.maxExtract = Math.max(0, maxExtract);
    }

    public int room() {
        return capacity - energy;
    }

    /** For loading and tests. */
    public void setEnergy(int energy) {
        this.energy = Math.clamp(energy, 0, capacity);
        onChanged.run();
    }

    private final class View implements IEnergyStorage {

        private final boolean receive;
        private final boolean extract;

        View(boolean receive, boolean extract) {
            this.receive = receive;
            this.extract = extract;
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            return receive ? MachineEnergyStorage.this.receiveEnergy(toReceive, simulate) : 0;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return extract ? MachineEnergyStorage.this.extractEnergy(toExtract, simulate) : 0;
        }

        @Override
        public int getEnergyStored() {
            return MachineEnergyStorage.this.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return MachineEnergyStorage.this.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return extract && MachineEnergyStorage.this.canExtract();
        }

        @Override
        public boolean canReceive() {
            return receive && MachineEnergyStorage.this.canReceive();
        }
    }
}
