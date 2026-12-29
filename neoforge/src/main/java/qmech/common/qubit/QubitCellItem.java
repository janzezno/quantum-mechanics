package qmech.common.qubit;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import qmech.common.QMLang;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

/** An empty cell has no state component; a prepared one holds a {@link QubitState}. */
public class QubitCellItem extends Item {

    /**
     * Sealed ({@link QubitSeal}): the vector would let a player copy an unknown state, and the measured flag would show
     * whether someone measured a cell on its way.
     */
    public static final StreamCodec<ByteBuf, QubitState> STATE_STREAM_CODEC = QubitSeal.STREAM_CODEC;
    public static final int EMPTY_STACK = 16;
    public static final int PAIR_TAGS = 1 << 16;

    public QubitCellItem(Properties properties) {
        super(properties);
    }

    /**
     * Whether shift double-click gathers {@code other} with {@code cell}. Vanilla compares the state too, which no two
     * prepared cells share on a client: each carries its own seal.
     */
    public static boolean sameKind(ItemStack cell, ItemStack other) {
        return cell.getItem() instanceof QubitCellItem && ItemStack.isSameItemSameComponents(withoutState(cell), withoutState(other));
    }

    private static ItemStack withoutState(ItemStack stack) {
        if (!stack.has(QMDataComponents.QUBIT_STATE)) {
            return stack;
        }
        ItemStack copy = stack.copy();
        copy.set(QMDataComponents.QUBIT_STATE, QubitState.HIDDEN);
        return copy;
    }

    /** How many qubits one item holds, all in the item's one state. */
    public int cells() {
        return 1;
    }

    public static boolean isPrepared(ItemStack stack) {
        return stack.getItem() instanceof QubitCellItem && stack.has(QMDataComponents.QUBIT_STATE);
    }

    /** A stack would copy a qubit, except a new pair's two cells, which take their halves when first read. */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        if (!stack.has(QMDataComponents.QUBIT_STATE)) {
            return super.getMaxStackSize(stack);
        }
        return stack.has(QMDataComponents.PAIR_TAG) ? 2 : 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        QMLang status = stack.has(QMDataComponents.QUBIT_STATE) ? QMLang.CELL_PREPARED : QMLang.CELL_EMPTY;
        tooltip.add(status.translate().withStyle(ChatFormatting.GRAY));
        Integer tag = stack.get(QMDataComponents.PAIR_TAG);
        if (tag != null && stack.has(QMDataComponents.QUBIT_STATE)) {
            tooltip.add(QMLang.CELL_PAIR.translate(pairTag(tag)).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    public static ItemStack pairOf(QubitState pair) {
        ItemStack cells = new ItemStack(QMItems.QUBIT_CELL.get(), 2);
        cells.set(QMDataComponents.QUBIT_STATE, pair);
        cells.set(QMDataComponents.PAIR_TAG, (int) (pair.pair().id().getMostSignificantBits() >>> 48));
        return cells;
    }

    public static String pairTag(int tag) {
        return String.format(Locale.ROOT, "%04X", tag);
    }
}
