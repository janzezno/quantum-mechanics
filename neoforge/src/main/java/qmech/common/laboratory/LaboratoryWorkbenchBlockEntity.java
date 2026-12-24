package qmech.common.laboratory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMRecipeTypes;
import qmech.common.research.Research;

/**
 * Crafts {@link LaboratoryRecipe}s from nine input slots into one output slot. A recipe that names a research runs only
 * once the owner has completed it or gates are off; automation may supply any partial mix, but the delivery that would
 * complete a locked recipe stays outside. Without power or room for the result the craft pauses and keeps its progress;
 * changing recipes starts over.
 */
public class LaboratoryWorkbenchBlockEntity extends MachineBlockEntity {

    public static final int CAPACITY = 20_000;
    public static final int MAX_RECEIVE = 200;

    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOT = INPUT_SLOTS;
    public static final List<MachineInventory.SlotSpec> SLOTS = createSlots();

    public static final int DATA_PROGRESS = BASE_DATA_COUNT;
    public static final int DATA_TIME = BASE_DATA_COUNT + 1;
    /** The research the current recipe waits for, as its id in the synced research registry plus one; 0 for none. */
    public static final int DATA_MISSING_RESEARCH = BASE_DATA_COUNT + 2;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 3;

    private static final String TAG_PROGRESS = "progress";
    private static final String TAG_PROGRESS_RECIPE = "progress_recipe";

    private int progress;
    /** The recipe {@link #progress} belongs to. Saved, so a reload keeps the progress of the same recipe. */
    @Nullable
    private ResourceLocation progressRecipe;
    @Nullable
    private RecipeHolder<LaboratoryRecipe> recipe;
    /** Set when the inputs change; the recipe is looked up again on the next tick, not on every tick. */
    private boolean recipeDirty = true;
    @Nullable
    private ResourceLocation missingResearch;

    public LaboratoryWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.LABORATORY_WORKBENCH.get(), pos, state, CAPACITY, MAX_RECEIVE, 0, SLOTS);
    }

    private static List<MachineInventory.SlotSpec> createSlots() {
        List<MachineInventory.SlotSpec> slots = new ArrayList<>();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            slots.add(MachineInventory.SlotSpec.input());
        }
        slots.add(MachineInventory.SlotSpec.output());
        return List.copyOf(slots);
    }

    @Override
    protected boolean acceptsDelivery(int slot, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel) || !Research.gated()) {
            return true;
        }
        // Simulate on the underlying inventory, so a merge counts only what fits. Neither this preview nor
        // a pipe's own simulation may change the live stacks, the cached recipe or the current craft.
        ItemStack remainder = inventory().insertItem(slot, stack, true);
        int added = stack.getCount() - remainder.getCount();
        if (added == 0) {
            return false;
        }
        LaboratoryRecipeInput preview = input();
        preview.items().set(slot, stack.copyWithCount(preview.getItem(slot).getCount() + added));
        RecipeHolder<LaboratoryRecipe> match = match(serverLevel, preview);
        return match == null || missingResearch(serverLevel, match.value()) == null;
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        if (recipeDirty) {
            findRecipe(level);
        }
        LaboratoryRecipe current = recipe != null ? recipe.value() : null;
        // Checked before redstone control, so the menu names the missing research even while the workbench is off.
        missingResearch = current != null ? missingResearch(level, current) : null;
        if (current == null || missingResearch != null || !mayWork) {
            return false;
        }
        if (!inventory().insertOutput(OUTPUT_SLOT, current.result(), true).isEmpty()) {
            return false;
        }
        if (energy().getEnergyStored() < current.energyPerTick()) {
            return false;
        }
        energy().consume(current.energyPerTick());
        progress++;
        if (progress >= current.time()) {
            craft(level, current);
            progress = 0;
        }
        return true;
    }

    @Nullable
    private static RecipeHolder<LaboratoryRecipe> match(ServerLevel level, LaboratoryRecipeInput input) {
        return level.getRecipeManager().getRecipeFor(QMRecipeTypes.LABORATORY.get(), input, level).orElse(null);
    }

    private void findRecipe(ServerLevel level) {
        recipeDirty = false;
        recipe = match(level, input());
        ResourceLocation id = recipe != null ? recipe.id() : null;
        if (!Objects.equals(id, progressRecipe)) {
            progress = 0;
            progressRecipe = id;
            setChanged();
        }
    }

    @Nullable
    private ResourceLocation missingResearch(ServerLevel level, LaboratoryRecipe recipe) {
        return recipe.research().filter(research -> !Research.isUnlocked(level, owner(), research)).orElse(null);
    }

    private void craft(ServerLevel level, LaboratoryRecipe current) {
        LaboratoryRecipeInput input = input();
        int[] take = current.consumption(input);
        if (take == null) {
            // The inputs changed this tick in a way the dirty flag hasn't caught up with; look again next tick.
            recipeDirty = true;
            return;
        }
        ItemStack result = current.assemble(input, level.registryAccess());
        for (int slot = 0; slot < take.length; slot++) {
            if (take[slot] > 0) {
                inventory().extractItem(slot, take[slot], false);
            }
        }
        inventory().insertOutput(OUTPUT_SLOT, result, false);
    }

    private LaboratoryRecipeInput input() {
        List<ItemStack> items = new ArrayList<>(INPUT_SLOTS);
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            items.add(inventory().getStackInSlot(slot));
        }
        return new LaboratoryRecipeInput(items);
    }

    @Override
    protected void onInventoryChanged(int slot) {
        super.onInventoryChanged(slot);
        if (slot < INPUT_SLOTS) {
            recipeDirty = true;
        }
    }

    public int progress() {
        return progress;
    }

    /** As of the last tick. */
    @Nullable
    public RecipeHolder<LaboratoryRecipe> recipe() {
        return recipe;
    }

    /** Null when none is missing; as of the last tick. */
    @Nullable
    public ResourceLocation missingResearch() {
        return missingResearch;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_TIME -> recipe != null ? recipe.value().time() : 0;
            case DATA_MISSING_RESEARCH -> level != null ? Research.menuValue(level.registryAccess(), missingResearch) : 0;
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new LaboratoryWorkbenchMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_PROGRESS, progress);
        if (progressRecipe != null) {
            tag.putString(TAG_PROGRESS_RECIPE, progressRecipe.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_PROGRESS)) {
            progress = tag.getInt(TAG_PROGRESS);
            progressRecipe = tag.contains(TAG_PROGRESS_RECIPE) ? ResourceLocation.tryParse(tag.getString(TAG_PROGRESS_RECIPE)) : null;
        }
        recipeDirty = true;
    }
}
