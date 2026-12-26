package qmech.common.environment;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A block of a Dilution Refrigerator's shell. Using it opens the controller's panel, formed or not; a block that two
 * refrigerators could claim opens the one it is linked to or the formed one.
 */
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
        List<BlockPos> controllers = DilutionRefrigeratorStructure.PATTERN.findControllers(level, pos);
        if (controllers.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            DilutionRefrigeratorBlockEntity refrigerator = refrigerator(level, pos, controllers);
            if (refrigerator != null) {
                serverPlayer.openMenu(refrigerator, refrigerator.getBlockPos());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The refrigerator a port is linked to, else a formed one this block belongs to, else any. */
    @Nullable
    private static DilutionRefrigeratorBlockEntity refrigerator(Level level, BlockPos pos, List<BlockPos> controllers) {
        if (level.getBlockEntity(pos) instanceof CryostatPortBlockEntity port && port.controller() != null
                && level.getBlockEntity(port.controller()) instanceof DilutionRefrigeratorBlockEntity linked) {
            return linked;
        }
        DilutionRefrigeratorBlockEntity unformed = null;
        for (BlockPos controller : controllers) {
            if (level.getBlockEntity(controller) instanceof DilutionRefrigeratorBlockEntity refrigerator) {
                if (refrigerator.isFormed()) {
                    return refrigerator;
                }
                if (unformed == null) {
                    unformed = refrigerator;
                }
            }
        }
        return unformed;
    }
}
