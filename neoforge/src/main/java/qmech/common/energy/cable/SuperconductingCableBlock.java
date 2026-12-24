package qmech.common.energy.cable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.physics.electric.SuperconductingLine;

/**
 * Loses nothing while Cryocoolers hold it below its critical temperature, and its warm share per block otherwise
 * ({@link SuperconductingLine}). Touching cables of one kind form a run, cold or warm as a whole: each running Cryocooler
 * whose front touches it, cold head below T_c, keeps {@link SuperconductingLine#blocksPerColdHead()} blocks cold.
 */
public class SuperconductingCableBlock extends CableBlock {

    public static final MapCodec<SuperconductingCableBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.DOUBLE.fieldOf("warm_loss_per_block").forGetter(SuperconductingCableBlock::lossPerBlock),
            Codec.INT.fieldOf("rating").forGetter(SuperconductingCableBlock::rating),
            Codec.DOUBLE.fieldOf("critical_temperature").forGetter(block -> block.line.criticalTemperature()),
            Codec.INT.fieldOf("blocks_per_cold_head").forGetter(block -> block.line.blocksPerColdHead()),
            propertiesCodec()).apply(instance, SuperconductingCableBlock::new));

    /** Warm niobium: about nine times copper's resistivity at room temperature (152 against 16.8 nΩ·m). */
    public static final double NIOBIUM_WARM_LOSS_PER_BLOCK = 0.009;

    /** The critical current, in FE per tick. */
    public static final int NIOBIUM_RATING = 1000;

    public static final int NIOBIUM_BLOCKS_PER_COLD_HEAD = 256;

    private final SuperconductingLine line;

    /**
     * @param warmLossPerBlock    the share of the FE passing one warm block that it turns into heat
     * @param rating              the most FE a network of this cable takes in per tick
     * @param criticalTemperature below this, in K, the cable loses nothing
     * @param blocksPerColdHead   how many blocks of a run one cold head keeps cold
     */
    public SuperconductingCableBlock(double warmLossPerBlock, int rating, double criticalTemperature, int blocksPerColdHead,
            BlockBehaviour.Properties properties) {
        super(warmLossPerBlock, rating, properties);
        this.line = new SuperconductingLine(criticalTemperature, blocksPerColdHead);
    }

    public SuperconductingLine line() {
        return line;
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(QMLang.SUPERCONDUCTING_CABLE_TOOLTIP.translate(Units.temperature(line.criticalTemperature()),
                String.format(Locale.ROOT, "%.1f %%", lossPerBlock() * 100), rating()));
        tooltip.add(QMLang.SUPERCONDUCTING_CABLE_COOLING_TOOLTIP.translate(line.blocksPerColdHead()));
    }
}
