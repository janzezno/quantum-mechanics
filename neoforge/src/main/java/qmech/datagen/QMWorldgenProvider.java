package qmech.datagen;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import qmech.QuantumMechanics;
import qmech.common.registries.QMBlocks;
import qmech.common.worldgen.QMWorldgen;

public class QMWorldgenProvider extends DatapackBuiltinEntriesProvider {

    private static final RegistrySetBuilder ENTRIES = new RegistrySetBuilder()
            .add(Registries.CONFIGURED_FEATURE, QMWorldgenProvider::configuredFeatures)
            .add(Registries.PLACED_FEATURE, QMWorldgenProvider::placedFeatures)
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, QMWorldgenProvider::biomeModifiers);

    public QMWorldgenProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ENTRIES, Set.of(QuantumMechanics.MODID));
    }

    private static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        ore(context, QMWorldgen.NIOBIUM_ORE_FEATURE, QMBlocks.NIOBIUM_ORE.get(), QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), QMWorldgen.NIOBIUM_VEIN_SIZE);
        ore(context, QMWorldgen.MONAZITE_ORE_FEATURE, QMBlocks.MONAZITE_ORE.get(), QMBlocks.DEEPSLATE_MONAZITE_ORE.get(), QMWorldgen.MONAZITE_VEIN_SIZE);
    }

    private static void ore(BootstrapContext<ConfiguredFeature<?, ?>> context, ResourceKey<ConfiguredFeature<?, ?>> key, Block stoneOre, Block deepslateOre,
            int veinSize) {
        List<OreConfiguration.TargetBlockState> targets = List.of(
                OreConfiguration.target(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), stoneOre.defaultBlockState()),
                OreConfiguration.target(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), deepslateOre.defaultBlockState()));
        context.register(key, new ConfiguredFeature<>(Feature.ORE, new OreConfiguration(targets, veinSize)));
    }

    private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        placed(context, QMWorldgen.NIOBIUM_ORE_PLACED, QMWorldgen.NIOBIUM_ORE_FEATURE, QMWorldgen.NIOBIUM_VEINS_PER_CHUNK, QMWorldgen.NIOBIUM_MIN_Y,
                QMWorldgen.NIOBIUM_MAX_Y);
        placed(context, QMWorldgen.MONAZITE_ORE_PLACED, QMWorldgen.MONAZITE_ORE_FEATURE, QMWorldgen.MONAZITE_VEINS_PER_CHUNK, QMWorldgen.MONAZITE_MIN_Y,
                QMWorldgen.MONAZITE_MAX_Y);
    }

    /** Densest halfway up the range, like vanilla's iron. */
    private static void placed(BootstrapContext<PlacedFeature> context, ResourceKey<PlacedFeature> key, ResourceKey<ConfiguredFeature<?, ?>> feature,
            int veinsPerChunk, int minY, int maxY) {
        HolderGetter<ConfiguredFeature<?, ?>> features = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(key, new PlacedFeature(features.getOrThrow(feature), List.of(
                CountPlacement.of(veinsPerChunk),
                InSquarePlacement.spread(),
                HeightRangePlacement.triangle(VerticalAnchor.absolute(minY), VerticalAnchor.absolute(maxY)),
                BiomeFilter.biome())));
    }

    private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
        overworldOre(context, QMWorldgen.ADD_NIOBIUM_ORE, QMWorldgen.NIOBIUM_ORE_PLACED);
        overworldOre(context, QMWorldgen.ADD_MONAZITE_ORE, QMWorldgen.MONAZITE_ORE_PLACED);
    }

    private static void overworldOre(BootstrapContext<BiomeModifier> context, ResourceKey<BiomeModifier> key, ResourceKey<PlacedFeature> placed) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
        context.register(key, new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                HolderSet.direct(placedFeatures.getOrThrow(placed)),
                GenerationStep.Decoration.UNDERGROUND_ORES));
    }
}
