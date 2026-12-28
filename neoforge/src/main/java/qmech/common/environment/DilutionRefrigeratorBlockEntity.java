package qmech.common.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.SideMode;
import qmech.common.multiblock.MultiblockPattern.Cell;
import qmech.common.multiblock.MultiblockPattern.Mismatch;
import qmech.common.qubit.QubitEnclosureBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

/**
 * The controller of a formed {@link DilutionRefrigeratorStructure}. While formed and powered it cools its interior along
 * {@link Cryogenics#DILUTION}, and its casings shield the interior as a Decoherence Shield does. A broken structure or a
 * power cut stops the circulation, and the interior warms.
 */
public class DilutionRefrigeratorBlockEntity extends QubitEnclosureBlockEntity {

    public static final int CAPACITY = 20_000;
    public static final int MAX_RECEIVE = 500;
    public static final int ENERGY_PER_TICK = 100;
    public static final int FORMATION_INTERVAL = SAMPLE_INTERVAL;

    public static final int DATA_STATUS = QubitEnclosureBlockEntity.DATA_COUNT;
    /** The block the structure needs at the first wrong position: its registry id plus one, 0 when formed. */
    public static final int DATA_MISSING_BLOCK = DATA_STATUS + 1;
    public static final int DATA_MISSING_X = DATA_STATUS + 2;
    public static final int DATA_MISSING_Y = DATA_STATUS + 3;
    public static final int DATA_MISSING_Z = DATA_STATUS + 4;
    /** 1 when the first wrong position is a casing another complete refrigerator also uses, at the shared position. */
    public static final int DATA_SHARED = DATA_STATUS + 5;
    public static final int DATA_SHARED_X = DATA_STATUS + 6;
    public static final int DATA_SHARED_Y = DATA_STATUS + 7;
    public static final int DATA_SHARED_Z = DATA_STATUS + 8;
    public static final int DATA_COUNT = DATA_STATUS + 9;

    public static final int STATUS_UNFORMED = 0;
    public static final int STATUS_STOPPED = 1;
    public static final int STATUS_PRECOOLING = 2;
    public static final int STATUS_DILUTING = 3;

    @Nullable
    private Mismatch mismatch;
    private boolean formed;
    private boolean running;
    private int formationCooldown;

    public DilutionRefrigeratorBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.DILUTION_REFRIGERATOR.get(), pos, state, CAPACITY, MAX_RECEIVE);
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        if (--formationCooldown <= 0) {
            formationCooldown = FORMATION_INTERVAL;
            mismatch = DilutionRefrigeratorStructure.PATTERN.check(level, pos, facing());
            formed = mismatch == null;
            linkPorts(level, formed);
        }
        running = formed && mayWork && energy().getEnergyStored() >= ENERGY_PER_TICK;
        if (running) {
            energy().consume(ENERGY_PER_TICK);
            recordCooling(level.getGameTime());
        }
        super.tickMachine(level, pos, state, mayWork);
        return running;
    }

    /** Links the ports and other linked parts in this structure's cells to it, or unlinks the ones linked to it. */
    void linkPorts(ServerLevel level, boolean link) {
        BlockPos pos = getBlockPos();
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        for (Cell part : DilutionRefrigeratorStructure.PATTERN.cells(facing())) {
            cell.setWithOffset(pos, part.offset());
            if (level.isLoaded(cell) && level.getBlockEntity(cell) instanceof CryostatLink linked) {
                if (link) {
                    linked.link(pos);
                } else if (pos.equals(linked.controller())) {
                    linked.link(null);
                }
            }
        }
    }

    /** Whether a part of the shell may draw this much, which leaves enough for the next tick of cooling. */
    public boolean canSpare(int amount) {
        return energy().getEnergyStored() >= amount + ENERGY_PER_TICK;
    }

    /** What ports offer: FE in only. */
    public IEnergyStorage portEnergy() {
        return energy().view(SideMode.INPUT);
    }

    /** What ports offer: the cells, in and out, as at the controller's own faces. */
    public IItemHandler portItems() {
        return inventory().automation();
    }

    @Override
    protected double temperatureAfter(double temperature, double ambient, double headSeconds, double idleSeconds) {
        return Cryogenics.DILUTION.temperatureAfterDuty(temperature, ambient, headSeconds, idleSeconds);
    }

    @Override
    public boolean takesColdHeads() {
        return false;
    }

    @Override
    protected boolean isShielded(ServerLevel level) {
        return formed;
    }

    public boolean isFormed() {
        return formed;
    }

    public boolean isRunning() {
        return running;
    }

    @Nullable
    public Mismatch mismatch() {
        return mismatch;
    }

    public int status() {
        if (!formed) {
            return STATUS_UNFORMED;
        }
        if (!running) {
            return STATUS_STOPPED;
        }
        return interior().temperature() > Cryogenics.CONDENSING_TEMPERATURE ? STATUS_PRECOOLING : STATUS_DILUTING;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_STATUS -> status();
            case DATA_MISSING_BLOCK -> mismatch == null ? 0 : BuiltInRegistries.BLOCK.getId(mismatch.expected().getBlock()) + 1;
            case DATA_MISSING_X -> mismatch == null ? 0 : mismatch.pos().getX();
            case DATA_MISSING_Y -> mismatch == null ? 0 : mismatch.pos().getY();
            case DATA_MISSING_Z -> mismatch == null ? 0 : mismatch.pos().getZ();
            case DATA_SHARED -> mismatch == null || mismatch.sharedWith() == null ? 0 : 1;
            case DATA_SHARED_X -> mismatch == null || mismatch.sharedWith() == null ? 0 : mismatch.sharedWith().getX();
            case DATA_SHARED_Y -> mismatch == null || mismatch.sharedWith() == null ? 0 : mismatch.sharedWith().getY();
            case DATA_SHARED_Z -> mismatch == null || mismatch.sharedWith() == null ? 0 : mismatch.sharedWith().getZ();
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new DilutionRefrigeratorMenu(containerId, playerInventory, this);
    }
}
