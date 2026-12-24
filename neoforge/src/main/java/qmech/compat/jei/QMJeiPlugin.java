package qmech.compat.jei;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import qmech.QuantumMechanics;
import qmech.client.screen.LaboratoryWorkbenchScreen;
import qmech.client.screen.MachineScreen;
import qmech.client.screen.MineralDigesterScreen;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchMenu;
import qmech.common.machine.MachineMenu;
import qmech.common.materials.MineralDigesterMenu;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMMenuTypes;
import qmech.common.registries.QMRecipeTypes;

/** The only way into {@code qmech.compat.jei}, so nothing else in the mod touches JEI's classes. */
@JeiPlugin
public class QMJeiPlugin implements IModPlugin {

    public static final RecipeType<RecipeHolder<LaboratoryRecipe>> LABORATORY = RecipeType.createRecipeHolderType(QuantumMechanics.rl("laboratory"));
    public static final RecipeType<RecipeHolder<MineralDigestingRecipe>> MINERAL_DIGESTING = RecipeType.createRecipeHolderType(
            QuantumMechanics.rl("mineral_digesting"));

    @Override
    public ResourceLocation getPluginUid() {
        return QuantumMechanics.rl("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new LaboratoryRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new MineralDigestingRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        registration.addRecipes(LABORATORY, sorted(level.getRecipeManager().getAllRecipesFor(QMRecipeTypes.LABORATORY.get())));
        registration.addRecipes(MINERAL_DIGESTING, sorted(level.getRecipeManager().getAllRecipesFor(QMRecipeTypes.MINERAL_DIGESTING.get())));
    }

    private static <R extends Recipe<?>> List<RecipeHolder<R>> sorted(List<RecipeHolder<R>> recipes) {
        return recipes.stream().sorted(Comparator.comparing(RecipeHolder::id)).toList();
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(QMBlocks.LABORATORY_WORKBENCH.get(), LABORATORY);
        registration.addRecipeCatalyst(QMBlocks.MINERAL_DIGESTER.get(), MINERAL_DIGESTING);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // JEI matches handlers with isInstance, so this one covers every machine screen.
        registration.addGuiContainerHandler(machineScreens(), new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(MachineScreen<?> screen) {
                return screen.extraAreas();
            }
        });
        registration.addGuiContainerHandler(LaboratoryWorkbenchScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(LaboratoryWorkbenchScreen screen, double guiMouseX, double guiMouseY) {
                return List.of(new ArrowArea(new Rect2i(LaboratoryWorkbenchScreen.ARROW_X, LaboratoryWorkbenchScreen.ARROW_Y,
                        LaboratoryWorkbenchScreen.ARROW_WIDTH, LaboratoryWorkbenchScreen.ARROW_HEIGHT), LABORATORY));
            }
        });
        registration.addGuiContainerHandler(MineralDigesterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(MineralDigesterScreen screen, double guiMouseX, double guiMouseY) {
                return List.of(new ArrowArea(new Rect2i(MineralDigesterScreen.ARROW_X, MineralDigesterScreen.ARROW_Y,
                        MineralDigesterScreen.ARROW_WIDTH, MineralDigesterScreen.ARROW_HEIGHT), MINERAL_DIGESTING));
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static Class<MachineScreen<?>> machineScreens() {
        return (Class<MachineScreen<?>>) (Class<?>) MachineScreen.class;
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(LaboratoryWorkbenchMenu.class, QMMenuTypes.LABORATORY_WORKBENCH.get(), LABORATORY,
                LaboratoryWorkbenchMenu.FIRST_INPUT_SLOT, LaboratoryWorkbenchBlockEntity.INPUT_SLOTS,
                LaboratoryWorkbenchMenu.FIRST_PLAYER_SLOT, MachineMenu.PLAYER_SLOTS);
        registration.addRecipeTransferHandler(MineralDigesterMenu.class, QMMenuTypes.MINERAL_DIGESTER.get(), MINERAL_DIGESTING,
                MineralDigesterMenu.FIRST_INPUT_SLOT, MineralDigesterMenu.INPUT_SLOTS, MineralDigesterMenu.FIRST_PLAYER_SLOT, MachineMenu.PLAYER_SLOTS);
    }

    /** JEI's own "Show Recipes" tooltip stays off: the arrow already has one, and the two would overlap. */
    private record ArrowArea(Rect2i area, RecipeType<?> type) implements IGuiClickableArea {

        @Override
        public Rect2i getArea() {
            return area;
        }

        @Override
        public boolean isTooltipEnabled() {
            return false;
        }

        @Override
        public void onClick(IFocusFactory focusFactory, IRecipesGui recipesGui) {
            recipesGui.showTypes(List.of(type));
        }
    }
}
