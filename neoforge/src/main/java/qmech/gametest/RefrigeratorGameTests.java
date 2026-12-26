package qmech.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.environment.DilutionRefrigeratorStructure;
import qmech.common.laboratory.LaboratoryRecipe;
import qmech.common.laboratory.LaboratoryRecipeInput;
import qmech.common.multiblock.MultiblockPattern;
import qmech.common.multiblock.MultiblockPattern.Cell;
import qmech.common.multiblock.MultiblockPattern.Mismatch;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRecipeTypes;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class RefrigeratorGameTests {

    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    private RefrigeratorGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aHollowCryostatFormsWithTheControllerOnAnySide(GameTestHelper helper) {
        MultiblockPattern pattern = DilutionRefrigeratorStructure.PATTERN;
        for (Direction front : Direction.Plane.HORIZONTAL) {
            BlockPos controller = CENTER.relative(front);
            BlockPos origin = helper.absolutePos(controller);
            for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))) {
                helper.setBlock(pos, pos.equals(CENTER) ? Blocks.AIR : QMBlocks.CRYOSTAT_CASING.get());
            }
            helper.setBlock(controller, QMBlocks.DILUTION_REFRIGERATOR.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
            helper.setBlock(controller.below(), QMBlocks.MIXING_CHAMBER.get());
            helper.assertTrue(pattern.check(helper.getLevel(), origin, front) == null, "hollow cube facing " + front);

            helper.setBlock(CENTER, Blocks.STONE);
            Mismatch filled = pattern.check(helper.getLevel(), origin, front);
            helper.assertTrue(filled != null && filled.pos().equals(helper.absolutePos(CENTER)) && filled.expected().isAir(), "blocked core");
            helper.setBlock(CENTER, Blocks.AIR);
            helper.setBlock(controller.below(), QMBlocks.CRYOSTAT_CASING.get());
            Mismatch chamber = pattern.check(helper.getLevel(), origin, front);
            helper.assertTrue(chamber != null && chamber.pos().equals(origin.below()) && chamber.expected().is(QMBlocks.MIXING_CHAMBER.get()),
                    "missing chamber");
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theManualBuildNeedsAllTwentyFourCasings(GameTestHelper helper) {
        MultiblockPattern pattern = DilutionRefrigeratorStructure.PATTERN;
        BlockPos origin = helper.absolutePos(CENTER);
        List<Cell> cells = pattern.cells(Direction.NORTH);
        helper.assertValueEqual(cells.size(), 27, "cube including the empty center");
        for (Cell cell : cells) {
            helper.setBlock(CENTER.offset(cell.offset()), cell.previewState());
        }
        int casings = 0;
        for (Cell cell : cells) {
            if (cell.block() == QMBlocks.CRYOSTAT_CASING.get()) {
                casings++;
                BlockPos pos = CENTER.offset(cell.offset());
                helper.setBlock(pos, Blocks.AIR);
                Mismatch missing = pattern.check(helper.getLevel(), origin, Direction.NORTH);
                helper.assertTrue(missing != null && missing.pos().equals(helper.absolutePos(pos)), "missing casing at " + pos);
                helper.setBlock(pos, cell.previewState());
            }
        }
        helper.assertValueEqual(casings, 24, "casings in the preview");
        helper.assertTrue(pattern.check(helper.getLevel(), origin, Direction.NORTH) == null, "repaired preview");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void aPortCanTakeThePlaceOfAnyCasing(GameTestHelper helper) {
        MultiblockPattern pattern = DilutionRefrigeratorStructure.PATTERN;
        for (Direction front : Direction.Plane.HORIZONTAL) {
            BlockPos controller = placeCryostat(helper, CENTER, front);
            BlockPos relative = CENTER.relative(front);
            int ports = 0;
            for (Cell cell : pattern.cells(front)) {
                BlockPos pos = relative.offset(cell.offset());
                if (cell.block() == QMBlocks.CRYOSTAT_CASING.get()) {
                    ports++;
                    helper.setBlock(pos, QMBlocks.CRYOSTAT_PORT.get());
                    helper.assertBlockPresent(QMBlocks.CRYOSTAT_PORT.get(), pos);
                    helper.assertTrue(pattern.check(helper.getLevel(), controller, front) == null, "a port at " + pos + " facing " + front);
                    helper.assertTrue(cell.previewState().is(QMBlocks.CRYOSTAT_CASING.get()), "the manual still draws a casing");
                    helper.setBlock(pos, QMBlocks.CRYOSTAT_CASING.get());
                }
            }
            helper.assertValueEqual(ports, 24, "casing cells");
            helper.setBlock(relative.below(), QMBlocks.CRYOSTAT_PORT.get());
            Mismatch chamber = pattern.check(helper.getLevel(), controller, front);
            helper.assertTrue(chamber != null && chamber.expected().is(QMBlocks.MIXING_CHAMBER.get()), "a port is no Mixing Chamber");
        }
        helper.succeed();
    }

    /** Fronts that keep each controller out of the wall at x = 3 that the two cubes share. */
    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void twoCryostatsSharingAWallNeitherForms(GameTestHelper helper) {
        MultiblockPattern pattern = DilutionRefrigeratorStructure.PATTERN;
        BlockPos leftCore = new BlockPos(2, 3, 3);
        BlockPos rightCore = new BlockPos(4, 3, 3);
        for (Direction leftFront : List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST)) {
            for (Direction rightFront : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST)) {
                for (BlockPos pos : BlockPos.betweenClosed(1, 2, 2, 5, 4, 4)) {
                    helper.setBlock(pos, Blocks.AIR);
                }
                BlockPos left = placeCryostat(helper, leftCore, leftFront);
                BlockPos right = placeCryostat(helper, rightCore, rightFront);
                String pair = leftFront + " and " + rightFront;

                Mismatch leftShared = pattern.check(helper.getLevel(), left, leftFront);
                Mismatch rightShared = pattern.check(helper.getLevel(), right, rightFront);
                helper.assertTrue(leftShared != null && right.equals(leftShared.sharedWith()), "the left cryostat sees the right one, " + pair);
                helper.assertTrue(rightShared != null && left.equals(rightShared.sharedWith()), "the right cryostat sees the left one, " + pair);
                helper.assertTrue(leftShared.pos().getX() == helper.absolutePos(leftCore).getX() + 1 && leftShared.actual() != null
                        && leftShared.actual().is(QMBlocks.CRYOSTAT_CASING.get()), "the shared block is a casing in the wall, " + pair);

                helper.setBlock(rightCore.relative(rightFront).below(), QMBlocks.CRYOSTAT_CASING.get());
                helper.assertTrue(pattern.check(helper.getLevel(), left, leftFront) == null, "an incomplete neighbour takes nothing, " + pair);
                Mismatch chamber = pattern.check(helper.getLevel(), right, rightFront);
                helper.assertTrue(chamber != null && chamber.sharedWith() == null && chamber.expected().is(QMBlocks.MIXING_CHAMBER.get()),
                        "the incomplete one asks for its chamber, " + pair);
            }
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void cryostatsWithWallsOfTheirOwnFormSideBySide(GameTestHelper helper) {
        MultiblockPattern pattern = DilutionRefrigeratorStructure.PATTERN;
        BlockPos left = placeCryostat(helper, new BlockPos(1, 3, 3), Direction.NORTH);
        BlockPos right = placeCryostat(helper, new BlockPos(4, 3, 3), Direction.NORTH);
        helper.assertTrue(pattern.check(helper.getLevel(), left, Direction.NORTH) == null, "left");
        helper.assertTrue(pattern.check(helper.getLevel(), right, Direction.NORTH) == null, "right");
        helper.succeed();
    }

    /** Builds a cryostat around a relative core and returns its controller's absolute position. */
    private static BlockPos placeCryostat(GameTestHelper helper, BlockPos core, Direction front) {
        BlockPos controller = core.relative(front);
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-1, -1, -1), core.offset(1, 1, 1))) {
            helper.setBlock(pos, pos.equals(core) ? Blocks.AIR : QMBlocks.CRYOSTAT_CASING.get());
        }
        helper.setBlock(controller, QMBlocks.DILUTION_REFRIGERATOR.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
        helper.setBlock(controller.below(), QMBlocks.MIXING_CHAMBER.get());
        return helper.absolutePos(controller);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void refrigeratorPartsHaveUnambiguousWorkbenchRecipes(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 4);
        ItemStack niobium = QMItems.NIOBIUM_INGOT.toStack();
        ItemStack copper = new ItemStack(Items.COPPER_INGOT, 4);
        checkRecipe(helper, QMItems.SLIT_PLATE.toStack(), new ItemStack(Items.IRON_INGOT, 2), niobium);
        checkRecipe(helper, QMItems.DECOHERENCE_SHIELD.toStack(), iron, niobium, copper);
        checkRecipe(helper, QMItems.CRYOSTAT_CASING.toStack(4), iron, niobium, QMItems.COPPER_CABLE.toStack());
        checkRecipe(helper, QMItems.CRYOSTAT_PORT.toStack(2), QMItems.CRYOSTAT_CASING.toStack(2), new ItemStack(Items.HOPPER), QMItems.COPPER_CABLE.toStack());
        checkRecipe(helper, QMItems.MIXING_CHAMBER.toStack(), copper, QMItems.NIOBIUM_INGOT.toStack(2), QMItems.HELIUM_CANISTER.toStack(2));
        checkRecipe(helper, QMItems.DILUTION_REFRIGERATOR.toStack(), QMItems.CRYOCOOLER.toStack(), QMItems.SILICON.toStack(2), new ItemStack(Items.COMPARATOR));
        helper.succeed();
    }

    private static void checkRecipe(GameTestHelper helper, ItemStack expected, ItemStack... ingredients) {
        ServerLevel level = helper.getLevel();
        var input = new LaboratoryRecipeInput(List.of(ingredients));
        List<RecipeHolder<LaboratoryRecipe>> matches = level.getRecipeManager().getRecipesFor(QMRecipeTypes.LABORATORY.get(), input, level);
        helper.assertValueEqual(matches.size(), 1, "recipes for " + expected);
        ItemStack result = matches.getFirst().value().assemble(input, level.registryAccess());
        helper.assertTrue(ItemStack.matches(result, expected), "expected " + expected + ", got " + result);
    }
}
