package qmech.datagen;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class QMDataGenerator {

    private QMDataGenerator() {
    }

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();

        generator.addProvider(event.includeClient(), new QMBlockStateProvider(output, existingFileHelper));
        generator.addProvider(event.includeClient(), new QMItemModelProvider(output, existingFileHelper));
        generator.addProvider(event.includeClient(), new QMLangProvider(output));
        generator.addProvider(event.includeClient(), new QMSoundDefinitionsProvider(output, existingFileHelper));

        QMBlockTagsProvider blockTags = generator.addProvider(event.includeServer(), new QMBlockTagsProvider(output, lookupProvider, existingFileHelper));
        generator.addProvider(event.includeServer(), new QMItemTagsProvider(output, lookupProvider, blockTags.contentsGetter(), existingFileHelper));
        generator.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(QMBlockLootTables::new, LootContextParamSets.BLOCK)), lookupProvider));
        generator.addProvider(event.includeServer(), new QMRecipeProvider(output, lookupProvider));
        generator.addProvider(event.includeServer(), new QMMekanismRecipeProvider(output));
        generator.addProvider(event.includeServer(), new QMWorldgenProvider(output, lookupProvider));
        QMResearchProvider research = generator.addProvider(event.includeServer(), new QMResearchProvider(output, lookupProvider));
        generator.addProvider(event.includeServer(), new QMAdvancementProvider(output, research.getRegistryProvider(), existingFileHelper));
        generator.addProvider(event.includeServer(), new QMScannerTargetProvider(output, lookupProvider));
        generator.addProvider(event.includeServer(), new QMDataMapProvider(output, lookupProvider));
        generator.addProvider(event.includeServer(), new QMGameTestStructureProvider(output));
    }
}
