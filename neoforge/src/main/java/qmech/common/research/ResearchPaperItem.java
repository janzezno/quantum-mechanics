package qmech.common.research;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import qmech.common.QMLang;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

public class ResearchPaperItem extends Item {

    public ResearchPaperItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ResourceLocation research, Optional<String> author) {
        ItemStack stack = new ItemStack(QMItems.RESEARCH_PAPER.get());
        stack.set(QMDataComponents.RESEARCH_PAPER, new ResearchPaper(research, author));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResearchPaper paper = stack.get(QMDataComponents.RESEARCH_PAPER);
        if (paper == null) {
            tooltip.add(QMLang.RESEARCH_PAPER_EMPTY.translate().withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(QMLang.RESEARCH_PAPER_ON.translate(ResearchDefinition.name(paper.research())).withStyle(ChatFormatting.GRAY));
        paper.author().ifPresent(author -> tooltip.add(QMLang.RESEARCH_PAPER_BY.translate(author).withStyle(ChatFormatting.GRAY)));
        tooltip.add(QMLang.RESEARCH_PAPER_HINT.translate().withStyle(ChatFormatting.DARK_GRAY));
    }
}
