package qmech.common.energy.cable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import qmech.common.QMLang;
import qmech.physics.electric.CableLine;

/**
 * Carries FE between the blocks it touches and loses a fixed share in every block it passes ({@link CableLine}). Touching
 * cables form one {@link CableNetwork}, with no buffer. A side connects to another cable or to a block that offers FE on
 * the facing side.
 */
public class CableBlock extends PipeBlock {

    public static final MapCodec<CableBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.DOUBLE.fieldOf("loss_per_block").forGetter(CableBlock::lossPerBlock),
            Codec.INT.fieldOf("rating").forGetter(CableBlock::rating),
            propertiesCodec()).apply(instance, CableBlock::new));

    /** 0.1 % per block: 32 blocks deliver 96.8 %. */
    public static final double COPPER_LOSS_PER_BLOCK = 0.001;

    public static final int COPPER_RATING = 200;

    private static final float APOTHEM = 3 / 16F;

    private final double lossPerBlock;
    private final double attenuation;
    private final int rating;

    /**
     * @param lossPerBlock the share of the FE passing one block that it turns into heat
     * @param rating       the most FE a network of this cable takes in per tick
     */
    public CableBlock(double lossPerBlock, int rating, BlockBehaviour.Properties properties) {
        super(APOTHEM, properties);
        this.lossPerBlock = lossPerBlock;
        this.attenuation = CableLine.attenuation(lossPerBlock);
        this.rating = rating;
        BlockState state = stateDefinition.any();
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), false);
        }
        registerDefaultState(state);
    }

    public double lossPerBlock() {
        return lossPerBlock;
    }

    public double attenuation() {
        return attenuation;
    }

    public int rating() {
        return rating;
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withConnections(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), connects(level, pos, direction, neighborState));
    }

    /**
     * A neighbour can start or stop offering FE without changing its block, as a machine does when its side
     * configuration changes; it then updates its neighbours, and the cable looks again.
     */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        BlockState connected = withConnections(state, level, pos);
        if (connected != state) {
            level.setBlock(pos, connected, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            level.invalidateCapabilities(pos);
        }
        CableNetworks.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock())) {
            level.invalidateCapabilities(pos);
            CableNetworks.changed(level, pos);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(CableNetworks.reading(serverLevel, pos).describe(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Thin, so sunlight passes it as it passes glass. */
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(QMLang.CABLE_TOOLTIP.translate(String.format(Locale.ROOT, "%.1f %%", lossPerBlock * 100), rating));
    }

    private BlockState withConnections(BlockState state, Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), connects(level, pos, direction, level.getBlockState(neighborPos)));
        }
        return state;
    }

    private static boolean connects(LevelAccessor level, BlockPos pos, Direction direction, BlockState neighborState) {
        if (neighborState.getBlock() instanceof CableBlock) {
            return true;
        }
        if (neighborState.isAir() || !(level instanceof Level realLevel)) {
            return false;
        }
        return realLevel.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(direction), direction.getOpposite()) != null;
    }
}
