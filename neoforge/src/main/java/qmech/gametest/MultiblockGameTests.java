package qmech.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineBlock;
import qmech.common.multiblock.MultiblockPattern;
import qmech.common.multiblock.MultiblockPattern.Cell;
import qmech.common.multiblock.MultiblockPattern.Mismatch;
import qmech.common.registries.QMBlocks;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class MultiblockGameTests {

    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    private MultiblockGameTests() {
    }

    private static MultiblockPattern pattern() {
        return new MultiblockPattern(QMBlocks.QUBIT_STORAGE.get(), List.of(
                new Cell(new BlockPos(1, 0, 0), QMBlocks.CRYOCOOLER.get(), Direction.WEST),
                new Cell(new BlockPos(0, -1, 2), QMBlocks.NIOBIUM_BLOCK.get()),
                new Cell(new BlockPos(0, 1, 0), Blocks.AIR)));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void theControllerRotatesTheLayoutAndTheFacingOfEachPort(GameTestHelper helper) {
        MultiblockPattern pattern = pattern();
        BlockPos origin = helper.absolutePos(CENTER);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            Direction right = front.getClockWise();
            BlockPos port = CENTER.relative(right);
            BlockPos base = CENTER.relative(front.getOpposite(), 2).below();
            helper.setBlock(CENTER, QMBlocks.QUBIT_STORAGE.get().defaultBlockState().setValue(MachineBlock.FACING, front));
            BlockState cooler = QMBlocks.CRYOCOOLER.get().defaultBlockState().setValue(MachineBlock.FACING, right.getOpposite());
            helper.setBlock(port, cooler.setValue(MachineBlock.ACTIVE, true));
            helper.setBlock(base, QMBlocks.NIOBIUM_BLOCK.get());
            helper.assertTrue(pattern.check(helper.getLevel(), origin, front) == null, "layout facing " + front);

            helper.setBlock(port, cooler.setValue(MachineBlock.FACING, right));
            Mismatch problem = pattern.check(helper.getLevel(), origin, front);
            helper.assertTrue(problem != null && problem.pos().equals(helper.absolutePos(port)) && problem.expected() == cooler,
                    "wrong port facing for " + front);
            helper.setBlock(port, Blocks.AIR);
            helper.setBlock(base, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void thePreviewFormsAndRecheckingFindsDamageAndRepair(GameTestHelper helper) {
        MultiblockPattern pattern = pattern();
        BlockPos origin = helper.absolutePos(CENTER);
        Direction front = Direction.EAST;
        List<Cell> cells = pattern.cells(front);
        helper.assertValueEqual(cells.size(), 4, "preview cells including the controller and air");
        for (Cell cell : cells) {
            helper.setBlock(CENTER.offset(cell.offset()), cell.previewState());
        }
        helper.setBlock(CENTER.north(), Blocks.STONE);
        helper.assertTrue(pattern.check(helper.getLevel(), origin, front) == null, "the preview must form with unrelated blocks nearby");

        BlockPos base = CENTER.west(2).below();
        helper.setBlock(base, Blocks.AIR);
        helper.setBlock(CENTER.above(), Blocks.STONE);
        Mismatch missing = pattern.check(helper.getLevel(), origin, front);
        helper.assertTrue(missing != null && missing.pos().equals(helper.absolutePos(base)) && missing.expected().is(QMBlocks.NIOBIUM_BLOCK.get()),
                "first missing part in definition order");
        helper.setBlock(base, Blocks.IRON_BLOCK);
        Mismatch wrong = pattern.check(helper.getLevel(), origin, front);
        helper.assertTrue(wrong != null && wrong.actual() == Blocks.IRON_BLOCK.defaultBlockState(), "wrong material");
        helper.setBlock(base, QMBlocks.NIOBIUM_BLOCK.get());
        Mismatch blocked = pattern.check(helper.getLevel(), origin, front);
        helper.assertTrue(blocked != null && blocked.pos().equals(origin.above()) && blocked.expected().isAir(), "blocked cavity");
        helper.setBlock(CENTER.above(), Blocks.CAVE_AIR);
        helper.assertTrue(pattern.check(helper.getLevel(), origin, front) == null, "repaired structure");

        helper.setBlock(CENTER, QMBlocks.QUBIT_STORAGE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        Mismatch turned = pattern.check(helper.getLevel(), origin, front);
        helper.assertTrue(turned != null && turned.pos().equals(origin), "turned controller");
        helper.setBlock(CENTER, Blocks.AIR);
        helper.assertTrue(pattern.check(helper.getLevel(), origin, front) != null, "missing controller");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void unavailableCellsNeverCountAsAirOrLoadChunks(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(CENTER);
        helper.setBlock(CENTER, QMBlocks.QUBIT_STORAGE.get().defaultBlockState());
        BlockPos distant = origin.east(65_536);
        helper.assertFalse(helper.getLevel().isLoaded(distant), "test needs an unloaded chunk");
        for (BlockPos pos : List.of(distant, origin.atY(helper.getLevel().getMaxBuildHeight()))) {
            MultiblockPattern pattern = new MultiblockPattern(QMBlocks.QUBIT_STORAGE.get(), List.of(new Cell(pos.subtract(origin), Blocks.AIR)));
            Mismatch problem = pattern.check(helper.getLevel(), origin, Direction.NORTH);
            helper.assertTrue(problem != null && problem.pos().equals(pos) && problem.actual() == null, "unavailable cell at " + pos);
        }
        helper.assertFalse(helper.getLevel().isLoaded(distant), "checking a structure loaded a chunk");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aPatternRejectsAmbiguousOrImpossiblePlacements(GameTestHelper helper) {
        Cell part = new Cell(BlockPos.ZERO.above(), Blocks.IRON_BLOCK);
        rejects(helper, () -> new MultiblockPattern(QMBlocks.QUBIT_STORAGE.get(), List.of(part, part)), "duplicate part");
        rejects(helper, () -> new MultiblockPattern(QMBlocks.QUBIT_STORAGE.get(), List.of(new Cell(BlockPos.ZERO, Blocks.AIR))), "controller overlap");
        rejects(helper, () -> new Cell(BlockPos.ZERO, Blocks.IRON_BLOCK, Direction.EAST), "facing on a plain block");
        rejects(helper, () -> new Cell(BlockPos.ZERO, QMBlocks.CRYOCOOLER.get(), Direction.UP), "vertical port");
        rejects(helper, () -> pattern().cells(Direction.DOWN), "vertical controller");
        helper.succeed();
    }

    private static void rejects(GameTestHelper helper, Runnable action, String description) {
        try {
            action.run();
            helper.fail("accepted " + description);
        } catch (IllegalArgumentException expected) {
            // Invalid definitions fail before a world is read.
        }
    }
}
