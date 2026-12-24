package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.registries.QMBlocks;
import qmech.physics.math.Complex;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class ScaffoldGameTests {

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void labTileCanBePlaced(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, QMBlocks.LAB_TILE.get());
        helper.assertBlockPresent(QMBlocks.LAB_TILE.get(), pos);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void physicsModuleIsLoaded(GameTestHelper helper) {
        Complex minusOne = Complex.I.multiply(Complex.I);
        helper.assertTrue(minusOne.approxEquals(Complex.real(-1), 1e-12), "i·i should be -1 but was " + minusOne);
        helper.succeed();
    }
}
