package qmech.common.machine;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMSoundEvents;
import qmech.common.simulation.LevelSimulations;

/**
 * The base of every machine: an FE buffer, item slots, redstone control, an owner, and the server tick that ties them
 * together. {@link #tickMachine} does the work; the base keeps {@link MachineBlock#ACTIVE} in step with it.
 * <p>
 * Each face exposes energy and items as its {@link SideConfig} says, relative to {@link MachineBlock#FACING}. The
 * configuration reaches clients only through the open menu, and the update packet carries only
 * {@link #writeClientData}, never the inventory.
 * <p>
 * Simulation jobs are cancelled when the block entity is removed, chunk unloads included. An experiment keeps its state
 * in saved data and submits again after loading.
 */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider {

    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_REDSTONE = 2;
    public static final int DATA_SIDE_CONFIG = 3;
    public static final int DATA_SIDE_ABILITIES = 4;
    public static final int BASE_DATA_COUNT = 5;

    /** Each ejection moves up to a stack per slot, so ejecting never holds up a machine that makes one item per tick. */
    public static final int EJECT_INTERVAL = 10;

    /** A machine short of power works every other tick; without this its block state and light would flicker. */
    private static final int ACTIVE_COOLDOWN_TICKS = 20;

    public static final int HUM_CHECK_INTERVAL = 10;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_INVENTORY = "inventory";
    private static final String TAG_REDSTONE = "redstone_control";
    private static final String TAG_OWNER = "owner";
    private static final String TAG_SIDE_CONFIG = "side_config";
    private static final Direction[] DIRECTIONS = Direction.values();

    private final MachineEnergyStorage energy;
    private final MachineInventory inventory;
    private final SideConfig sideConfig;
    private final ContainerData menuData = new MenuData();
    private RedstoneControl redstoneControl = RedstoneControl.IGNORED;
    private boolean powered;
    private boolean redstoneDirty = true;
    private boolean energyDirty;
    private int activeCooldown;
    private int ejectCooldown;
    @Nullable
    private BlockCapabilityCache<IItemHandler, Direction>[] ejectTargets;
    @Nullable
    private UUID owner;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int energyCapacity, int maxReceive, int maxExtract,
            List<MachineInventory.SlotSpec> slots) {
        super(type, pos, state);
        // Energy changes many times per tick; the chunk is marked dirty once, at the end of the tick.
        this.energy = new MachineEnergyStorage(energyCapacity, maxReceive, maxExtract, () -> energyDirty = true);
        this.inventory = new MachineInventory(slots, this::onInventoryChanged, this::beforeItemRemoved, this::acceptsDelivery);
        this.sideConfig = new SideConfig(!slots.isEmpty(), MachineInventory.hasSecondOutput(slots), maxReceive > 0, maxExtract > 0, this::onSideConfigChanged);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        machine.tickServer((ServerLevel) level, pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
        if (Math.floorMod(level.getGameTime() + pos.hashCode(), HUM_CHECK_INTERVAL) != 0
                || !state.hasProperty(MachineBlock.ACTIVE) || !state.getValue(MachineBlock.ACTIVE)) {
            return;
        }
        SoundEvent sound = machine.runningSound();
        if (sound != null) {
            NeoForge.EVENT_BUS.post(new MachineRunningEvent(machine, sound));
        }
    }

    @Nullable
    public SoundEvent runningSound() {
        return QMSoundEvents.MACHINE_HUM.get();
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        if (redstoneDirty) {
            powered = level.hasNeighborSignal(pos);
            redstoneDirty = false;
        }
        boolean worked = tickMachine(level, pos, state, redstoneControl.allowsWork(powered));
        updateActiveState(level, pos, state, worked);
        if (sideConfig.eject() && --ejectCooldown <= 0) {
            ejectCooldown = EJECT_INTERVAL;
            ejectItems(level, pos);
        }
        if (energyDirty) {
            energyDirty = false;
            setChanged();
        }
    }

    /**
     * @param mayWork false while redstone control forbids work
     * @return whether the machine worked this tick
     */
    protected abstract boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork);

    private void updateActiveState(ServerLevel level, BlockPos pos, BlockState state, boolean worked) {
        if (worked) {
            activeCooldown = ACTIVE_COOLDOWN_TICKS;
        } else if (activeCooldown > 0) {
            activeCooldown--;
        }
        boolean active = activeCooldown > 0;
        if (state.hasProperty(MachineBlock.ACTIVE) && state.getValue(MachineBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(MachineBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    /** Faces set to In+Out receive results too, so a pattern provider can supply and collect on one face. */
    private void ejectItems(ServerLevel level, BlockPos pos) {
        if (ejectTargets == null) {
            ejectTargets = createNeighbourCaches(level, pos);
        }
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.extractable(slot) || inventory.getStackInSlot(slot).isEmpty()) {
                continue;
            }
            int budget = inventory.getStackInSlot(slot).getMaxStackSize();
            for (Direction direction : DIRECTIONS) {
                if (budget <= 0 || inventory.getStackInSlot(slot).isEmpty()) {
                    break;
                }
                SideMode mode = sideMode(SideConfig.Type.ITEMS, direction);
                if (!mode.allowsOutput() || (mode.outputNumber() != 0 && mode.outputNumber() != inventory.outputNumber(slot))) {
                    continue;
                }
                IItemHandler target = ejectTargets[direction.ordinal()].getCapability();
                if (target != null) {
                    budget -= ejectSlot(slot, budget, target);
                }
            }
        }
    }

    private int ejectSlot(int slot, int amount, IItemHandler target) {
        ItemStack offered = inventory.extractItem(slot, amount, true);
        int accepted = offered.getCount() - ItemHandlerHelper.insertItem(target, offered, true).getCount();
        if (accepted <= 0) {
            return 0;
        }
        ItemStack moved = inventory.extractItem(slot, accepted, false);
        ItemStack rest = ItemHandlerHelper.insertItem(target, moved, false);
        if (!rest.isEmpty()) {
            // The target took less than it promised: put the rest back where it came from.
            ItemStack current = inventory.getStackInSlot(slot);
            inventory.setStackInSlot(slot, current.isEmpty() ? rest : current.copyWithCount(current.getCount() + rest.getCount()));
        }
        return moved.getCount() - rest.getCount();
    }

    @SuppressWarnings("unchecked")
    private static BlockCapabilityCache<IItemHandler, Direction>[] createNeighbourCaches(ServerLevel level, BlockPos pos) {
        BlockCapabilityCache<IItemHandler, Direction>[] caches = new BlockCapabilityCache[DIRECTIONS.length];
        for (Direction direction : DIRECTIONS) {
            caches[direction.ordinal()] = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos.relative(direction), direction.getOpposite());
        }
        return caches;
    }

    /** Extra check for pipes and hoppers only. Players may still put items into any input that accepts them. */
    protected boolean acceptsDelivery(int slot, ItemStack stack) {
        return true;
    }

    protected void onInventoryChanged(int slot) {
        setChanged();
    }

    /** Runs while the item is still in the slot, on every way out {@link MachineInventory} covers. */
    protected void beforeItemRemoved(int slot) {
    }

    public void neighborChanged() {
        redstoneDirty = true;
    }

    public MachineEnergyStorage energy() {
        return energy;
    }

    public MachineInventory inventory() {
        return inventory;
    }

    public RedstoneControl redstoneControl() {
        return redstoneControl;
    }

    public void setRedstoneControl(RedstoneControl redstoneControl) {
        if (this.redstoneControl != redstoneControl) {
            this.redstoneControl = redstoneControl;
            setChanged();
            syncToClients();
        }
    }

    /** Null if no player placed it. Research gates check this player's research. */
    @Nullable
    public UUID owner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    /** Its setters save the machine, invalidate its capabilities and update clients. */
    public SideConfig sideConfig() {
        return sideConfig;
    }

    public SideMode sideMode(SideConfig.Type type, Direction side) {
        return sideConfig.mode(type, RelativeSide.of(facing(), side));
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(MachineBlock.FACING) ? state.getValue(MachineBlock.FACING) : Direction.NORTH;
    }

    private void onSideConfigChanged() {
        setChanged();
        invalidateSides();
        syncToClients();
        if (level != null && !level.isClientSide) {
            // Cables beside the machine connect only to faces that offer FE; the update makes them look again.
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    private void invalidateSides() {
        if (level != null) {
            level.invalidateCapabilities(worldPosition);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        Direction before = facing();
        super.setBlockState(state);
        if (facing() != before) {
            invalidateSides();
        }
    }

    /** The whole buffer for a null side; null for a face set to {@link SideMode#NONE}. */
    @Nullable
    public IEnergyStorage energyCapability(@Nullable Direction side) {
        return side == null ? energy : energy.view(sideMode(SideConfig.Type.ENERGY, side));
    }

    /** The full automation view for a null side; null for a face set to {@link SideMode#NONE}. */
    @Nullable
    public IItemHandler itemCapability(@Nullable Direction side) {
        return side == null ? inventory.automation() : inventory.automation(sideMode(SideConfig.Type.ITEMS, side));
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            inventory.prepareRemoval(slot);
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    /** {@code onResult} runs on the server thread, and never after the machine is removed. */
    protected <R> void submitSimulation(Supplier<R> work, Consumer<R> onResult) {
        if (level instanceof ServerLevel serverLevel) {
            LevelSimulations.submit(serverLevel, worldPosition, work, onResult);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel serverLevel) {
            LevelSimulations.cancel(serverLevel, worldPosition);
        }
    }

    public ContainerData menuData() {
        return menuData;
    }

    /** Subclasses number their values from {@link #BASE_DATA_COUNT} and delegate the rest here. */
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_ENERGY -> energy.getEnergyStored();
            case DATA_CAPACITY -> energy.getMaxEnergyStored();
            case DATA_REDSTONE -> redstoneControl.ordinal();
            case DATA_SIDE_CONFIG -> sideConfig.pack();
            case DATA_SIDE_ABILITIES -> sideConfig.abilities();
            default -> 0;
        };
    }

    protected int menuValueCount() {
        return BASE_DATA_COUNT;
    }

    private final class MenuData implements ContainerData {

        @Override
        public int get(int index) {
            return menuValue(index);
        }

        @Override
        public void set(int index, int value) {
            // Server side: the values are read from the machine, never written by the menu.
        }

        @Override
        public int getCount() {
            return menuValueCount();
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_ENERGY, energy.serializeNBT(registries));
        tag.put(TAG_INVENTORY, inventory.serializeNBT(registries));
        tag.putString(TAG_REDSTONE, redstoneControl.serializedName());
        tag.put(TAG_SIDE_CONFIG, sideConfig.save());
        if (owner != null) {
            tag.putUUID(TAG_OWNER, owner);
        }
    }

    /** Also reads the client's smaller update tag, so every key is optional. */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_ENERGY)) {
            energy.deserializeNBT(registries, tag.get(TAG_ENERGY));
        }
        if (tag.contains(TAG_INVENTORY)) {
            inventory.deserializeNBT(registries, tag.getCompound(TAG_INVENTORY));
        }
        if (tag.contains(TAG_REDSTONE)) {
            redstoneControl = RedstoneControl.bySerializedName(tag.getString(TAG_REDSTONE));
        }
        if (tag.hasUUID(TAG_OWNER)) {
            owner = tag.getUUID(TAG_OWNER);
        }
        if (tag.contains(TAG_SIDE_CONFIG)) {
            sideConfig.load(tag.getCompound(TAG_SIDE_CONFIG));
            invalidateSides();
        }
    }

    protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString(TAG_REDSTONE, redstoneControl.serializedName());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeClientData(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    protected void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
