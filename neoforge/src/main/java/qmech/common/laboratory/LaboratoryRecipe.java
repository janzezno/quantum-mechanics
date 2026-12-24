package qmech.common.laboratory;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRecipeSerializers;
import qmech.common.registries.QMRecipeTypes;

/**
 * A recipe of the Laboratory Workbench: shapeless ingredients with counts, a result, and the time and power it takes.
 * <p>
 * The inputs match when every ingredient finds its count across the input slots and every occupied slot holds
 * something the recipe uses, so a stray item blocks the recipe instead of being ignored. The same ingredient may be
 * spread over several slots, as hoppers fill them.
 * <p>
 * JSON:
 * <pre>{@code
 * {
 *   "type": "qmech:laboratory",
 *   "ingredients": [{"tag": "c:sands", "count": 2}, {"tag": "minecraft:coals"}],
 *   "result": {"id": "qmech:silicon"},
 *   "time": 200,            // ticks, default 200
 *   "energy_per_tick": 20,  // FE, default 20
 *   "research": "qmech:..." // optional; the workbench's owner must have completed it
 * }
 * }</pre>
 */
public record LaboratoryRecipe(List<SizedIngredient> ingredients, ItemStack result, int time, int energyPerTick, Optional<ResourceLocation> research)
        implements Recipe<LaboratoryRecipeInput> {

    public static final int DEFAULT_TIME = 200;
    public static final int DEFAULT_ENERGY_PER_TICK = 20;

    private static final double TICKS_PER_SECOND = 20.0;

    public static final MapCodec<LaboratoryRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.FLAT_CODEC.listOf(1, LaboratoryWorkbenchBlockEntity.INPUT_SLOTS).fieldOf("ingredients").forGetter(LaboratoryRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(LaboratoryRecipe::result),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(LaboratoryRecipe::time),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("energy_per_tick", DEFAULT_ENERGY_PER_TICK).forGetter(LaboratoryRecipe::energyPerTick),
            ResourceLocation.CODEC.optionalFieldOf("research").forGetter(LaboratoryRecipe::research)
    ).apply(instance, LaboratoryRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, LaboratoryRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), LaboratoryRecipe::ingredients,
            ItemStack.STREAM_CODEC, LaboratoryRecipe::result,
            ByteBufCodecs.VAR_INT, LaboratoryRecipe::time,
            ByteBufCodecs.VAR_INT, LaboratoryRecipe::energyPerTick,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional), LaboratoryRecipe::research,
            LaboratoryRecipe::new);

    public LaboratoryRecipe {
        ingredients = List.copyOf(ingredients);
    }

    @Override
    public boolean matches(LaboratoryRecipeInput input, Level level) {
        return consumption(input) != null;
    }

    /**
     * How many items to take from each input slot for one craft, or null if the inputs don't match.
     * <p>
     * Ingredients claim items greedily, in order. Two ingredients that accept the same items can therefore miss a match
     * a smarter assignment would find; recipes avoid overlapping ingredients.
     */
    @Nullable
    public int[] consumption(LaboratoryRecipeInput input) {
        int slots = input.size();
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = input.getItem(slot);
            if (!stack.isEmpty() && ingredients.stream().noneMatch(ingredient -> ingredient.ingredient().test(stack))) {
                return null;
            }
        }
        int[] take = new int[slots];
        for (SizedIngredient ingredient : ingredients) {
            int needed = ingredient.count();
            for (int slot = 0; slot < slots && needed > 0; slot++) {
                ItemStack stack = input.getItem(slot);
                int available = stack.getCount() - take[slot];
                if (available > 0 && ingredient.ingredient().test(stack)) {
                    int taken = Math.min(needed, available);
                    take[slot] += taken;
                    needed -= taken;
                }
            }
            if (needed > 0) {
                return null;
            }
        }
        return take;
    }

    /**
     * The time and energy one craft takes, as the guide and JEI show it: "10 s, 4000 FE".
     */
    public Component cost() {
        return QMLang.RECIPE_COST.translate(Units.number(time / TICKS_PER_SECOND), Units.number((double) time * energyPerTick));
    }

    @Override
    public ItemStack assemble(LaboratoryRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        ingredients.forEach(ingredient -> list.add(ingredient.ingredient()));
        return list;
    }

    /** Out of the vanilla recipe book, which has no category for these and would log a warning for each. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(QMBlocks.LABORATORY_WORKBENCH.get());
    }

    @Override
    public RecipeSerializer<LaboratoryRecipe> getSerializer() {
        return QMRecipeSerializers.LABORATORY.get();
    }

    @Override
    public RecipeType<LaboratoryRecipe> getType() {
        return QMRecipeTypes.LABORATORY.get();
    }

    public static final class Serializer implements RecipeSerializer<LaboratoryRecipe> {

        @Override
        public MapCodec<LaboratoryRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LaboratoryRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
