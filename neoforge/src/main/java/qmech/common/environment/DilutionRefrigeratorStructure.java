package qmech.common.environment;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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
            if (offset.equals(BlockPos.ZERO.below())) {
                parts.add(new Cell(offset, QMBlocks.MIXING_CHAMBER.get()));
            } else if (offset.equals(BlockPos.ZERO.south())) {
                parts.add(new Cell(offset, Blocks.AIR));
            } else {
                parts.add(new Cell(offset, QMBlocks.CRYOSTAT_CASING.get()).or(QMBlocks.CRYOSTAT_PORT.get()).or(QMBlocks.ENTANGLEMENT_SOURCE.get()));
            }
        }
        return new MultiblockPattern(QMBlocks.DILUTION_REFRIGERATOR.get(), parts);
    }
}
