package qmech.common.qubit;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import qmech.common.QMLang;

/**
 * {@value #CELLS} cells prepared, turned and stored together. They are never entangled and always share one place, so a
 * single {@link QubitState} describes each of them exactly.
 */
public class QubitCartridgeItem extends QubitCellItem {

    public static final int CELLS = 36;

    public QubitCartridgeItem(Properties properties) {
        super(properties);
    }

    @Override
    public int cells() {
        return CELLS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(QMLang.CARTRIDGE_CELLS.translate(CELLS).withStyle(ChatFormatting.GRAY));
    }
}
