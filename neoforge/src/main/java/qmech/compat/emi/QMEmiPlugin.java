package qmech.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import qmech.QuantumMechanics;
import qmech.client.screen.MachineScreen;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchMenu;
import qmech.common.machine.MachineMenu;
import qmech.common.materials.MineralDigesterMenu;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMMenuTypes;
import qmech.common.registries.QMRecipeTypes;

/**
 * The categories have the ids of {@code QMJeiPlugin}'s recipe types, so with JEI installed as well EMI skips the JEI
 * ones and the recipes show once. The only way into {@code qmech.compat.emi}, so nothing else touches EMI's classes.
 */
@EmiEntrypoint
public class QMEmiPlugin implements EmiPlugin {

    public static final EmiRecipeCategory LABORATORY = category("laboratory", QMBlocks.LABORATORY_WORKBENCH.get());
    public static final EmiRecipeCategory MINERAL_DIGESTING = category("mineral_digesting", QMBlocks.MINERAL_DIGESTER.get());

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(LABORATORY);
        registry.addCategory(MINERAL_DIGESTING);
        registry.addWorkstation(LABORATORY, EmiStack.of(QMBlocks.LABORATORY_WORKBENCH.get()));
        registry.addWorkstation(MINERAL_DIGESTING, EmiStack.of(QMBlocks.MINERAL_DIGESTER.get()));

        RecipeManager recipes = registry.getRecipeManager();
        sorted(recipes, QMRecipeTypes.LABORATORY.get()).forEach(holder -> registry.addRecipe(new LaboratoryEmiRecipe(holder)));
        sorted(recipes, QMRecipeTypes.MINERAL_DIGESTING.get()).forEach(holder -> registry.addRecipe(new MineralDigestingEmiRecipe(holder)));

        // EMI looks exclusion areas up by the screen's exact class, so one generic area covers every machine screen.
        registry.addGenericExclusionArea((screen, consumer) -> {
            if (screen instanceof MachineScreen<?> machineScreen) {
                machineScreen.extraAreas().forEach(area -> consumer.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight())));
            }
        });

        registry.addRecipeHandler(QMMenuTypes.LABORATORY_WORKBENCH.get(), new SlotRangeHandler<>(LABORATORY,
                LaboratoryWorkbenchMenu.FIRST_INPUT_SLOT, LaboratoryWorkbenchBlockEntity.INPUT_SLOTS, LaboratoryWorkbenchMenu.FIRST_PLAYER_SLOT));
        registry.addRecipeHandler(QMMenuTypes.MINERAL_DIGESTER.get(), new SlotRangeHandler<>(MINERAL_DIGESTING,
                MineralDigesterMenu.FIRST_INPUT_SLOT, MineralDigesterMenu.INPUT_SLOTS, MineralDigesterMenu.FIRST_PLAYER_SLOT));
    }

    private static EmiRecipeCategory category(String path, Block machine) {
        return new EmiRecipeCategory(QuantumMechanics.rl(path), EmiStack.of(machine)) {
            @Override
            public Component getName() {
                return machine.getName();
            }
        };
    }

    private static <I extends RecipeInput, R extends Recipe<I>> List<RecipeHolder<R>> sorted(RecipeManager recipes, RecipeType<R> type) {
        return recipes.getAllRecipesFor(type).stream().sorted(Comparator.comparing(RecipeHolder::id)).toList();
    }

    static EmiIngredient ingredient(SizedIngredient sized) {
        return EmiIngredient.of(sized.ingredient(), sized.count());
    }

    private record SlotRangeHandler<T extends AbstractContainerMenu>(EmiRecipeCategory category, int firstInput, int inputs, int firstPlayerSlot)
            implements StandardRecipeHandler<T> {

        @Override
        public List<Slot> getInputSources(T menu) {
            return slots(menu, firstPlayerSlot, MachineMenu.PLAYER_SLOTS);
        }

        @Override
        public List<Slot> getCraftingSlots(T menu) {
            return slots(menu, firstInput, inputs);
        }

        @Override
        public boolean supportsRecipe(EmiRecipe recipe) {
            return recipe.getCategory() == category;
        }

        private static List<Slot> slots(AbstractContainerMenu menu, int first, int count) {
            return List.copyOf(menu.slots.subList(first, first + count));
        }
    }
}
