package qmech.common.materials;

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
import qmech.common.QMTags;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMRecipeTypes;

/**
 * Cracks minerals with {@link MineralDigestingRecipe}s. The canister slot takes only {@link QMTags.Items#GAS_CANISTERS}
 * and the mineral slot everything else, so a pipe offering both sorts them. A craft waits, keeping its progress, until
 * both outputs have room and there is power; another recipe starts over.
 */
public class MineralDigesterBlockEntity extends MachineBlockEntity {

    public static final int CAPACITY = 20_000;
    public static final int MAX_RECEIVE = 200;

    public static final int MINERAL_SLOT = 0;
    public static final int CANISTER_SLOT = 1;
    public static final int RESULT_SLOT = 2;
    public static final int BYPRODUCT_SLOT = 3;
    public static final List<MachineInventory.SlotSpec> SLOTS = List.of(
            MachineInventory.SlotSpec.input(stack -> !isCanister(stack)),
            MachineInventory.SlotSpec.input(MineralDigesterBlockEntity::isCanister),
            MachineInventory.SlotSpec.output(),
            MachineInventory.SlotSpec.secondOutput());

    public static final int DATA_PROGRESS = BASE_DATA_COUNT;
    public static final int DATA_TIME = BASE_DATA_COUNT + 1;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 2;

    private static final String TAG_PROGRESS = "progress";
    private static final String TAG_PROGRESS_RECIPE = "progress_recipe";

    private int progress;
    /** The recipe {@link #progress} belongs to. Saved, so a reload keeps the progress of the same recipe. */
    @Nullable
    private ResourceLocation progressRecipe;
    @Nullable
    private RecipeHolder<MineralDigestingRecipe> recipe;
    /** Set when the inputs change; the recipe is looked up again on the next tick, not on every tick. */
    private boolean recipeDirty = true;

    public MineralDigesterBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.MINERAL_DIGESTER.get(), pos, state, CAPACITY, MAX_RECEIVE, 0, SLOTS);
    }

    private static boolean isCanister(ItemStack stack) {
        return stack.is(QMTags.Items.GAS_CANISTERS);
    }

    @Override
    protected boolean tickMachine(ServerLevel level, BlockPos pos, BlockState state, boolean mayWork) {
        if (recipeDirty) {
            findRecipe(level);
        }
        MineralDigestingRecipe current = recipe != null ? recipe.value() : null;
        if (current == null || !mayWork || !outputsFit(current)) {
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

    private boolean outputsFit(MineralDigestingRecipe current) {
        return inventory().insertOutput(RESULT_SLOT, current.result(), true).isEmpty()
                && current.byproduct().map(byproduct -> inventory().insertOutput(BYPRODUCT_SLOT, byproduct, true).isEmpty()).orElse(true);
    }

    private void findRecipe(ServerLevel level) {
        recipeDirty = false;
        MineralDigestingInput input = input();
        recipe = input.mineral().isEmpty() ? null : level.getRecipeManager().getRecipeFor(QMRecipeTypes.MINERAL_DIGESTING.get(), input, level).orElse(null);
        ResourceLocation id = recipe != null ? recipe.id() : null;
        if (!Objects.equals(id, progressRecipe)) {
            progress = 0;
            progressRecipe = id;
            setChanged();
        }
    }

    private void craft(ServerLevel level, MineralDigestingRecipe current) {
        MineralDigestingInput input = input();
        if (!current.matches(input, level)) {
            // The inputs changed this tick in a way the dirty flag hasn't caught up with; look again next tick.
            recipeDirty = true;
            return;
        }
        ItemStack result = current.assemble(input, level.registryAccess());
        inventory().extractItem(MINERAL_SLOT, current.mineral().count(), false);
        if (current.canisterCount() > 0) {
            inventory().extractItem(CANISTER_SLOT, current.canisterCount(), false);
        }
        inventory().insertOutput(RESULT_SLOT, result, false);
        current.byproduct().ifPresent(byproduct -> inventory().insertOutput(BYPRODUCT_SLOT, byproduct.copy(), false));
    }

    private MineralDigestingInput input() {
        return new MineralDigestingInput(inventory().getStackInSlot(MINERAL_SLOT), inventory().getStackInSlot(CANISTER_SLOT));
    }

    @Override
    protected void onInventoryChanged(int slot) {
        super.onInventoryChanged(slot);
        if (slot == MINERAL_SLOT || slot == CANISTER_SLOT) {
            recipeDirty = true;
        }
    }

    public int progress() {
        return progress;
    }

    /** As of the last tick. */
    @Nullable
    public RecipeHolder<MineralDigestingRecipe> recipe() {
        return recipe;
    }

    @Override
    protected int menuValue(int index) {
        return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_TIME -> recipe != null ? recipe.value().time() : 0;
            default -> super.menuValue(index);
        };
    }

    @Override
    protected int menuValueCount() {
        return DATA_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MineralDigesterMenu(containerId, playerInventory, this);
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
