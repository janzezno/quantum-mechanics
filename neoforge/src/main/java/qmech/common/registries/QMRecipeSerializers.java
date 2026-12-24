package qmech.common.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.materials.MineralDigestingRecipe;

public final class QMRecipeSerializers {

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, QuantumMechanics.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, LaboratoryRecipe.Serializer> LABORATORY = RECIPE_SERIALIZERS.register("laboratory",
            LaboratoryRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, MineralDigestingRecipe.Serializer> MINERAL_DIGESTING = RECIPE_SERIALIZERS.register(
            "mineral_digesting", MineralDigestingRecipe.Serializer::new);

    private QMRecipeSerializers() {
    }
}
