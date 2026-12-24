package qmech.common.registries;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.research.Research;
import qmech.common.research.ResearchPaperItem;

public final class QMCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, QuantumMechanics.MODID);

    /** Research Data is left out: without a recorded run it holds nothing. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(QMLang.CREATIVE_TAB.translate())
            .icon(QMItems.LABORATORY_WORKBENCH::toStack)
            .displayItems((parameters, output) -> {
                QMItems.ITEMS.getEntries().stream()
                        .filter(item -> item.get() != QMItems.RESEARCH_DATA.get() && item.get() != QMItems.RESEARCH_PAPER.get())
                        .forEach(item -> output.accept(item.get()));
                parameters.holders().lookup(QMRegistries.RESEARCH).ifPresent(registry -> Research.inTreeOrder(registry)
                        .forEach(research -> output.accept(ResearchPaperItem.create(research, Optional.empty()))));
            })
            .build());

    private QMCreativeTabs() {
    }
}
