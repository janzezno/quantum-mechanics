package qmech.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.registries.QMBlocks;
import qmech.common.worldgen.QMWorldgen;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class WorldgenGameTests {

    private static final int SIZE = 7;
    private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void niobiumOreFeaturePlacesOreInStone(GameTestHelper helper) {
        assertVeinsIn(helper, QMWorldgen.NIOBIUM_ORE_FEATURE, Blocks.STONE, QMBlocks.NIOBIUM_ORE.get(), QMBlocks.DEEPSLATE_NIOBIUM_ORE.get());
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void niobiumOreFeaturePlacesDeepslateOreInDeepslate(GameTestHelper helper) {
        assertVeinsIn(helper, QMWorldgen.NIOBIUM_ORE_FEATURE, Blocks.DEEPSLATE, QMBlocks.DEEPSLATE_NIOBIUM_ORE.get(), QMBlocks.NIOBIUM_ORE.get());
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void niobiumOreGeneratesInOverworldBiomesOnly(GameTestHelper helper) {
        assertOverworldOnly(helper, QMWorldgen.NIOBIUM_ORE_PLACED);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void monaziteOreFeaturePlacesOreInStone(GameTestHelper helper) {
        assertVeinsIn(helper, QMWorldgen.MONAZITE_ORE_FEATURE, Blocks.STONE, QMBlocks.MONAZITE_ORE.get(), QMBlocks.DEEPSLATE_MONAZITE_ORE.get());
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7)
    public static void monaziteOreFeaturePlacesDeepslateOreInDeepslate(GameTestHelper helper) {
        assertVeinsIn(helper, QMWorldgen.MONAZITE_ORE_FEATURE, Blocks.DEEPSLATE, QMBlocks.DEEPSLATE_MONAZITE_ORE.get(), QMBlocks.MONAZITE_ORE.get());
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void monaziteOreGeneratesInOverworldBiomesOnly(GameTestHelper helper) {
        assertOverworldOnly(helper, QMWorldgen.MONAZITE_ORE_PLACED);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void monaziteIsRarerThanNiobium(GameTestHelper helper) {
        ConfiguredFeature<?, ?> niobium = configured(helper, QMWorldgen.NIOBIUM_ORE_FEATURE);
        ConfiguredFeature<?, ?> monazite = configured(helper, QMWorldgen.MONAZITE_ORE_FEATURE);
        int niobiumVein = ((OreConfiguration) niobium.config()).size;
        int monaziteVein = ((OreConfiguration) monazite.config()).size;
        helper.assertValueEqual(monaziteVein, QMWorldgen.MONAZITE_VEIN_SIZE, "monazite vein size in the shipped feature");
        double niobiumOre = (double) niobiumVein * QMWorldgen.NIOBIUM_VEINS_PER_CHUNK / (QMWorldgen.NIOBIUM_MAX_Y - QMWorldgen.NIOBIUM_MIN_Y);
        double monaziteOre = (double) monaziteVein * QMWorldgen.MONAZITE_VEINS_PER_CHUNK / (QMWorldgen.MONAZITE_MAX_Y - QMWorldgen.MONAZITE_MIN_Y);
        helper.assertTrue(monaziteVein < niobiumVein && QMWorldgen.MONAZITE_VEINS_PER_CHUNK < QMWorldgen.NIOBIUM_VEINS_PER_CHUNK
                && monaziteOre < niobiumOre, "monazite is not rarer than niobium");
        helper.succeed();
    }

    private static void assertOverworldOnly(GameTestHelper helper, ResourceKey<PlacedFeature> key) {
        ServerLevel level = helper.getLevel();
        Holder<PlacedFeature> ore = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).getHolderOrThrow(key);
        for (ResourceKey<Biome> biome : List.of(Biomes.PLAINS, Biomes.DESERT, Biomes.DEEP_DARK, Biomes.SNOWY_SLOPES)) {
            helper.assertTrue(undergroundOres(level, biome).contains(ore), "no " + key.location() + " in " + biome.location());
        }
        for (ResourceKey<Biome> biome : List.of(Biomes.NETHER_WASTES, Biomes.THE_END)) {
            helper.assertFalse(undergroundOres(level, biome).contains(ore), key.location() + " in " + biome.location());
        }
        helper.succeed();
    }

    private static ConfiguredFeature<?, ?> configured(GameTestHelper helper, ResourceKey<ConfiguredFeature<?, ?>> key) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(key);
    }

    private static List<Holder<PlacedFeature>> undergroundOres(ServerLevel level, ResourceKey<Biome> biome) {
        Biome value = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome);
        List<HolderSet<PlacedFeature>> steps = value.getGenerationSettings().features();
        int step = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        return step < steps.size() ? steps.get(step).stream().toList() : List.of();
    }

    /**
     * The ore feature reads the {@code OCEAN_FLOOR_WG} heightmap, which exists only while a chunk generates, so placing it
     * in a finished chunk logs "Unprimed heightmap" errors. They are harmless here.
     */
    private static void assertVeinsIn(GameTestHelper helper, ResourceKey<ConfiguredFeature<?, ?>> key, Block host, Block ore, Block wrongOre) {
        ServerLevel level = helper.getLevel();
        ConfiguredFeature<?, ?> feature = configured(helper, key);
        for (long seed = 1; seed <= 3; seed++) {
            fill(helper, host);
            boolean placed = feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), helper.absolutePos(MIDDLE));
            int ores = count(helper, ore);
            helper.assertTrue(placed && ores > 0, "seed " + seed + " placed no " + ore.getName().getString() + " in " + host.getName().getString());
            helper.assertValueEqual(count(helper, wrongOre), 0, wrongOre.getName().getString() + " in " + host.getName().getString());
        }
        // Nothing is cleared between batches, and a Quantum Scanner test 48 blocks away would read the veins.
        fill(helper, Blocks.AIR);
        helper.succeed();
    }

    private static void fill(GameTestHelper helper, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, SIZE - 1, SIZE - 1, SIZE - 1)) {
            helper.setBlock(pos, block);
        }
    }

    private static int count(GameTestHelper helper, Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, SIZE - 1, SIZE - 1, SIZE - 1)) {
            if (helper.getBlockState(pos).is(block)) {
                count++;
            }
        }
        return count;
    }
}
