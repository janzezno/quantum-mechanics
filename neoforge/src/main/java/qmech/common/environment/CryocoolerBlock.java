package qmech.common.environment;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.energy.cable.SuperconductingCableBlock;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMBlocks;

/**
 * A closed-cycle helium cryocooler. Its front is the cold head: placed against the side of a Qubit Storage or a
 * superconducting cable, it turns its cold head onto it; placed anywhere else, it faces the player like any machine.
 */
public class CryocoolerBlock extends MachineBlock {

    public static final MapCodec<CryocoolerBlock> CODEC = simpleCodec(CryocoolerBlock::new);

    public CryocoolerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CryocoolerBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.CRYOCOOLER.get();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        // The block clicked on lies behind the clicked face, against the new block's opposite side.
        BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(clicked.getOpposite()));
        if (clicked.getAxis().isHorizontal() && (against.is(QMBlocks.QUBIT_STORAGE.get()) || against.is(QMBlocks.SCANNER_DOCK.get())
                || against.getBlock() instanceof SuperconductingCableBlock)) {
            return defaultBlockState().setValue(FACING, clicked.getOpposite());
        }
        return super.getStateForPlacement(context);
    }
}
