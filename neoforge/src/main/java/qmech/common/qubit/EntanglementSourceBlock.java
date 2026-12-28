package qmech.common.qubit;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.entity.BlockEntityType;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

/** Forms in a Dilution Refrigerator's shell in place of a casing. */
public class EntanglementSourceBlock extends MachineBlock {

    public static final MapCodec<EntanglementSourceBlock> CODEC = simpleCodec(EntanglementSourceBlock::new);

    public EntanglementSourceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<EntanglementSourceBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockEntityType<? extends MachineBlockEntity> blockEntityType() {
        return QMBlockEntityTypes.ENTANGLEMENT_SOURCE.get();
    }
}
