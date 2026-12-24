package qmech.common.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.materials.MineralDigestingRecipe;

public final class QMRecipeTypes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, QuantumMechanics.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<LaboratoryRecipe>> LABORATORY = RECIPE_TYPES.register("laboratory",
            () -> RecipeType.simple(QuantumMechanics.rl("laboratory")));

    public static final DeferredHolder<RecipeType<?>, RecipeType<MineralDigestingRecipe>> MINERAL_DIGESTING = RECIPE_TYPES.register("mineral_digesting",
            () -> RecipeType.simple(QuantumMechanics.rl("mineral_digesting")));

    private QMRecipeTypes() {
    }
}
