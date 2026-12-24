package qmech.common.research;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import qmech.common.QMLang;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

public class ResearchDataItem extends Item {

    public ResearchDataItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ResearchData data) {
        ItemStack stack = new ItemStack(QMItems.RESEARCH_DATA.get());
        stack.set(QMDataComponents.RESEARCH_DATA, data);
        return stack;
    }

    /** A full inventory drops it at the player's feet. */
    public static void giveTo(ServerPlayer player, ExperimentResult result) {
        ItemStack data = create(new ResearchData(result, player.getUUID(), player.getGameProfile().getName()));
        if (!player.getInventory().add(data)) {
            player.drop(data, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResearchData data = stack.get(QMDataComponents.RESEARCH_DATA);
        if (data == null) {
            tooltip.add(QMLang.RESEARCH_DATA_EMPTY.translate().withStyle(ChatFormatting.GRAY));
            return;
        }
        List<Component> lines = new ArrayList<>();
        data.result().describe(lines);
        lines.add(QMLang.RESEARCH_DATA_RECORDED_BY.translate(data.recorderName()));
        for (Component line : lines) {
            tooltip.add(line.copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
