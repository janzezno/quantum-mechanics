package qmech.gametest;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMTags;
import qmech.common.materials.MineralDigestingInput;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRecipeTypes;

/** Dev runs always have Mekanism; a game without it skips these recipes by their {@code neoforge:mod_loaded} condition. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class SharedMaterialsGameTests {

    private static final String MEKANISM = "mekanism";

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void materialsCarryTheSharedTags(GameTestHelper helper) {
        Map<Item, List<TagKey<Item>>> items = Map.of(
                QMItems.NIOBIUM_DUST.get(), List.of(QMTags.Items.DUSTS_NIOBIUM, Tags.Items.DUSTS),
                QMItems.MONAZITE_DUST.get(), List.of(QMTags.Items.DUSTS_MONAZITE, Tags.Items.DUSTS),
                QMItems.NIOBIUM_BLOCK.get(), List.of(QMTags.Items.STORAGE_BLOCKS_NIOBIUM, Tags.Items.STORAGE_BLOCKS),
                QMItems.RAW_NIOBIUM_BLOCK.get(), List.of(QMTags.Items.STORAGE_BLOCKS_RAW_NIOBIUM, Tags.Items.STORAGE_BLOCKS),
                QMItems.RAW_MONAZITE_BLOCK.get(), List.of(QMTags.Items.STORAGE_BLOCKS_RAW_MONAZITE, Tags.Items.STORAGE_BLOCKS),
                QMItems.RAW_NIOBIUM.get(), List.of(QMTags.Items.RAW_MATERIALS_NIOBIUM, Tags.Items.RAW_MATERIALS),
                QMItems.RAW_MONAZITE.get(), List.of(QMTags.Items.RAW_MATERIALS_MONAZITE, Tags.Items.RAW_MATERIALS),
                QMItems.NIOBIUM_INGOT.get(), List.of(QMTags.Items.INGOTS_NIOBIUM, Tags.Items.INGOTS),
                QMItems.NIOBIUM_ORE.get(), List.of(QMTags.Items.ORES_NIOBIUM, Tags.Items.ORES),
                QMItems.MONAZITE_ORE.get(), List.of(QMTags.Items.ORES_MONAZITE, Tags.Items.ORES));
        items.forEach((item, tags) -> tags.forEach(tag -> helper.assertTrue(new ItemStack(item).is(tag), item + " is not in " + tag.location())));

        Map<Block, List<TagKey<Block>>> blocks = Map.of(
                QMBlocks.NIOBIUM_BLOCK.get(), List.of(QMTags.Blocks.STORAGE_BLOCKS_NIOBIUM, Tags.Blocks.STORAGE_BLOCKS, BlockTags.BEACON_BASE_BLOCKS,
                        BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_STONE_TOOL),
                QMBlocks.RAW_NIOBIUM_BLOCK.get(), List.of(QMTags.Blocks.STORAGE_BLOCKS_RAW_NIOBIUM, Tags.Blocks.STORAGE_BLOCKS,
                        BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_STONE_TOOL),
                QMBlocks.RAW_MONAZITE_BLOCK.get(), List.of(QMTags.Blocks.STORAGE_BLOCKS_RAW_MONAZITE, Tags.Blocks.STORAGE_BLOCKS,
                        BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_STONE_TOOL));
        blocks.forEach((block, tags) -> tags.forEach(tag -> helper.assertTrue(block.defaultBlockState().is(tag), block + " is not in " + tag.location())));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void nineOfAMaterialPackIntoItsBlockAndBack(GameTestHelper helper) {
        assertStorageBlock(helper, QMItems.NIOBIUM_INGOT.get(), QMItems.NIOBIUM_BLOCK.get());
        assertStorageBlock(helper, QMItems.RAW_NIOBIUM.get(), QMItems.RAW_NIOBIUM_BLOCK.get());
        assertStorageBlock(helper, QMItems.RAW_MONAZITE.get(), QMItems.RAW_MONAZITE_BLOCK.get());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void niobiumDustSmeltsIntoAnIngot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SingleRecipeInput dust = new SingleRecipeInput(new ItemStack(QMItems.NIOBIUM_DUST.get()));
        Optional<ItemStack> smelted = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, dust, level)
                .map(recipe -> recipe.value().assemble(dust, level.registryAccess()));
        Optional<ItemStack> blasted = level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, dust, level)
                .map(recipe -> recipe.value().assemble(dust, level.registryAccess()));
        for (Optional<ItemStack> result : List.of(smelted, blasted)) {
            helper.assertTrue(result.isPresent() && result.get().is(QMItems.NIOBIUM_INGOT.get()) && result.get().getCount() == 1,
                    "niobium dust smelts into " + smelted + " and blasts into " + blasted);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void monaziteDustDigestsLikeRawMonazite(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MineralDigestingInput dust = new MineralDigestingInput(new ItemStack(QMItems.MONAZITE_DUST.get(), 4), QMItems.GAS_CANISTER.toStack());
        MineralDigestingInput raw = new MineralDigestingInput(new ItemStack(QMItems.RAW_MONAZITE.get(), 4), QMItems.GAS_CANISTER.toStack());
        MineralDigestingRecipe fromDust = level.getRecipeManager().getRecipeFor(QMRecipeTypes.MINERAL_DIGESTING.get(), dust, level).orElseThrow(
                () -> new IllegalStateException("no digester recipe takes four Monazite Dust")).value();
        MineralDigestingRecipe fromRaw = level.getRecipeManager().getRecipeFor(QMRecipeTypes.MINERAL_DIGESTING.get(), raw, level).orElseThrow().value();
        helper.assertTrue(ItemStack.matches(fromDust.result(), fromRaw.result()), "dust gives " + fromDust.result() + ", raw " + fromRaw.result());
        helper.assertTrue(ItemStack.matches(fromDust.byproduct().orElseThrow(), fromRaw.byproduct().orElseThrow()), "dust and raw give different gas");
        helper.assertValueEqual(fromDust.canisterCount(), fromRaw.canisterCount(), "canisters per craft");
        helper.assertFalse(fromDust.matches(new MineralDigestingInput(new ItemStack(QMItems.MONAZITE_DUST.get(), 3), QMItems.GAS_CANISTER.toStack()), level),
                "three dust matched");
        helper.succeed();
    }

    /** Mekanism's recipes answer {@code getResultItem} with their output, so this needs none of its classes. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void mekanismRecipesLoadWithStandardYields(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded(MEKANISM), "dev runs are meant to have Mekanism");
        assertMekanismRecipe(helper, "niobium_dust_from_ore", "enriching", QMItems.NIOBIUM_DUST.get(), 2);
        assertMekanismRecipe(helper, "niobium_dust_from_raw_niobium", "enriching", QMItems.NIOBIUM_DUST.get(), 4);
        assertMekanismRecipe(helper, "niobium_dust_from_raw_niobium_block", "enriching", QMItems.NIOBIUM_DUST.get(), 12);
        assertMekanismRecipe(helper, "niobium_dust_from_ingot", "crushing", QMItems.NIOBIUM_DUST.get(), 1);
        assertMekanismRecipe(helper, "monazite_dust_from_ore", "enriching", QMItems.MONAZITE_DUST.get(), 2);
        assertMekanismRecipe(helper, "monazite_dust_from_raw_monazite", "enriching", QMItems.MONAZITE_DUST.get(), 4);
        assertMekanismRecipe(helper, "monazite_dust_from_raw_monazite_block", "enriching", QMItems.MONAZITE_DUST.get(), 12);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 400)
    public static void anEnrichmentChamberTurnsThreeRawNiobiumIntoFourDust(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded(MEKANISM), "dev runs are meant to have Mekanism");
        Block chamber = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MEKANISM, "enrichment_chamber"));
        helper.assertTrue(chamber != Blocks.AIR, "Mekanism has no enrichment_chamber block");
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, chamber);
        BlockPos at = helper.absolutePos(pos);
        ServerLevel level = helper.getLevel();
        // Mekanism keeps a machine's default side configuration on its item and applies it when a player places one; a
        // block set directly has every side off.
        BlockEntity machine = level.getBlockEntity(at);
        helper.assertTrue(machine != null, "the Enrichment Chamber has no block entity");
        machine.applyComponentsFromItemStack(new ItemStack(chamber));
        machine.setChanged();
        level.invalidateCapabilities(at);

        ItemStack[] rest = {new ItemStack(QMItems.RAW_NIOBIUM.get(), 3)};
        helper.onEachTick(() -> {
            for (Direction side : Direction.values()) {
                @Nullable IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, at, side);
                for (int slot = 0; items != null && slot < items.getSlots() && !rest[0].isEmpty(); slot++) {
                    rest[0] = items.insertItem(slot, rest[0], false);
                }
                @Nullable IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, at, side);
                if (energy != null) {
                    energy.receiveEnergy(10_000, false);
                }
            }
        });
        helper.succeedWhen(() -> {
            int dust = 0;
            int raw = 0;
            for (ItemStack stack : contents(level, at)) {
                dust += stack.is(QMItems.NIOBIUM_DUST.get()) ? stack.getCount() : 0;
                raw += stack.is(QMItems.RAW_NIOBIUM.get()) ? stack.getCount() : 0;
            }
            helper.assertTrue(dust == 4 && raw == 0, "the chamber holds " + dust + " Niobium Dust and " + raw + " Raw Niobium");
        });
    }

    private static void assertStorageBlock(GameTestHelper helper, Item item, Item block) {
        ServerLevel level = helper.getLevel();
        CraftingInput nine = CraftingInput.of(3, 3, Collections.nCopies(9, new ItemStack(item)));
        Optional<ItemStack> packed = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, nine, level)
                .map(recipe -> recipe.value().assemble(nine, level.registryAccess()));
        helper.assertTrue(packed.isPresent() && packed.get().is(block) && packed.get().getCount() == 1, "nine " + item + " craft into " + packed);

        CraftingInput one = CraftingInput.of(1, 1, List.of(new ItemStack(block)));
        Optional<RecipeHolder<CraftingRecipe>> unpack = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, one, level);
        Optional<ItemStack> unpacked = unpack.map(recipe -> recipe.value().assemble(one, level.registryAccess()));
        helper.assertTrue(unpacked.isPresent() && unpacked.get().is(item) && unpacked.get().getCount() == 9, block + " crafts into " + unpacked);
    }

    private static void assertMekanismRecipe(GameTestHelper helper, String name, String type, Item result, int count) {
        ResourceLocation id = QuantumMechanics.rl("compat/" + MEKANISM + "/" + name);
        Optional<RecipeHolder<?>> recipe = helper.getLevel().getRecipeManager().byKey(id);
        helper.assertTrue(recipe.isPresent(), "no recipe " + id);
        ResourceLocation actualType = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.get().value().getType());
        helper.assertTrue(ResourceLocation.fromNamespaceAndPath(MEKANISM, type).equals(actualType), id + " is of type " + actualType);
        ItemStack output = recipe.get().value().getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(output.is(result) && output.getCount() == count, id + " gives " + output + ", not " + count + " " + result);
    }

    /**
     * The largest stack of each item that the block shows on any side. Mekanism's sides each show some of its slots,
     * and a slot can show on several sides, so summing over sides would count it twice; for an item that sits in one
     * slot, the largest view is that slot.
     */
    private static List<ItemStack> contents(ServerLevel level, BlockPos at) {
        Map<Item, ItemStack> largest = new HashMap<>();
        for (Direction side : Direction.values()) {
            @Nullable IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, at, side);
            for (int slot = 0; items != null && slot < items.getSlots(); slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                if (!stack.isEmpty() && stack.getCount() > largest.getOrDefault(stack.getItem(), ItemStack.EMPTY).getCount()) {
                    largest.put(stack.getItem(), stack);
                }
            }
        }
        return List.copyOf(largest.values());
    }
}
