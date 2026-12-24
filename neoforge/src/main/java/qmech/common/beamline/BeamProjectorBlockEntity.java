package qmech.common.beamline;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;

/**
 * Shared emission and display lifetime for the four powered beam sources. A trace and its drawing survive a
 * pause together. Only an emitting source shows its drawing, independent of the block's active-light cooldown.
 */
public abstract class BeamProjectorBlockEntity extends MachineBlockEntity {

    private static final int SYNC_TICKS = 4;

    @Nullable
    private TracedBeam beam;
    private boolean emitting;
    private int draw;
    private BeamDisplay display = BeamDisplay.EMPTY;
    private AABB bounds;
    private boolean syncPending;
    private int syncCooldown;

    protected BeamProjectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int maxReceive) {
        super(type, pos, state, capacity, maxReceive, 0, List.of());
        bounds = new AABB(pos);
    }

    protected record TracedBeam(BeamTrace trace, BeamDisplay display) {
    }

    protected abstract TracedBeam traceBeam(ServerLevel level, BlockPos pos, Direction facing);

    protected abstract void emit(ServerLevel level, BeamTrace trace);

    /** FE drawn every tick the source emits; for a source that can run on less, its rating. */
    public abstract int energyPerTick();

    /** The FE the source draws this tick out of {@code stored}, or 0 to stay off. By default all or nothing. */
    protected int energyDraw(int stored) {
        return stored >= energyPerTick() ? energyPerTick() : 0;
    }

    /** Whether a positive draw makes the source emit; by default any does. A draw that doesn't emit becomes heat. */
    protected boolean emitsAt(int draw) {
        return true;
    }

    @Override
    protected final boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        draw = mayWork ? energyDraw(energy().getEnergyStored()) : 0;
        if (draw > 0) {
            energy().consume(draw);
        }
        emitting = draw > 0 && emitsAt(draw);
        BeamDisplay next = BeamDisplay.EMPTY;
        if (emitting) {
            Direction facing = state.getValue(MachineBlock.FACING);
            if (beam == null || !beam.trace.isCurrent(level, facing)) {
                beam = traceBeam(level, pos, facing);
            }
            next = beam.display;
            emit(level, beam.trace);
        }
        updateDisplay(next);
        return emitting;
    }

    private void updateDisplay(BeamDisplay next) {
        if (display != next) {
            syncPending |= !display.equals(next);
            display = next;
        }
        // Coalesce flickering power and fast dial changes. Flush the last change even if the source stays off.
        if (syncCooldown > 0) {
            syncCooldown--;
        }
        if (syncPending && syncCooldown == 0) {
            syncToClients();
            syncPending = false;
            syncCooldown = SYNC_TICKS;
        }
    }

    /** Whether or not the source emitted. */
    public int drawPerTick() {
        return draw;
    }

    protected boolean emitting() {
        return emitting;
    }

    protected void invalidateTrace() {
        beam = null;
    }

    public BeamStatus status() {
        return emitting && beam != null ? beam.trace.status() : BeamStatus.OFF;
    }

    @Nullable
    public BeamTrace trace() {
        return beam == null ? null : beam.trace;
    }

    protected int distance() {
        return beam == null ? 0 : beam.trace.distance();
    }

    public BeamDisplay display() {
        return display;
    }

    /** Client-side culling bounds, rebuilt only when a display arrives. */
    public AABB beamBounds() {
        return bounds;
    }

    @Override
    protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeClientData(tag, registries);
        display.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        invalidateTrace();
        display = BeamDisplay.read(tag);
        bounds = display.bounds(worldPosition);
    }
}
