package qmech.gametest;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.connection.ConnectionType;
import qmech.QuantumMechanics;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.materials.MineralDigesterBlockEntity;
import qmech.common.materials.MineralDigestingInput;
import qmech.common.materials.MineralDigestingRecipe;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRecipeTypes;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class MineralDigesterGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    /** One shipped craft: 200 ticks at 20 FE. */
    private static final int CRAFT_ENERGY = MineralDigestingRecipe.DEFAULT_TIME * MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK;

    private MineralDigesterGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void monaziteOreDropsRawMonazite(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.MONAZITE_ORE.get());
        helper.setBlock(CENTER.above(), QMBlocks.DEEPSLATE_MONAZITE_ORE.get());
        helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
        helper.getLevel().destroyBlock(helper.absolutePos(CENTER.above()), true);
        helper.assertItemEntityCountIs(QMItems.RAW_MONAZITE.get(), CENTER, 2.0, 2);
        helper.assertItemEntityNotPresent(QMItems.MONAZITE_ORE.get(), CENTER, 2.0);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theShippedRecipeTurnsFourMonaziteAndACanisterIntoOxideAndHelium(GameTestHelper helper) {
        RecipeHolder<MineralDigestingRecipe> holder = helper.getLevel().getRecipeManager().getAllRecipesFor(QMRecipeTypes.MINERAL_DIGESTING.get()).stream()
                .filter(recipe -> recipe.id().equals(QuantumMechanics.rl("mineral_digesting/monazite")))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no monazite recipe"));
        MineralDigestingRecipe recipe = holder.value();
        helper.assertValueEqual(recipe.mineral().count(), 4, "raw monazite per craft");
        helper.assertTrue(recipe.mineral().test(new ItemStack(QMItems.RAW_MONAZITE.get(), 4)), "takes raw monazite");
        helper.assertValueEqual(recipe.canisterCount(), 1, "canisters per craft");
        helper.assertTrue(recipe.canister().orElseThrow().test(QMItems.GAS_CANISTER.toStack()), "takes a gas canister");
        helper.assertTrue(ItemStack.matches(recipe.result(), new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2)), "result " + recipe.result());
        helper.assertTrue(ItemStack.matches(recipe.byproduct().orElseThrow(), QMItems.HELIUM_CANISTER.toStack()), "byproduct");
        helper.assertValueEqual(CRAFT_ENERGY, 4_000, "FE per craft");
        ItemStack canister = QMItems.GAS_CANISTER.toStack();
        helper.assertTrue(recipe.matches(new MineralDigestingInput(new ItemStack(QMItems.RAW_MONAZITE.get(), 4), canister), helper.getLevel()), "a full load");
        helper.assertFalse(recipe.matches(new MineralDigestingInput(new ItemStack(QMItems.RAW_MONAZITE.get(), 3), canister), helper.getLevel()),
                "three monazite matched");
        helper.assertFalse(recipe.matches(new MineralDigestingInput(new ItemStack(QMItems.RAW_MONAZITE.get(), 4), ItemStack.EMPTY), helper.getLevel()),
                "no canister matched");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void digesterCracksMonaziteIntoOxideAndHelium(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = placeDigester(helper);
        digester.energy().setEnergy(MineralDigesterBlockEntity.CAPACITY);
        // Two crafts' worth of monazite and one canister: the second craft has no canister, so it never starts.
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get(), 8));
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.CANISTER_SLOT, QMItems.GAS_CANISTER.toStack());

        helper.runAfterDelay(MineralDigestingRecipe.DEFAULT_TIME - 2, () -> helper.assertTrue(
                digester.inventory().getStackInSlot(MineralDigesterBlockEntity.RESULT_SLOT).isEmpty(), "done before its time"));
        helper.runAfterDelay(MineralDigestingRecipe.DEFAULT_TIME + 20, () -> {
            assertSlot(helper, digester, MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2));
            assertSlot(helper, digester, MineralDigesterBlockEntity.BYPRODUCT_SLOT, QMItems.HELIUM_CANISTER.toStack());
            assertSlot(helper, digester, MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get(), 4));
            assertSlot(helper, digester, MineralDigesterBlockEntity.CANISTER_SLOT, ItemStack.EMPTY);
            helper.assertValueEqual(digester.energy().getEnergyStored(), MineralDigesterBlockEntity.CAPACITY - CRAFT_ENERGY, "FE left");
            helper.assertTrue(digester.recipe() == null, "a recipe matched without a canister");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void digesterWaitsWhileTheByproductSlotIsFull(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = loadedDigester(helper);
        digester.inventory().insertOutput(MineralDigesterBlockEntity.BYPRODUCT_SLOT, new ItemStack(QMItems.HELIUM_CANISTER.get(), 16), false);

        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(digester.progress(), 0, "progress with no room for the helium");
            helper.assertValueEqual(digester.energy().getEnergyStored(), MineralDigesterBlockEntity.CAPACITY, "FE drawn while waiting");
            digester.inventory().extractItem(MineralDigesterBlockEntity.BYPRODUCT_SLOT, 1, false);
        });
        helper.runAfterDelay(20 + MineralDigestingRecipe.DEFAULT_TIME + 10, () -> {
            assertSlot(helper, digester, MineralDigesterBlockEntity.BYPRODUCT_SLOT, new ItemStack(QMItems.HELIUM_CANISTER.get(), 16));
            assertSlot(helper, digester, MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2));
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void digesterWaitsWhileTheResultSlotHoldsSomethingElse(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = loadedDigester(helper);
        digester.inventory().insertOutput(MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(Items.COBBLESTONE), false);

        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(digester.progress(), 0, "progress with the result slot blocked");
            digester.inventory().extractItem(MineralDigesterBlockEntity.RESULT_SLOT, 1, false);
        });
        helper.runAfterDelay(20 + MineralDigestingRecipe.DEFAULT_TIME + 10, () -> {
            assertSlot(helper, digester, MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2));
            assertSlot(helper, digester, MineralDigesterBlockEntity.BYPRODUCT_SLOT, QMItems.HELIUM_CANISTER.toStack());
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 400)
    public static void digesterKeepsItsProgressWithoutPower(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = loadedDigester(helper);
        int ticksOfPower = 50;
        digester.energy().setEnergy(ticksOfPower * MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK);

        helper.runAfterDelay(ticksOfPower + 30, () -> {
            helper.assertValueEqual(digester.progress(), ticksOfPower, "progress when the power ran out");
            helper.assertValueEqual(digester.energy().getEnergyStored(), 0, "FE left");
            helper.assertTrue(digester.inventory().getStackInSlot(MineralDigesterBlockEntity.RESULT_SLOT).isEmpty(), "done without power");
            digester.energy().setEnergy(MineralDigesterBlockEntity.CAPACITY);
        });
        helper.runAfterDelay(ticksOfPower + 30 + MineralDigestingRecipe.DEFAULT_TIME - ticksOfPower + 10, () -> {
            assertSlot(helper, digester, MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2));
            helper.assertValueEqual(digester.energy().getEnergyStored(), MineralDigesterBlockEntity.CAPACITY - CRAFT_ENERGY + ticksOfPower
                    * MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK, "FE drawn for the rest of the craft");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void automationSortsCanistersAndMineralsAndTakesOnlyOutputs(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = placeDigester(helper);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CENTER), Direction.UP);
        helper.assertTrue(items != null, "no item handler on top");
        helper.assertTrue(ItemHandlerHelper.insertItem(items, new ItemStack(QMItems.GAS_CANISTER.get(), 3), false).isEmpty(), "canisters refused");
        helper.assertTrue(ItemHandlerHelper.insertItem(items, new ItemStack(QMItems.RAW_MONAZITE.get(), 5), false).isEmpty(), "monazite refused");
        assertSlot(helper, digester, MineralDigesterBlockEntity.CANISTER_SLOT, new ItemStack(QMItems.GAS_CANISTER.get(), 3));
        assertSlot(helper, digester, MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get(), 5));
        helper.assertValueEqual(items.insertItem(MineralDigesterBlockEntity.CANISTER_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get()), false).getCount(), 1,
                "monazite put straight into the canister slot");
        helper.assertValueEqual(items.insertItem(MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get()), false).getCount(), 1,
                "monazite put into an output");

        digester.inventory().insertOutput(MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2), false);
        digester.inventory().insertOutput(MineralDigesterBlockEntity.BYPRODUCT_SLOT, QMItems.HELIUM_CANISTER.toStack(), false);
        for (int slot : new int[] {MineralDigesterBlockEntity.MINERAL_SLOT, MineralDigesterBlockEntity.CANISTER_SLOT}) {
            helper.assertTrue(items.extractItem(slot, 1, false).isEmpty(), "automation took an input from slot " + slot);
        }
        helper.assertValueEqual(items.extractItem(MineralDigesterBlockEntity.RESULT_SLOT, 2, false).getCount(), 2, "oxide taken");
        helper.assertTrue(items.extractItem(MineralDigesterBlockEntity.BYPRODUCT_SLOT, 1, false).is(QMItems.HELIUM_CANISTER.get()), "helium taken");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void digesterEjectsBothOutputs(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = loadedDigester(helper);
        BlockPos chest = CENTER.below();
        helper.setBlock(chest, Blocks.CHEST);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BOTTOM, SideMode.OUTPUT);
        digester.sideConfig().setEject(true);

        helper.succeedWhen(() -> {
            IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(chest), Direction.UP);
            helper.assertTrue(items != null, "no chest");
            int oxide = 0;
            int helium = 0;
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                oxide += stack.is(QMItems.RARE_EARTH_OXIDE.get()) ? stack.getCount() : 0;
                helium += stack.is(QMItems.HELIUM_CANISTER.get()) ? stack.getCount() : 0;
            }
            helper.assertValueEqual(oxide, 2, "oxide in the chest");
            helper.assertValueEqual(helium, 1, "helium canisters in the chest");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void recipesSurviveJsonAndTheNetworkWithAndWithoutTheGas(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        DynamicOps<JsonElement> ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        // Item ingredients: the network sends a tag as the items it holds, so a tag would come back as a list.
        MineralDigestingRecipe full = new MineralDigestingRecipe(SizedIngredient.of(QMItems.RAW_MONAZITE.get(), 4),
                Optional.of(SizedIngredient.of(QMItems.GAS_CANISTER.get(), 1)), new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 2),
                Optional.of(QMItems.HELIUM_CANISTER.toStack()), 300, 30);
        MineralDigestingRecipe plain = new MineralDigestingRecipe(SizedIngredient.of(Items.GRAVEL, 1), Optional.empty(), new ItemStack(Items.FLINT),
                Optional.empty(), MineralDigestingRecipe.DEFAULT_TIME, MineralDigestingRecipe.DEFAULT_ENERGY_PER_TICK);
        for (MineralDigestingRecipe recipe : new MineralDigestingRecipe[] {full, plain}) {
            JsonElement json = MineralDigestingRecipe.CODEC.codec().encodeStart(ops, recipe).getOrThrow();
            MineralDigestingRecipe parsed = MineralDigestingRecipe.CODEC.codec().parse(ops, json).getOrThrow();
            helper.assertValueEqual(MineralDigestingRecipe.CODEC.codec().encodeStart(ops, parsed).getOrThrow(), json, "after JSON");
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess(), ConnectionType.NEOFORGE);
            MineralDigestingRecipe.STREAM_CODEC.encode(buf, recipe);
            MineralDigestingRecipe sent = MineralDigestingRecipe.STREAM_CODEC.decode(buf);
            helper.assertValueEqual(MineralDigestingRecipe.CODEC.codec().encodeStart(ops, sent).getOrThrow(), json, "after the network");
        }
        JsonElement plainJson = MineralDigestingRecipe.CODEC.codec().encodeStart(ops, plain).getOrThrow();
        helper.assertFalse(plainJson.getAsJsonObject().has("canister") || plainJson.getAsJsonObject().has("byproduct"), "empty optionals written");
        helper.succeed();
    }

    /** The guide says a running digester warms its surroundings like a furnace. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aRunningDigesterWarmsLikeAFurnace(GameTestHelper helper) {
        BlockPos center = new BlockPos(8, 2, 8);
        BlockPos digester = center.east();
        helper.setBlock(digester, QMBlocks.MINERAL_DIGESTER.get().defaultBlockState().setValue(MachineBlock.ACTIVE, false));
        double idle = Environments.sample(helper.getLevel(), helper.absolutePos(center)).temperature();
        helper.setBlock(digester, QMBlocks.MINERAL_DIGESTER.get().defaultBlockState().setValue(MachineBlock.ACTIVE, true));
        double running = Environments.sample(helper.getLevel(), helper.absolutePos(center)).temperature();
        helper.assertValueEqual(idle, Environments.ROOM_TEMPERATURE, "temperature by an idle digester (K)");
        helper.assertValueEqual(running, Environments.ROOM_TEMPERATURE + 15, "temperature by a running digester (K)");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void digesterRefinesRawCopperAndKeepsTheSelenium(GameTestHelper helper) {
        // As many ingots as smelting gives, so no ore doubling; the selenium comes from the residue, needing no canister.
        MineralDigesterBlockEntity digester = placeDigester(helper);
        digester.energy().setEnergy(MineralDigesterBlockEntity.CAPACITY);
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(Items.RAW_COPPER, 4));
        helper.runAfterDelay(MineralDigestingRecipe.DEFAULT_TIME + 5, () -> {
            assertSlot(helper, digester, MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(Items.COPPER_INGOT, 4));
            assertSlot(helper, digester, MineralDigesterBlockEntity.BYPRODUCT_SLOT, QMItems.SELENIUM.toStack());
            assertSlot(helper, digester, MineralDigesterBlockEntity.MINERAL_SLOT, ItemStack.EMPTY);
            helper.succeed();
        });
    }

    private static MineralDigesterBlockEntity placeDigester(GameTestHelper helper) {
        helper.setBlock(CENTER, QMBlocks.MINERAL_DIGESTER.get());
        return helper.getBlockEntity(CENTER);
    }

    private static MineralDigesterBlockEntity loadedDigester(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = placeDigester(helper);
        digester.energy().setEnergy(MineralDigesterBlockEntity.CAPACITY);
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get(), 4));
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.CANISTER_SLOT, QMItems.GAS_CANISTER.toStack());
        return digester;
    }

    private static void assertSlot(GameTestHelper helper, MineralDigesterBlockEntity digester, int slot, ItemStack expected) {
        ItemStack actual = digester.inventory().getStackInSlot(slot);
        helper.assertTrue(ItemStack.matches(actual, expected), "slot " + slot + " holds " + actual + ", expected " + expected);
    }
}
