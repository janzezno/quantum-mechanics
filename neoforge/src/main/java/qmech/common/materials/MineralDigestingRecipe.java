package qmech.common.materials;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRecipeSerializers;
import qmech.common.registries.QMRecipeTypes;

/**
 * A recipe of the Mineral Digester: a mineral, cracked with heat and acid, gives a result; a gas it releases fills an
 * empty canister into the byproduct. Monazite gives rare-earth oxide, and the helium its thorium made by alpha decay.
 * <p>
 * The canister and the byproduct are optional, for minerals that release nothing worth keeping. A recipe with a
 * canister needs it in the canister slot; one without ignores that slot.
 * <p>
 * JSON:
 * <pre>{@code
 * {
 *   "type": "qmech:mineral_digesting",
 *   "mineral": {"tag": "c:raw_materials/monazite", "count": 4},
 *   "canister": {"item": "qmech:gas_canister"},      // optional
 *   "result": {"id": "qmech:rare_earth_oxide", "count": 2},
 *   "byproduct": {"id": "qmech:helium_canister"},    // optional
 *   "time": 200,            // ticks, default 200
 *   "energy_per_tick": 20   // FE, default 20
 * }
 * }</pre>
 */
public record MineralDigestingRecipe(SizedIngredient mineral, Optional<SizedIngredient> canister, ItemStack result, Optional<ItemStack> byproduct, int time,
        int energyPerTick) implements Recipe<MineralDigestingInput> {

    public static final int DEFAULT_TIME = 200;
    public static final int DEFAULT_ENERGY_PER_TICK = 20;

    private static final double TICKS_PER_SECOND = 20.0;

    public static final MapCodec<MineralDigestingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.FLAT_CODEC.fieldOf("mineral").forGetter(MineralDigestingRecipe::mineral),
            SizedIngredient.FLAT_CODEC.optionalFieldOf("canister").forGetter(MineralDigestingRecipe::canister),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MineralDigestingRecipe::result),
            ItemStack.STRICT_CODEC.optionalFieldOf("byproduct").forGetter(MineralDigestingRecipe::byproduct),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(MineralDigestingRecipe::time),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("energy_per_tick", DEFAULT_ENERGY_PER_TICK).forGetter(MineralDigestingRecipe::energyPerTick)
    ).apply(instance, MineralDigestingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MineralDigestingRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC, MineralDigestingRecipe::mineral,
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs::optional), MineralDigestingRecipe::canister,
            ItemStack.STREAM_CODEC, MineralDigestingRecipe::result,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs::optional), MineralDigestingRecipe::byproduct,
            ByteBufCodecs.VAR_INT, MineralDigestingRecipe::time,
            ByteBufCodecs.VAR_INT, MineralDigestingRecipe::energyPerTick,
            MineralDigestingRecipe::new);

    @Override
    public boolean matches(MineralDigestingInput input, Level level) {
        return covers(mineral, input.mineral()) && canister.map(ingredient -> covers(ingredient, input.canister())).orElse(true);
    }

    private static boolean covers(SizedIngredient ingredient, ItemStack stack) {
        return ingredient.ingredient().test(stack) && stack.getCount() >= ingredient.count();
    }

    public int canisterCount() {
        return canister.map(SizedIngredient::count).orElse(0);
    }

    /**
     * The time and energy one craft takes, as the guide and JEI show it: "10 s, 4000 FE".
     */
    public Component cost() {
        return QMLang.RECIPE_COST.translate(Units.number(time / TICKS_PER_SECOND), Units.number((double) time * energyPerTick));
    }

    @Override
    public ItemStack assemble(MineralDigestingInput input, HolderLookup.Provider registries) {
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
        list.add(mineral.ingredient());
        canister.ifPresent(ingredient -> list.add(ingredient.ingredient()));
        return list;
    }

    /**
     * Keeps these recipes out of the vanilla recipe book, which has no category for them.
     */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(QMBlocks.MINERAL_DIGESTER.get());
    }

    @Override
    public RecipeSerializer<MineralDigestingRecipe> getSerializer() {
        return QMRecipeSerializers.MINERAL_DIGESTING.get();
    }

    @Override
    public RecipeType<MineralDigestingRecipe> getType() {
        return QMRecipeTypes.MINERAL_DIGESTING.get();
    }

    public static final class Serializer implements RecipeSerializer<MineralDigestingRecipe> {

        @Override
        public MapCodec<MineralDigestingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MineralDigestingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
