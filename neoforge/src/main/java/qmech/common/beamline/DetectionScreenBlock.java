package qmech.common.beamline;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMBlockEntityTypes;

public class DetectionScreenBlock extends BeamlineComponentBlock {

    public static final MapCodec<DetectionScreenBlock> CODEC = simpleCodec(DetectionScreenBlock::new);

    public DetectionScreenBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<DetectionScreenBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DetectionScreenBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, QMBlockEntityTypes.DETECTION_SCREEN.get(), DetectionScreenBlockEntity::serverTick);
    }
}
