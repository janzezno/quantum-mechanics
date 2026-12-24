package qmech.common.scanner;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class ScannerDockBlock extends MachineBlock {

    public static final MapCodec<ScannerDockBlock> CODEC = simpleCodec(ScannerDockBlock::new);

    public ScannerDockBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ScannerDockBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.SCANNER_DOCK.get();
    }
}
