package qmech.common.materials;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public class MineralDigesterBlock extends MachineBlock {

    public static final MapCodec<MineralDigesterBlock> CODEC = simpleCodec(MineralDigesterBlock::new);

    public MineralDigesterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MineralDigesterBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.MINERAL_DIGESTER.get();
    }
}
