package qmech.common.environment;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A block of a Dilution Refrigerator's shell. Using it opens the controller's panel, formed or not. */
public class CryostatPartBlock extends Block {

    public static final MapCodec<CryostatPartBlock> CODEC = simpleCodec(CryostatPartBlock::new);

    public CryostatPartBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends CryostatPartBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockPos controller = DilutionRefrigeratorStructure.PATTERN.findController(level, pos);
        if (controller == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(controller) instanceof DilutionRefrigeratorBlockEntity refrigerator) {
            serverPlayer.openMenu(refrigerator, controller);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
