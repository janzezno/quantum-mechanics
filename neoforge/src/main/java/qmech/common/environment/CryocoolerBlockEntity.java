package qmech.common.environment;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.energy.cable.CableNetworks;
import qmech.common.energy.cable.SuperconductingCableBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.qubit.QubitEnclosureBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * Cools what its front faces ({@link Cryogenics}), drawing {@value #ENERGY_PER_TICK} FE per tick: the inside of a Qubit
 * Storage or Scanner Dock, or a superconducting cable. It runs only with one of them at its cold head. On a cable it keeps
 * the head's temperature itself, saved, along {@link Cryogenics#CRYOSTAT}, and the cable network is rebuilt each time the
 * head crosses the cable's critical temperature. Its helium is a closed cycle and never runs out.
 */
public class CryocoolerBlockEntity extends MachineBlockEntity {

    public static final int CAPACITY = 10_000;
    public static final int MAX_RECEIVE = 200;
    public static final int ENERGY_PER_TICK = 20;
    public static final int SAMPLE_INTERVAL = QubitEnclosureBlockEntity.SAMPLE_INTERVAL;

    public static final int DATA_STATUS = BASE_DATA_COUNT;
    /** The temperature of what the cooler cools in millikelvin (a storage's inside, or its cold head on a cable), or -1. */
    public static final int DATA_TEMPERATURE = BASE_DATA_COUNT + 1;
    public static final int DATA_LOAD = BASE_DATA_COUNT + 2;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 3;

    public static final int STATUS_NO_LOAD = 0;
    public static final int STATUS_STOPPED = 1;
    public static final int STATUS_COOLING = 2;

    public static final int LOAD_NONE = 0;
    public static final int LOAD_STORAGE = 1;
    public static final int LOAD_CABLE = 2;

    private static final String TAG_HEAD_TEMPERATURE = "head_temperature";
    private static final long NOT_YET = Long.MIN_VALUE;

    private int status = STATUS_NO_LOAD;
    /** The cold head's temperature on a cable in K; NaN with no cable at the front. */
    private double headTemperature = Double.NaN;
    /** The tick {@link #headTemperature} belongs to; {@link #NOT_YET} since loading, so unloaded time doesn't count. */
    private long headTime = NOT_YET;
    /** Ticks the cooler ran since {@link #headTime}. */
    private long runningTicks;
    /** Whether the head was below the cable's critical temperature when last updated: what the cable network counts. */
    private boolean coldHead;
    private int sampleCooldown;

    public CryocoolerBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.CRYOCOOLER.get(), pos, state, CAPACITY, MAX_RECEIVE, 0, List.of());
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        BlockPos front = pos.relative(facing());
        SuperconductingCableBlock cable = cableAt(level, front);
        QubitEnclosureBlockEntity storage = storage();
        if (cable == null && storage == null) {
            status = STATUS_NO_LOAD;
            forgetHead(level, front);
            return false;
        }
        boolean running = mayWork && energy().getEnergyStored() >= ENERGY_PER_TICK;
        if (running) {
            energy().consume(ENERGY_PER_TICK);
            runningTicks++;
            if (storage != null) {
                storage.recordCooling(level.getGameTime());
            }
        }
        status = running ? STATUS_COOLING : STATUS_STOPPED;
        if (cable == null) {
            forgetHead(level, front);
        } else if (--sampleCooldown <= 0) {
            sampleCooldown = SAMPLE_INTERVAL;
            updateHead(level, front, cable);
        }
        return running;
    }

    /** Moves the cold head along the cryostat curve to now, cooled for the ticks the cooler ran and warming for the rest. */
    private void updateHead(ServerLevel level, BlockPos front, SuperconductingCableBlock cable) {
        double ambient = Environments.sample(level, front).temperature();
        long now = level.getGameTime();
        double before = headTemperature;
        if (Double.isNaN(headTemperature)) {
            headTemperature = ambient;
        } else if (headTime != NOT_YET && now > headTime) {
            long idleTicks = Math.max(0, now - headTime - runningTicks);
            headTemperature = Cryogenics.CRYOSTAT.temperatureAfterDuty(headTemperature, ambient, runningTicks / 20.0, idleTicks / 20.0);
        }
        headTime = now;
        runningTicks = 0;
        if (Double.compare(before, headTemperature) != 0) {
            setChanged();
        }
        setColdHead(level, front, cable.line().superconductsAt(headTemperature));
    }

    /** The next cable starts from its surroundings. */
    private void forgetHead(ServerLevel level, BlockPos front) {
        if (!Double.isNaN(headTemperature)) {
            headTemperature = Double.NaN;
            headTime = NOT_YET;
            runningTicks = 0;
            setChanged();
        }
        setColdHead(level, front, false);
    }

    private void setColdHead(ServerLevel level, BlockPos front, boolean cold) {
        if (cold != coldHead) {
            coldHead = cold;
            CableNetworks.coolingChanged(level, front);
        }
    }

    public boolean hasColdHead() {
        return coldHead;
    }

    public boolean isCooling() {
        return status == STATUS_COOLING;
    }

    public double headTemperature() {
        return headTemperature;
    }

    @Nullable
    public QubitEnclosureBlockEntity storage() {
        return level != null && level.getBlockEntity(worldPosition.relative(facing())) instanceof QubitEnclosureBlockEntity enclosure
                && enclosure.takesColdHeads() ? enclosure : null;
    }

    @Nullable
    private static SuperconductingCableBlock cableAt(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof SuperconductingCableBlock cable ? cable : null;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (coldHead && level instanceof ServerLevel serverLevel) {
            // The run loses this head's share.
            coldHead = false;
            CableNetworks.coolingChanged(serverLevel, worldPosition.relative(facing()));
        }
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_STATUS -> status;
            case DATA_TEMPERATURE -> {
                double temperature = Double.NaN;
                QubitEnclosureBlockEntity storage = storage();
                if (storage != null) {
                    temperature = storage.interior().temperature();
                } else if (!Double.isNaN(headTemperature)) {
                    temperature = headTemperature;
                }
                yield Double.isNaN(temperature) ? -1 : (int) Math.min(Integer.MAX_VALUE, Math.round(temperature * 1000));
            }
            case DATA_LOAD -> storage() != null ? LOAD_STORAGE : !Double.isNaN(headTemperature) ? LOAD_CABLE : LOAD_NONE;
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new CryocoolerMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!Double.isNaN(headTemperature)) {
            tag.putDouble(TAG_HEAD_TEMPERATURE, headTemperature);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        double saved = tag.contains(TAG_HEAD_TEMPERATURE) ? tag.getDouble(TAG_HEAD_TEMPERATURE) : Double.NaN;
        headTemperature = saved >= 0 && saved < Double.POSITIVE_INFINITY ? saved : Double.NaN;
        headTime = NOT_YET;
        runningTicks = 0;
    }
}
