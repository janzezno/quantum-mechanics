package qmech.datagen;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.QMTags;
import qmech.common.registries.QMItems;

public class QMItemTagsProvider extends ItemTagsProvider {

    public QMItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, CompletableFuture<TagsProvider.TagLookup<Block>> blockTags,
            @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, QuantumMechanics.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        copy(QMTags.Blocks.ORES_NIOBIUM, QMTags.Items.ORES_NIOBIUM);
        copy(QMTags.Blocks.ORES_MONAZITE, QMTags.Items.ORES_MONAZITE);
        copy(Tags.Blocks.ORES, Tags.Items.ORES);
        copy(Tags.Blocks.ORES_IN_GROUND_STONE, Tags.Items.ORES_IN_GROUND_STONE);
        copy(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE, Tags.Items.ORES_IN_GROUND_DEEPSLATE);
        copy(Tags.Blocks.ORE_RATES_SINGULAR, Tags.Items.ORE_RATES_SINGULAR);
        copy(QMTags.Blocks.STORAGE_BLOCKS_NIOBIUM, QMTags.Items.STORAGE_BLOCKS_NIOBIUM);
        copy(QMTags.Blocks.STORAGE_BLOCKS_RAW_NIOBIUM, QMTags.Items.STORAGE_BLOCKS_RAW_NIOBIUM);
        copy(QMTags.Blocks.STORAGE_BLOCKS_RAW_MONAZITE, QMTags.Items.STORAGE_BLOCKS_RAW_MONAZITE);
        copy(Tags.Blocks.STORAGE_BLOCKS, Tags.Items.STORAGE_BLOCKS);

        tag(QMTags.Items.RAW_MATERIALS_NIOBIUM).add(QMItems.RAW_NIOBIUM.get());
        tag(QMTags.Items.RAW_MATERIALS_MONAZITE).add(QMItems.RAW_MONAZITE.get());
        tag(Tags.Items.RAW_MATERIALS).addTag(QMTags.Items.RAW_MATERIALS_NIOBIUM).addTag(QMTags.Items.RAW_MATERIALS_MONAZITE);
        tag(QMTags.Items.INGOTS_NIOBIUM).add(QMItems.NIOBIUM_INGOT.get());
        tag(Tags.Items.INGOTS).addTag(QMTags.Items.INGOTS_NIOBIUM);
        tag(QMTags.Items.DUSTS_NIOBIUM).add(QMItems.NIOBIUM_DUST.get());
        tag(QMTags.Items.DUSTS_MONAZITE).add(QMItems.MONAZITE_DUST.get());
        tag(Tags.Items.DUSTS).addTag(QMTags.Items.DUSTS_NIOBIUM).addTag(QMTags.Items.DUSTS_MONAZITE);
        tag(QMTags.Items.SILICON).add(QMItems.SILICON.get());
        tag(QMTags.Items.GAS_CANISTERS).add(QMItems.GAS_CANISTER.get());
    }
}
