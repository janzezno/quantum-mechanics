package qmech.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.data.AdvancementProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRegistries;
import qmech.common.research.Research;
import qmech.common.research.ResearchCompletedTrigger;
import qmech.common.research.ResearchDefinition;

/**
 * One advancement per shipped research, under its first prerequisite's, so the tab draws the research tree. No chat
 * line, since in a shared pool it would come once per member, and no telemetry event.
 */
public class QMAdvancementProvider extends AdvancementProvider {

    public static final ResourceLocation ROOT = QuantumMechanics.rl("research/root");
    private static final ResourceLocation BACKGROUND = QuantumMechanics.rl("textures/block/lab_tile.png");

    public QMAdvancementProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper existingFileHelper) {
        super(output, registries, existingFileHelper, List.of(QMAdvancementProvider::generate));
    }

    public static ResourceLocation advancement(ResourceLocation research) {
        return QuantumMechanics.rl("research/" + research.getPath());
    }

    private static void generate(HolderLookup.Provider registries, Consumer<AdvancementHolder> saver, ExistingFileHelper existingFileHelper) {
        AdvancementHolder root = new Advancement.Builder()
                .display(new ItemStack(QMItems.LABORATORY_MANUAL.get()), QMLang.ADVANCEMENT_ROOT.translate(), QMLang.ADVANCEMENT_ROOT_DESCRIPTION.translate(),
                        BACKGROUND, AdvancementType.TASK, false, false, false)
                .addCriterion("tick", PlayerTrigger.TriggerInstance.tick())
                .save(saver, ROOT, existingFileHelper);

        HolderLookup.RegistryLookup<ResearchDefinition> research = registries.lookupOrThrow(QMRegistries.RESEARCH);
        Map<ResourceLocation, AdvancementHolder> saved = new HashMap<>();
        for (ResourceLocation id : Research.inTreeOrder(research)) {
            ResearchDefinition definition = research.getOrThrow(ResourceKey.create(QMRegistries.RESEARCH, id)).value();
            AdvancementHolder parent = definition.prerequisites().stream().findFirst().map(saved::get).orElse(root);
            saved.put(id, new Advancement.Builder()
                    .parent(parent)
                    .display(new ItemStack(definition.icon()), Component.translatable(ResearchDefinition.nameKey(id)),
                            Component.translatable(ResearchDefinition.descriptionKey(id)), null, AdvancementType.TASK, true, false, false)
                    .addCriterion("completed", ResearchCompletedTrigger.TriggerInstance.completed(id))
                    .save(saver, advancement(id), existingFileHelper));
        }
    }
}
