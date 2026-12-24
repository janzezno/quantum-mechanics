package qmech.common.environment;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import qmech.common.multiblock.MultiblockPattern;
import qmech.common.multiblock.MultiblockPattern.Cell;
import qmech.common.registries.QMBlocks;

public final class DilutionRefrigeratorStructure {

    public static final MultiblockPattern PATTERN = createPattern();

    private DilutionRefrigeratorStructure() {
    }

    private static MultiblockPattern createPattern() {
        List<Cell> parts = new ArrayList<>();
        for (BlockPos offset : BlockPos.betweenClosed(-1, -1, 0, 1, 1, 2)) {
            if (offset.equals(BlockPos.ZERO)) {
                continue;
            }
            Block block = QMBlocks.CRYOSTAT_CASING.get();
            if (offset.equals(BlockPos.ZERO.below())) {
                block = QMBlocks.MIXING_CHAMBER.get();
            } else if (offset.equals(BlockPos.ZERO.south())) {
                block = Blocks.AIR;
            }
            parts.add(new Cell(offset, block));
        }
        return new MultiblockPattern(QMBlocks.DILUTION_REFRIGERATOR.get(), parts);
    }
}
